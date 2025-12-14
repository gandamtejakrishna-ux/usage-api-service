package controllers

import javax.inject._
import play.api.mvc._
import services.HouseholdService
import play.api.libs.json._
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class HouseholdController @Inject()(
                                     cc: ControllerComponents,
                                     householdService: HouseholdService
                                   )(implicit ec: ExecutionContext)
  extends AbstractController(cc) {

//  def getRecentReadings = Action.async(parse.json) { request =>
//    val id    = (request.body \ "id").as[Long]
//    val limit = (request.body \ "limit").asOpt[Int].getOrElse(50)
//
//    Future.successful(
//      Ok(Json.toJson(householdService.getRecentReadings(id.toString, limit)))
//    )
//  }

  def getRecentReadings(id: Long, limit: Int = 50) = Action.async {
    Future.successful(
      Ok(Json.toJson(householdService.getRecentReadings(id.toString, limit)))
    )
  }


  /** GET /dailyUsage/720/2025-12-10 */
  def getDailyUsage(householdId: Long, day: String) = Action {
    val data = householdService.getUsageForDay(householdId, day)
    Ok(Json.toJson(data))
  }

  /** GET /dailyUsage/720/history */
  def getDailyHistory(householdId: Long) = Action {
    val data = householdService.getUsageHistory(householdId)
    Ok(Json.toJson(data))
  }

  def getBilling(id: Long) = Action.async {
    householdService.getBilling(id).map { bills =>
      Ok(Json.toJson(bills))
    }
  }
  // allow GET /household/recentReadings?id=720&limit=50
  def getRecentReadingsByQuery(id: Long, limit: Int = 50) = Action.async {
    Future.successful(Ok(Json.toJson(householdService.getRecentReadings(id.toString, limit))))
  }

}
