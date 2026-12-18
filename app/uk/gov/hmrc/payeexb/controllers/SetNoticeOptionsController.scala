/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.payeexb.controllers

import play.api.Logging
import play.api.libs.json.{JsValue, Json, Reads}
import play.api.mvc.{Action, ControllerComponents, Request, Result}
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.payeexb.controllers.actions.IdentifierAction
import uk.gov.hmrc.payeexb.models.SetNoticeOptionsRequest
import uk.gov.hmrc.payeexb.service.ClientListService
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

@Singleton()
class SetNoticeOptionsController @Inject()(
                                         cc: ControllerComponents,
                                         service: ClientListService,
                                         auth: IdentifierAction
                                       )(implicit ec: ExecutionContext)
  extends BackendController(cc)
    with Logging {

  def setNoticeOptions: Action[JsValue] = auth.async(parse.json) { implicit request =>
    withBody[SetNoticeOptionsRequest] { body =>
      if (
        body.credentialId != request.credentialId || body.irAgentId != request.agentReference
      ) {
        Future.successful(Forbidden(Json.obj("message" -> "Agent details do not match")))
      } else {
        handle("setNoticeOptions") {
          service.setNoticeOptions(body).map(_ => Ok)
        }
      }
    }
  }

  private def withBody[B: Reads](f: B => Future[Result])
                                (implicit request: Request[JsValue]): Future[Result] =
    request.body.validate[B].fold(
      invalid => Future.successful(BadRequest(Json.obj("message" -> s"Invalid payload: $invalid"))),
      f
    )

  private def handle(method: String)(result: Future[Result]): Future[Result] =
    result.recover {
      case u: UpstreamErrorResponse =>
        Status(u.statusCode)(Json.obj("message" -> u.message))
      case NonFatal(t) =>
        logger.error(s"[SetNoticeOptionsController][$method] failed: ${t.getMessage}")
        InternalServerError(Json.obj("message" -> "Internal server error"))
    }
}