package repositories

import javax.inject.{Inject, Singleton}
import com.datastax.oss.driver.api.core.CqlSession
import com.datastax.oss.driver.api.core.cql.SimpleStatement
import models.Reading


import scala.jdk.CollectionConverters._
import java.net.InetSocketAddress
import javax.net.ssl.SSLContext

@Singleton
class CassandraRepository @Inject()(config: play.api.Configuration) {

  private val session: CqlSession =
    CqlSession.builder()
      .addContactPoint(new InetSocketAddress(
        config.get[String]("cassandra.host"),
        config.get[Int]("cassandra.port")
      ))
      .withAuthCredentials(
        config.get[String]("cassandra.username"),
        config.get[String]("cassandra.password")
      )
      .withLocalDatacenter(config.get[String]("cassandra.local_dc"))
      .withKeyspace(config.get[String]("cassandra.keyspace"))   // ✅ REQUIRED
      .withSslContext(SSLContext.getDefault)
      .build()

  def getRecentReadings(householdId: String, limit: Int): Seq[Reading] = {

    val stmt = SimpleStatement.newInstance(
      """
        SELECT household_id, ts, consumption_kwh, voltage, is_spike, is_drop, meter_id, device_status, ingestion_ts
        FROM meter_readings_by_household
        WHERE household_id = ?
        ORDER BY ts DESC
        LIMIT ?

      """.stripMargin,
      householdId.toLong,
      Int.box(limit)
    )

    val rs = session.execute(stmt)

    rs.iterator().asScala.map { r =>
      Reading(
        householdId   = r.getLong("household_id"),
        ts            = r.getInstant("ts").toEpochMilli,
        consumptionKwh= r.getDouble("consumption_kwh"),
        voltage       = r.getDouble("voltage"),
        isSpike       = r.getBoolean("is_spike"),
        isDrop        = r.getBoolean("is_drop"),
        meterId       = r.getString("meter_id"),
        deviceStatus  = r.getString("device_status"),
        ingestionTs   = r.getInstant("ingestion_ts").toEpochMilli
      )
    }.toList
  }
}
