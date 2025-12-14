package table

import slick.jdbc.MySQLProfile.api._
import java.sql.Timestamp

case class BillingRow(
                       billId: Long,
                       householdId: Long,
                       billingMonth: String,
                       totalConsumptionKwh: Double,
                       totalAmount: Double,
                       generatedAt: Timestamp
                     )

class BillingHistory(tag: Tag) extends Table[BillingRow](tag, "billing_history") {

  def billId               = column[Long]("bill_id", O.PrimaryKey, O.AutoInc)
  def householdId          = column[Long]("household_id")
  def billingMonth         = column[String]("billing_month")
  def totalConsumptionKwh  = column[Double]("total_consumption_kwh")
  def totalAmount          = column[Double]("total_amount")
  def generatedAt          = column[Timestamp]("generated_at")

  def * = (billId, householdId, billingMonth, totalConsumptionKwh, totalAmount, generatedAt) <>
    (BillingRow.tupled, BillingRow.unapply)
}
