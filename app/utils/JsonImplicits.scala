package utils

import java.sql.Timestamp
import play.api.libs.json._

object JsonImplicits {

  implicit val timestampFormat: Format[Timestamp] = new Format[Timestamp] {

    override def writes(ts: Timestamp): JsValue =
      JsString(ts.toInstant.toString)

    override def reads(json: JsValue): JsResult[Timestamp] =
      json.validate[String].map(str => Timestamp.from(java.time.Instant.parse(str)))
  }
}
