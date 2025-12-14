package controllers

import javax.inject._
import play.api.mvc._
import play.api.libs.json._
import services.HouseholdService

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class DashboardController @Inject()(
                                     cc: ControllerComponents,
                                     householdService: HouseholdService
                                   )(implicit ec: ExecutionContext)
  extends AbstractController(cc) {

  @volatile private var cache: JsValue = Json.arr()
  @volatile private var lastUpdated: Long = 0L

  def liveSummary: Action[AnyContent] = Action.async {
    val now = System.currentTimeMillis()

    if (now - lastUpdated < 10000) {
      Future.successful(Ok(cache))
    } else {
      Future {
        // ⚠️ IMPORTANT: limit households to avoid Cassandra fan-out
        val householdIds = (1L to 20L)

        val rows = householdIds.flatMap { id =>
          householdService.getRecentReadings(id.toString, 1).headOption.map { r =>
            Json.obj(
              "household_id" -> id,
              "current_load" -> r.consumptionKwh,
              "today_kwh"    -> r.consumptionKwh,
              "spike"        -> r.isSpike
            )
          }
        }

        cache = Json.toJson(rows)
        lastUpdated = now
        Ok(cache)
      }
    }
  }

  def mapNodes: Action[AnyContent] = Action {
    Ok(Json.arr(
      Json.obj("lat" -> -33.86, "lon" -> 151.20, "load" -> 7.2),
      Json.obj("lat" -> -37.81, "lon" -> 144.96, "load" -> 3.1),
        Json.obj("lat" -> 12.9691, "lon" -> 80.2458, "load" -> 5.5) // Green Apple Residency, Perungudi, Chennai
    ))
  }
}
