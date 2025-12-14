package services

import javax.inject.{Inject, Singleton}
import repositories.MySqlRepository
import models.Customer
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class CustomerService @Inject()(
                                 mySqlRepo: MySqlRepository
                               )(implicit ec: ExecutionContext) {

  def fetchCustomer(id: String): Future[Option[Customer]] =
    mySqlRepo.getCustomerById(id.toLong)
}
