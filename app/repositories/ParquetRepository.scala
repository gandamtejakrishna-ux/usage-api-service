package repositories

import javax.inject.{Inject, Singleton}
import models.DailyUsage
import org.apache.hadoop.conf.Configuration
import org.apache.hadoop.fs.{FileStatus, Path => HadoopPath, FileSystem}
import org.apache.parquet.avro.AvroParquetReader
import org.apache.avro.generic.GenericRecord
import org.apache.parquet.hadoop.util.HadoopInputFile
import com.github.benmanes.caffeine.cache.{Caffeine, Cache}

import scala.util.{Try, Success, Failure}
import java.time.Duration
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ParquetRepository @Inject()(config: play.api.Configuration)(implicit ec: ExecutionContext) {

  // -------------------------------------------------------
  // BASE PATHS (from application.conf)
  // -------------------------------------------------------
  private val basePath = config.get[String]("parquet.summary.path").stripSuffix("/")
  private val dailyConsumptionRoot = s"$basePath/daily_consumption_by_household"

  // -------------------------------------------------------
  // AWS CREDENTIALS (from application.conf)
  // -------------------------------------------------------
  private val accessKey = config.get[String]("aws.access_key")
  private val secretKey = config.get[String]("aws.secret_key")
  private val endpoint = config.get[String]("aws.endpoint")
  private val region = config.get[String]("aws.region")

  private val cacheTtlSeconds = Try(config.get[Int]("cache.caffeine.expireSeconds")).getOrElse(1800) // 30 min default
  private val cacheTtlMinutes = cacheTtlSeconds / 60

  {
    println(s"[ParquetRepository] Cache TTL configured: ${cacheTtlSeconds}s (${cacheTtlMinutes}min)")
  }

  // -------------------------------------------------------
  // HADOOP CONFIGURATION (Optimized for S3)
  // -------------------------------------------------------
  private lazy val hadoopConf: Configuration = {
    val conf = new Configuration(false)
    conf.set("fs.s3a.impl", "org.apache.hadoop.fs.s3a.S3AFileSystem")
    conf.set("fs.s3a.access.key", accessKey)
    conf.set("fs.s3a.secret.key", secretKey)
    conf.set("fs.s3a.endpoint", endpoint)
    conf.set("fs.s3a.region", region)
    conf.set("fs.s3a.path.style.access", "true")
    conf.set("fs.s3a.ssl.enabled", "true")
    conf.set("fs.s3a.aws.credentials.provider", "org.apache.hadoop.fs.s3a.SimpleAWSCredentialsProvider")

    // ⚡ CONNECTION POOLING
    conf.set("fs.s3a.connection.maximum", "200")
    conf.set("fs.s3a.threads.max", "32")
    conf.set("fs.s3a.threads.core", "16")
    conf.set("fs.s3a.threads.keepalive", "120")

    // ⚡ SOCKET OPTIMIZATION
    conf.set("fs.s3a.socket.send.buffer", "131072")  // 128KB
    conf.set("fs.s3a.socket.recv.buffer", "131072")  // 128KB

    // ⚡ REQUEST OPTIMIZATION
    conf.set("fs.s3a.connection.timeout", "5000")
    conf.set("fs.s3a.request.timeout", "10000")
    conf.set("fs.s3a.tcp.keepalive", "true")
    conf.set("fs.s3a.list.threads.num", "32")

    // ⚡ FAST UPLOAD
    conf.set("fs.s3a.fast.upload", "true")
    conf.set("fs.s3a.fast.upload.buffer", "bytebuffer")
    conf.set("fs.s3a.readahead.range", "256k")

    // ⚡ CACHING
    conf.set("fs.s3a.directory.marker.retention", "delete")

    conf
  }

  // -------------------------------------------------------
  // LAZY FILESYSTEM (Pre-initialized on first use)
  // -------------------------------------------------------
  private lazy val fileSystem: FileSystem = {
    println("[ParquetRepository] Initializing S3A FileSystem...")
    val root = new HadoopPath(dailyConsumptionRoot)
    val fs = root.getFileSystem(hadoopConf)
    println("[ParquetRepository] S3A FileSystem initialized ✔")
    fs
  }

  // -------------------------------------------------------
  // WARM S3A ON STARTUP (Async)
  // -------------------------------------------------------
  private var s3Warmed = false
  warmS3AAsync()

  private def warmS3AAsync(): Unit = {
    Future {
      println("[ParquetRepository] ⚡ S3A WARMUP START")
      val warmupStart = System.currentTimeMillis()

      Try {
        val root = new HadoopPath(dailyConsumptionRoot)
        val fs = root.getFileSystem(hadoopConf)

        if (fs.exists(root)) {
          val listStart = System.currentTimeMillis()
          val statuses = fs.listStatus(root)
            .filter(_.getPath.getName.startsWith("event_day="))
            .sortBy(_.getPath.getName)(Ordering[String].reverse)
            .take(5)
          val listElapsed = System.currentTimeMillis() - listStart

          println(s"[ParquetRepository]   [LIST] Found ${statuses.length} partitions in ${listElapsed}ms")

          val fileWarmStart = System.currentTimeMillis()
          var fileCount = 0
          statuses.take(2).foreach { st =>
            try {
              val path = st.getPath
              val files = fs.listStatus(path)
                .filter(_.getPath.getName.endsWith(".parquet"))
                .take(1)
              fileCount += files.length
            } catch {
              case _: Exception =>
            }
          }
          val fileWarmElapsed = System.currentTimeMillis() - fileWarmStart
          println(s"[ParquetRepository]   [FILES] Opened $fileCount sample files in ${fileWarmElapsed}ms")

          val warmupElapsed = System.currentTimeMillis() - warmupStart
          println(s"[ParquetRepository] ✅ S3A WARMUP COMPLETE in ${warmupElapsed}ms")
          s3Warmed = true
        }
      } match {
        case Success(_) =>
        case Failure(e) =>
          val warmupElapsed = System.currentTimeMillis() - warmupStart
          println(s"[ParquetRepository] ⚠️  S3A WARMUP FAILED after ${warmupElapsed}ms: ${e.getMessage}")
          s3Warmed = false
      }
    }
  }

  // -------------------------------------------------------
  // UNIFIED CACHE (Single cache for all household-day queries)
  // -------------------------------------------------------
  private val dataCache: Cache[String, Seq[DailyUsage]] =
    Caffeine.newBuilder()
      .maximumSize(512)
      .expireAfterWrite(Duration.ofSeconds(cacheTtlSeconds))
      .build[String, Seq[DailyUsage]]()

  // -------------------------------------------------------
  // PARTITION METADATA CACHE (Fast date listing)
  // -------------------------------------------------------
  private val partitionMetaCache: Cache[String, Seq[String]] =
    Caffeine.newBuilder()
      .maximumSize(1)
      .expireAfterWrite(Duration.ofMinutes(60))
      .build[String, Seq[String]]()

  // -------------------------------------------------------
  // HELPER: Read parquet file with household filter
  // -------------------------------------------------------
  private def readParquetFile(filePath: String, householdId: Long, day: String): Seq[DailyUsage] = {
    val allRows = scala.collection.mutable.ArrayBuffer[DailyUsage]()
    var reader: org.apache.parquet.hadoop.ParquetReader[GenericRecord] = null
    var totalRecords = 0
    var matchedRecords = 0

    try {
      reader = AvroParquetReader.builder[GenericRecord](
          HadoopInputFile.fromPath(new HadoopPath(filePath), hadoopConf)
        )
        .withConf(hadoopConf)
        .set("parquet.avro.readInt96AsFixed", "true")
        .build()

      var record = reader.read()
      while (record != null) {
        totalRecords += 1
        try {
          val hidObj = record.get("household_id")
          val hid: Long = hidObj match {
            case i: java.lang.Integer => i.longValue()
            case l: java.lang.Long => l.longValue()
            case other => other.toString.toLong
          }

          if (hid == householdId) {
            matchedRecords += 1
            val kwhObj = record.get("total_consumption_kwh")
            val kwh: Double = kwhObj match {
              case d: java.lang.Double => d.doubleValue()
              case f: java.lang.Float => f.doubleValue()
              case other => other.toString.toDouble
            }
            allRows += DailyUsage(day, kwh)
          }
        } catch {
          case e: Exception =>
            println(s"[ParquetRepository]     [WARN] Error parsing record: ${e.getMessage}")
        }
        record = reader.read()
      }
      println(s"[ParquetRepository]     [DEBUG] File: $filePath - Total records: $totalRecords, Matched: $matchedRecords")
    } finally {
      if (reader != null) reader.close()
    }

    allRows.toSeq
  }

  // -------------------------------------------------------
  // GET DAILY USAGE (Cached)
  // -------------------------------------------------------
  def getDailyUsage(householdId: Long, day: String): Seq[DailyUsage] = {
    val cacheKey = s"$householdId-$day"

    // Try to get from cache
    var rows = dataCache.getIfPresent(cacheKey)

    if (rows != null) {
      println(s"[ParquetRepository] 💾 CACHE HIT - household=$householdId, day=$day\n")
      return rows
    }

    val parquetPath = s"$dailyConsumptionRoot/event_day=$day"
    val queryStart = System.currentTimeMillis()
    val warmupStatus = if (s3Warmed) "✅ WARMED" else "⏳ WARMING"
    println(s"[ParquetRepository] 📊 QUERY START - household=$householdId, day=$day [$warmupStatus]")

    Try {
      val path = new HadoopPath(parquetPath)

      val existsStart = System.currentTimeMillis()
      val exists = fileSystem.exists(path)
      val existsElapsed = System.currentTimeMillis() - existsStart

      if (!exists) {
        println(s"[ParquetRepository]   [EXISTS] Partition check in ${existsElapsed}ms - NOT FOUND")
        Seq.empty[DailyUsage]
      } else {
        println(s"[ParquetRepository]   [EXISTS] Partition exists (${existsElapsed}ms)")

        val listStart = System.currentTimeMillis()
        val dataFiles = fileSystem.listStatus(path)
          .filter(_.getPath.getName.endsWith(".parquet"))
          .map(_.getPath)
        val listElapsed = System.currentTimeMillis() - listStart

        val fileCount = dataFiles.length
        println(s"[ParquetRepository]   [LIST] Found $fileCount files in ${listElapsed}ms")

        val scanStart = System.currentTimeMillis()
        val allRows = scala.collection.mutable.ArrayBuffer[DailyUsage]()

        dataFiles.foreach { file =>
          val fileRows = readParquetFile(file.toString, householdId, day)
          allRows ++= fileRows
        }

        val scanElapsed = System.currentTimeMillis() - scanStart
        println(s"[ParquetRepository]   [SCAN] Scanned $fileCount files in ${scanElapsed}ms - found ${allRows.length} rows")

        allRows.toSeq
      }
    } match {
      case Success(result) =>
        rows = result
        dataCache.put(cacheKey, rows)
        val totalElapsed = System.currentTimeMillis() - queryStart
        println(s"[ParquetRepository] ✅ QUERY END - Total: ${totalElapsed}ms (cached for ${cacheTtlMinutes}min)\n")

      case Failure(e) =>
        val totalElapsed = System.currentTimeMillis() - queryStart
        println(s"[ParquetRepository] ❌ QUERY ERROR after ${totalElapsed}ms → ${e.getMessage}")
        e.printStackTrace()
        rows = Seq.empty
    }

    rows
  }

  // -------------------------------------------------------
  // LIST ALL AVAILABLE PARTITIONS (Cached)
  // -------------------------------------------------------
  private def listDayPartitions(): Seq[String] = {
    val cacheKey = "all-days"
    var days = partitionMetaCache.getIfPresent(cacheKey)

    if (days == null) {
      val root = new HadoopPath(dailyConsumptionRoot)

      if (!fileSystem.exists(root)) {
        println(s"[ParquetRepository] Path missing: $dailyConsumptionRoot")
        return Seq.empty
      }

      val statuses = fileSystem.listStatus(root)

      days = statuses.flatMap { st =>
        val name = st.getPath.getName
        if (name.startsWith("event_day="))
          Some(name.stripPrefix("event_day="))
        else None
      }.toIndexedSeq.sorted(Ordering[String].reverse)

      partitionMetaCache.put(cacheKey, days)
      println(s"[ParquetRepository] Found ${days.length} day partitions (cached for 60min)")
    }

    days
  }

  // -------------------------------------------------------
  // GET DAILY HISTORY FOR HOUSEHOLD (90 days default)
  // -------------------------------------------------------
  def getDailyHistoryForHousehold(
                                   householdId: Long,
                                   limitDays: Option[Int] = Some(90)
                                 ): Seq[DailyUsage] = {
    val historyStart = System.currentTimeMillis()
    val warmupStatus = if (s3Warmed) "✅ WARMED" else "⏳ WARMING"

    println(s"[ParquetRepository] 📊 HISTORY START - household=$householdId [$warmupStatus]")

    val listStart = System.currentTimeMillis()
    val allDays = listDayPartitions()
    val listElapsed = System.currentTimeMillis() - listStart

    val daysToRead = limitDays.map(n => allDays.take(n)).getOrElse(allDays)
    println(s"[ParquetRepository]   [LIST] Found ${allDays.length} total days in ${listElapsed}ms, reading ${daysToRead.length} days")

    val readStart = System.currentTimeMillis()
    val result = daysToRead.flatMap(day => getDailyUsage(householdId, day))
    val readElapsed = System.currentTimeMillis() - readStart
    println(s"[ParquetRepository]   [READ] Read ${daysToRead.length} days in ${readElapsed}ms")

    val totalElapsed = System.currentTimeMillis() - historyStart
    println(s"[ParquetRepository] ✅ HISTORY END - Total: ${totalElapsed}ms, got ${result.length} rows\n")

    result
  }
}