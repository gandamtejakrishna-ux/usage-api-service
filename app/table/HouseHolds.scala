package table

import slick.jdbc.MySQLProfile.api._

import java.sql.Timestamp
import java.time.Instant

case class HouseholdRow(
                         householdId: Long,
                         customerId: Long,
                         address: Option[String],
                         district: Option[String],
                         state: Option[String],
                         pincode: Option[String],
                         meterId: Option[String],
                         createdAt: Timestamp
                       )

class Households(tag: Tag) extends Table[HouseholdRow](tag, "household") {

  def householdId = column[Long]("household_id", O.PrimaryKey)
  def customerId  = column[Long]("customer_id")
  def address     = column[Option[String]]("address")
  def district    = column[Option[String]]("district")
  def state       = column[Option[String]]("state")
  def pincode     = column[Option[String]]("pincode")
  def meterId     = column[Option[String]]("meter_id")
  def createdAt   = column[Timestamp]("created_at")

  def * = (householdId, customerId, address, district, state, pincode, meterId, createdAt) <>
    (HouseholdRow.tupled, HouseholdRow.unapply)
}
