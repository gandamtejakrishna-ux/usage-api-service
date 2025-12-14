package table

import slick.jdbc.MySQLProfile.api._

import java.sql.Timestamp
import java.time.Instant

case class CustomerRow(
                        customerId: Long,
                        name: String,
                        email: Option[String],
                        phone: Option[String],
                        createdAt: Timestamp
                      )

class Customers(tag: Tag) extends Table[CustomerRow](tag, "customer") {

  def customerId = column[Long]("customer_id", O.PrimaryKey, O.AutoInc)
  def name       = column[String]("name")
  def email      = column[Option[String]]("email")
  def phone      = column[Option[String]]("phone")
  def createdAt  = column[Timestamp]("created_at")

  def * = (customerId, name, email, phone, createdAt) <> (CustomerRow.tupled, CustomerRow.unapply)
}
