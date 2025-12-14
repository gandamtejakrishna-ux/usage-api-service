package services

import cache.DailyUsageCache

import javax.inject.{Inject, Singleton}
import repositories.{CassandraRepository, MySqlRepository, ParquetRepository}
import models.{Billing, DailyBilling, DailyUsage, Reading}

import scala.concurrent.Future

@Singleton
class HouseholdService @Inject()(
                                  cassRepo: CassandraRepository,
                                  parquetRepo: ParquetRepository,
                                  mysqlRepo: MySqlRepository,
                                  usageCache: DailyUsageCache
                                ) {
  def getRecentReadings(householdId: String, limit: Int) : Seq[Reading] =
    cassRepo.getRecentReadings(householdId, limit)

//  def getDailyUsage(householdId: String): Seq[DailyUsage] =
//    parquetRepo.getDailyUsageForHousehold(householdId.toLong)

  // Get usage for a specific day
  def getUsageForDay(householdId: Long, day: String): Seq[DailyUsage] = {
    parquetRepo.getDailyUsage(householdId, day)
  }

  // Get complete usage history
  def getUsageHistory(householdId: Long): Seq[DailyUsage] = {
    parquetRepo.getDailyHistoryForHousehold(householdId)
  }

  def getBilling(householdId: Long): Future[Seq[DailyBilling]] =
    mysqlRepo.getBillingForHousehold(householdId)


}
