package repositories

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import slick.jdbc.MySQLProfile.api._

import table._
import models._

@Singleton
class MySqlRepository @Inject()(
                                 dbConfigProvider: play.api.db.slick.DatabaseConfigProvider
                               )(implicit ec: ExecutionContext) {

  private val db = dbConfigProvider.get.db

  private val customers  = TableQuery[Customers]
  private val households = TableQuery[Households]
  private val billing    = TableQuery[BillingHistory]
  private val dailyBilling = TableQuery[DailyBillingHistory]
  // ----------------------------------------
  // 1️⃣ Fetch Customer + all Household IDs
  // ----------------------------------------
  def getCustomerById(customerId: Long): Future[Option[Customer]] = {

    val q =
      customers
        .filter(_.customerId === customerId)
        .joinLeft(households)
        .on(_.customerId === _.customerId)

    db.run(q.result).map { rows =>
      if (rows.isEmpty) None
      else {
        val (custRow, _) = rows.head

        val householdIds = rows.flatMap(_._2.map(_.householdId))

        Some(
          Customer(
            id         = custRow.customerId,
            name       = custRow.name,
            email      = custRow.email,
            phone      = custRow.phone,
            households = householdIds
          )
        )
      }
    }
  }

def getBillingForHousehold(householdId: Long): Future[Seq[DailyBilling]] = {

  val start = System.currentTimeMillis()

  val q = dailyBilling
    .filter(_.householdId === householdId)
    .sortBy(_.generatedAt.desc)

  db.run(q.result).map { result =>
    val end = System.currentTimeMillis()
    println(s"DB Query Time: ${end - start} ms")

    result.map { row =>
      DailyBilling(
        billId         = row.billId,
        householdId    = row.householdId,
        billDate       = row.billDate,
        consumptionKwh = row.consumptionKwh,
        amount         = row.amount,
        generatedAt    = row.generatedAt
      )
    }
  }
}


}
