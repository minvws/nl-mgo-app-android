package nl.rijksoverheid.mgo.data.vad

import com.nimbusds.oauth2.sdk.http.HTTPRequest
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.net.URI

class VadHttpTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  @Test
  fun testSendWithTimeoutsSetsTimeouts() {
    // Given: A request to a server that responds
    testServer.enqueueJson(json = "{}", headers = listOf("Content-Type" to "application/json"))
    val request = HTTPRequest(HTTPRequest.Method.GET, URI(testServer.url()))

    // When: Sending the request
    val response = request.sendWithTimeouts()

    // Then: The request was sent with a connect and read timeout, which Nimbus does not set by default
    assertEquals(200, response.statusCode)
    assertEquals(VAD_CONNECT_TIMEOUT_MILLIS, request.connectTimeout)
    assertEquals(VAD_READ_TIMEOUT_MILLIS, request.readTimeout)
  }
}
