package table

import slick.jdbc.MySQLProfile.api._

import java.sql.{Date, Timestamp}

case class DailyBillingRow(
                            billId: Long,
                            householdId: Long,
                            billDate: Date,
                            consumptionKwh: Double,
                            amount: Double,
                            generatedAt: Timestamp
                          )

class DailyBillingHistory(tag: Tag)
  extends Table[DailyBillingRow](tag, "daily_billing_history") {

  def billId          = column[Long]("bill_id", O.PrimaryKey, O.AutoInc)
  def householdId     = column[Long]("household_id")
  def billDate        = column[java.sql.Date]("bill_date")
  def consumptionKwh  = column[Double]("consumption_kwh")
  def amount          = column[Double]("amount")
  def generatedAt     = column[Timestamp]("generated_at")

  def * =
    (billId, householdId, billDate, consumptionKwh, amount, generatedAt)
      .<>(DailyBillingRow.tupled, DailyBillingRow.unapply)
}
