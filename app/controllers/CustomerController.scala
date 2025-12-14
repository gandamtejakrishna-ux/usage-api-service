package controllers

import javax.inject._
import play.api.mvc._
import services.CustomerService
import utils.JsonFormats._
import play.api.libs.json._
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class CustomerController @Inject()(
                                    cc: ControllerComponents,
                                    customerService: CustomerService
                                  )(implicit ec: ExecutionContext) extends AbstractController(cc) {

  def getCustomer = Action.async(parse.json) { request =>
    val id = (request.body \ "id").as[Long]
    customerService.fetchCustomer(id.toString).map {
      case Some(cust) => Ok(Json.toJson(cust))
      case None       => NotFound(Json.obj("error" -> "Customer not found"))
    }
  }

  // quick wrapper to allow ?id=123 from browser
  def getCustomerByQuery(id: Long) = Action.async {
    customerService.fetchCustomer(id.toString).map {
      case Some(cust) => Ok(Json.toJson(cust))
      case None       => NotFound(Json.obj("error" -> "Customer not found"))
    }
  }

}
