package utils

import models.{Billing, Customer, DailyUsage, Household, Reading}
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import play.api.libs.json._
import utils.JsonImplicits._   // ⭐ REQUIRED: brings Timestamp formatter into scope

object JsonFormats {

  implicit val customerFormat: OFormat[Customer] = Json.format[Customer]
  implicit val householdFormat: OFormat[Household] = Json.format[Household]
  implicit val readingFormat: OFormat[Reading] = Json.format[Reading]

  private val localDateFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd")

  implicit val localDateReads: Reads[LocalDate] =
    Reads.localDateReads("yyyy-MM-dd")

  implicit val localDateWrites: Writes[LocalDate] = Writes { date =>
    JsString(date.format(localDateFormatter))
  }

  implicit val dailyUsageFormat: OFormat[DailyUsage] = Json.format[DailyUsage]

  // Now Timestamp formatter is available (from JsonImplicits)
  implicit val billingFormat: OFormat[Billing] = Json.format[Billing]
}
