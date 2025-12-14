package repositories

import javax.inject.{Inject, Singleton}
import akka.actor.ActorSystem
import com.github.benmanes.caffeine.cache.{Caffeine, Cache => CaffeineCache}
import play.api.libs.json._
import redis.RedisClient
import play.api.Configuration
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class CacheLayer @Inject()(
                            config: Configuration,
                            actorSystem: ActorSystem        // <-- REQUIRED for Rediscala
                          )(implicit ec: ExecutionContext) {

  private val expireSec = config.get[Int]("cache.expireSeconds")

  // -------- L1: Caffeine ----------
  private val caffeine: CaffeineCache[String, String] =
    Caffeine.newBuilder()
      .expireAfterWrite(java.time.Duration.ofSeconds(expireSec))
      .maximumSize(10000)
      .build[String, String]()

  // -------- L2: Redis (async) ----------
  private val redis = RedisClient(
    host = config.get[String]("redis.host"),
    port = config.get[Int]("redis.port")
  )(actorSystem) // <-- MUST pass ActorSystem here

  def cached[T: Writes: Reads](key: String)(compute: => Future[T]): Future[T] = {

    Option(caffeine.getIfPresent(key)) match {
      case Some(jsonString) =>
        Future.successful(Json.parse(jsonString).as[T])

      case None =>
        redis.get(key).flatMap {
          case Some(redisData) =>
            val json = redisData.utf8String
            caffeine.put(key, json)
            Future.successful(Json.parse(json).as[T])

          case None =>
            compute.flatMap { result =>
              val json = Json.toJson(result).toString()

              caffeine.put(key, json)

              redis.setex(key, expireSec, json).map(_ => result)
            }
        }
    }
  }
}
