//package providers
//
//import javax.inject.{Inject, Singleton}
//import org.apache.spark.sql.SparkSession
//import play.api.Configuration
//
//@Singleton
//class SparkProvider @Inject()(config: Configuration) {
//
//  lazy val spark: SparkSession =
//    SparkSession.builder()
//      .appName("UsageAPI-SparkReader")
//      .master("local[*]") // safe for Play
//      .config("spark.hadoop.fs.s3a.access.key", config.get[String]("aws.access_key"))
//      .config("spark.hadoop.fs.s3a.secret.key", config.get[String]("aws.secret_key"))
//      .config("spark.hadoop.fs.s3a.endpoint", config.get[String]("aws.endpoint"))
//      .config("spark.hadoop.fs.s3a.impl", "org.apache.hadoop.fs.s3a.S3AFileSystem")
//      .config("spark.hadoop.fs.s3a.connection.ssl.enabled", "true")
//      .config("spark.hadoop.fs.s3a.path.style.access", "false")
//      .getOrCreate()
//}
