package models

import play.api.libs.json._
import utils.JsonImplicits._

import java.sql.Timestamp
case class Customer(
                     id: Long,
                     name: String,
                     email: Option[String],
                     phone: Option[String],
                     households: Seq[Long]
                   )

object Customer {
  implicit val fmt = Json.format[Customer]
}

case class Household(
                      id: Long,
                      customerId: Long,
                      address: Option[String],
                      district: Option[String],
                      state: Option[String],
                      pincode: Option[String],
                      meterId: Option[String]
                    )

object Household {
  implicit val fmt = Json.format[Household]
}


case class Reading(
                    householdId: Long,
                    ts: Long,
                    consumptionKwh: Double,
                    voltage: Double,
                    isSpike: Boolean,
                    isDrop: Boolean,
                    meterId: String,
                    deviceStatus: String,
                    ingestionTs: Long
                  )

object Reading {
  implicit val fmt = Json.format[Reading]
}




//case class DailyUsage(
//                       day: String,
//                       kwh: Double
//                     )

//object DailyUsage {
//  implicit val fmt = Json.format[DailyUsage]
//}


case class Billing(
                    billId: Long,
                    householdId: Long,
                    billingMonth: String,
                    totalKwh: Double,
                    totalAmount: Double,
                    generatedAt: Timestamp
                  )

object Billing {
  implicit val fmt = Json.format[Billing]
}

case class DailyBilling(
                            billId: Long,
                            householdId: Long,
                            billDate: java.sql.Date,
                            consumptionKwh: Double,
                            amount: Double,
                            generatedAt: Timestamp
                          )
object DailyBilling {
  implicit val fmt = Json.format[DailyBilling]
}
