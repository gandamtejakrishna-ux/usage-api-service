package models

import play.api.libs.json._

case class DailyUsage(
                       day: String,
                       kwh: Double
                     )
object DailyUsage { implicit val fmt = Json.format[DailyUsage] }

case class DailyAnomaly(
                         day: String,
                         spikeCount: Long,
                         dropCount: Long,
                         totalReadings: Long
                       )
object DailyAnomaly { implicit val fmt = Json.format[DailyAnomaly] }

case class DailyVoltage(
                         day: String,
                         min: Double,
                         avg: Double,
                         max: Double,
                         stddev: Double
                       )
object DailyVoltage { implicit val fmt = Json.format[DailyVoltage] }
