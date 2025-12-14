package cache

import com.github.benmanes.caffeine.cache.{Caffeine, Cache}
import javax.inject.{Inject, Singleton}
import models.DailyUsage

import java.util.concurrent.TimeUnit

@Singleton
class DailyUsageCache @Inject()() {

  val cache: Cache[Long, Seq[DailyUsage]] =
    Caffeine.newBuilder()
      .expireAfterWrite(1, TimeUnit.HOURS)  // daily report; safe
      .maximumSize(50_000)
      .build[Long, Seq[DailyUsage]]()
}
