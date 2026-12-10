package nl.rijksoverheid.mgo.data.vad.create

import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import kotlin.text.Charsets

class StartCreateTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo://app/create")
  private val requestUri = "urn:ietf:params:oauth:request_uri:par-request"
  private val authorizeUri = URI("https://vad.example/authorize")
  private val tokenUri = URI("https://vad.example/token")
  private val issuer = "https://vad.example"
  private val jwkSetUri = URI("https://vad.example/jwks")
  private val careProviders = listOf("ura-1", "ura-2")

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A create transaction
      val create = GenerateVadCreate().invoke(careProviders)
      val discovery = discovery()
      testServer.enqueueJson(
        json =
          """
          {
            "request_uri": "$requestUri",
            "expires_in": 60
          }
          """.trimIndent(),
        headers = jsonHeaders,
        responseCode = 201,
      )

      // When: Pushing the create authorization request
      val result = pushVadCreate().invoke(create = create, redirectUri = redirectUri, discovery = discovery)

      // Then: The PAR response is returned
      assertTrue(result.isSuccess)
      val par = result.getOrThrow()
      assertEquals(URI(requestUri), par.requestUri)
      assertEquals(60L, par.expiresInSeconds)

      // Then: The body contains the create authorization request
      val request = testServer.getRequest()
      assertEquals("POST", request!!.method)
      val body = URLDecoder.decode(request.body.readUtf8(), Charsets.UTF_8)
      assertTrue(body.contains("client_id=client-id"))
      assertTrue(body.contains("response_type=code"))
      assertTrue(body.contains("redirect_uri=$redirectUri"))
      assertTrue(body.contains("state=${create.state}"))
      assertTrue(body.contains("code_challenge=${create.codeChallenge}"))
      assertTrue(body.contains("code_challenge_method=S256"))
      assertTrue(body.contains("scope=openid"))
      assertTrue(body.contains("nonce=${create.nonce}"))
      assertTrue(body.contains("minvws:vad:create:authorization:v1"))
      assertTrue(body.contains("ura-1"))
      assertEquals(null, request.getHeader("DPoP"))
    }

  @Test
  fun testInvokeHttpFailure() {
    // Given: PAR returns an error response
    val create = GenerateVadCreate().invoke(careProviders)
    val discovery = discovery()
    testServer.enqueueJson(
      json =
        """
        {
          "error": "invalid_request",
          "error_description": "Bad PAR"
        }
        """.trimIndent(),
      headers = jsonHeaders,
      responseCode = 400,
    )

    // When: Pushing the create authorization request
    val result = pushVadCreate().invoke(create = create, redirectUri = redirectUri, discovery = discovery)

    // Then: Failure is returned
    assertTrue(result.isFailure)
    val error = result.exceptionOrNull()
    assertTrue(error is IOException)
    assertTrue(error!!.message!!.startsWith("PAR failed:"))
    assertTrue(error.message!!.contains("400"))
  }

  private fun discovery(pushedAuthorizationRequestEndpoint: String = testServer.url()) =
    OIDCProviderMetadata.parse(
      """
      {
        "issuer": "$issuer",
        "authorization_endpoint": "$authorizeUri",
        "pushed_authorization_request_endpoint": "$pushedAuthorizationRequestEndpoint",
        "token_endpoint": "$tokenUri",
        "jwks_uri": "$jwkSetUri",
        "response_types_supported": ["code"],
        "subject_types_supported": ["public"],
        "id_token_signing_alg_values_supported": ["RS256"]
      }
      """.trimIndent(),
    )

  @Test
  fun testInvokeNetworkFailure() {
    // Given: The PAR endpoint cannot be reached
    val create = GenerateVadCreate().invoke(careProviders)
    val discovery = discovery(pushedAuthorizationRequestEndpoint = "http://localhost:1")

    // When: Pushing the create request
    val result = pushVadCreate().invoke(create = create, redirectUri = redirectUri, discovery = discovery)

    // Then: The connection error is returned as a failure instead of being thrown
    assertTrue(result.exceptionOrNull() is IOException)
  }

  private fun pushVadCreate() = StartCreate(vadClientId = "client-id")
}
