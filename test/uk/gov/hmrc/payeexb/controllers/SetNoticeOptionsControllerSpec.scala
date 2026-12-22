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

import org.mockito.Mockito.{reset, verify, never, when}
import org.mockito.ArgumentMatchers.any
import org.scalatest.BeforeAndAfterEach
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.mvc.ControllerComponents
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.payeexb.controllers.actions.FakeIdentifierAction
import uk.gov.hmrc.payeexb.models.SetNoticeOptionsRequest
import uk.gov.hmrc.payeexb.service.ClientListService
import uk.gov.hmrc.http.HttpResponse

import scala.concurrent.{ExecutionContext, Future}

class SetNoticeOptionsControllerSpec
  extends AnyFreeSpec
    with Matchers
    with MockitoSugar
    with BeforeAndAfterEach {

  private implicit val ec: ExecutionContext = ExecutionContext.global

  private val cc: ControllerComponents = stubControllerComponents()
  private val service: ClientListService = mock[ClientListService]

  private val controller = new SetNoticeOptionsController(cc, service, new FakeIdentifierAction(cc.parsers))

  private val credentialId = FakeIdentifierAction.credentialId
  private val agentReference = FakeIdentifierAction.agentReference

  private val requestModel = SetNoticeOptionsRequest(
    credentialId = credentialId,
    irAgentId = agentReference,
    setSubServices = "P6|P9|P9B",
    unsetSubServices = "P6B|SL12",
    timestamp = "2026-12-18T12:00:00Z",
    serviceName = "PAYE"
  )

  private val requestBody: JsValue = Json.toJson(requestModel)

  private def postJson(body: JsValue): Future[Result] =
    controller.setNoticeOptions(
      FakeRequest(POST, "/")
        .withHeaders(CONTENT_TYPE -> JSON)
        .withBody(body)
    )

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(service)
  }

  "setNoticeOptions" - {

    "return 200 when the request is valid" in {
      when(service.setNoticeOptions(any[SetNoticeOptionsRequest])(any[HeaderCarrier]))
        .thenReturn(Future.successful(HttpResponse(200)))

      val result = postJson(requestBody)

      status(result) mustBe OK
    }

    "return 400 when the request body is invalid" in {
      val result = postJson(Json.obj("somethingElse" -> "invalid"))

      status(result) mustBe BAD_REQUEST

      verify(service, never())
        .setNoticeOptions(any[SetNoticeOptionsRequest])(any[HeaderCarrier])
    }

    "return 403 when the credential ID does not match" in {
      val body = requestBody.as[play.api.libs.json.JsObject] ++
        Json.obj("credentialId" -> "different-credential")

      val result = postJson(body)

      status(result) mustBe FORBIDDEN

      verify(service, never())
        .setNoticeOptions(any[SetNoticeOptionsRequest])(any[HeaderCarrier])
    }

    "return 403 when the agent reference does not match" in {
      val body = requestBody.as[play.api.libs.json.JsObject] ++
        Json.obj("irAgentId" -> "different-agent")

      val result = postJson(body)

      status(result) mustBe FORBIDDEN

      verify(service, never())
        .setNoticeOptions(any[SetNoticeOptionsRequest])(any[HeaderCarrier])
    }

    "return 500 when the service fails unexpectedly" in {
      when(service.setNoticeOptions(any[SetNoticeOptionsRequest])(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("Unexpected error")))

      val result = postJson(requestBody)

      status(result) mustBe INTERNAL_SERVER_ERROR
    }
  }
}