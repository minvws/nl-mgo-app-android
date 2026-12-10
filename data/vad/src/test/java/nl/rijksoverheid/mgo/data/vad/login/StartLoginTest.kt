package nl.rijksoverheid.mgo.data.vad.login

import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import kotlin.text.Charsets

class StartLoginTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo://app/login")
  private val requestUri = "urn:ietf:params:oauth:request_uri:par-request"
  private val authorizeUri = URI("https://vad.example/authorize")
  private val tokenUri = URI("https://vad.example/token")
  private val issuer = "https://vad.example"
  private val jwkSetUri = URI("https://vad.example/jwks")

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: PAR succeeds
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

      // When: Starting login
      val result = startLogin().invoke(redirectUri = redirectUri, discovery = discovery)

      // Then: Auth uri and pending login are returned
      assertTrue(result.isSuccess)
      val parResult = result.getOrThrow()
      assertTrue(parResult.authUri.toString().startsWith("$authorizeUri"))
      assertTrue(parResult.authUri.toString().contains("request_uri="))
      assertTrue(parResult.authUri.toString().contains("client_id=client-id"))
      assertEquals(tokenUri.toString(), parResult.pendingLogin.tokenEndpointUrl)
      assertEquals(issuer, parResult.pendingLogin.issuer)
      assertEquals(jwkSetUri.toString(), parResult.pendingLogin.jwkSetUrl)
      assertFalse(parResult.pendingLogin.state.isBlank())
      assertFalse(parResult.pendingLogin.nonce.isBlank())
      assertFalse(parResult.pendingLogin.codeVerifier.isBlank())
      assertEquals(listOf("RS256"), parResult.pendingLogin.idTokenSigningAlgorithms)

      // Then: The PAR request includes PKCE, client id and authorization details
      val request = testServer.getRequest()
      assertNotNull(request)
      assertEquals("POST", request!!.method)
      val body = URLDecoder.decode(request.body.readUtf8(), Charsets.UTF_8)
      assertTrue(body.contains("client_id=client-id"))
      assertTrue(body.contains("response_type=code"))
      assertTrue(body.contains("scope=openid"))
      assertTrue(body.contains("code_challenge_method=S256"))
      assertTrue(body.contains("code_challenge="))
      assertTrue(body.contains("authorization_details="))
      assertTrue(body.contains("minvws:vad:login:authorization:v1"))
      assertFalse(body.contains("dpop_jkt="))
      assertEquals(null, request.getHeader("DPoP"))
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: PAR returns an error response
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

      // When: Starting login
      val result = startLogin().invoke(redirectUri = redirectUri, discovery = discovery)

      // Then: Failure is returned
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.startsWith("PAR failed:"))
      assertTrue(error.message!!.contains("400"))
    }

  @Test
  fun testInvokeNetworkFailure() =
    runTest {
      // Given: The PAR endpoint cannot be reached
      val discovery = discovery(pushedAuthorizationRequestEndpoint = "http://localhost:1")

      // When: Starting login
      val result = startLogin().invoke(redirectUri = redirectUri, discovery = discovery)

      // Then: The connection error is returned as a failure instead of being thrown
      assertTrue(result.exceptionOrNull() is IOException)
    }

  @Test
  fun testInvokeInvalidSuccessBody() =
    runTest {
      // Given: PAR succeeds with a body that is not a PAR response
      testServer.enqueueJson(json = "{}", headers = jsonHeaders, responseCode = 201)

      // When: Starting login
      val result = startLogin().invoke(redirectUri = redirectUri, discovery = discovery())

      // Then: Parsing the body fails without throwing out of the call
      assertTrue(result.exceptionOrNull() is ParseException)
    }

  private fun startLogin() = StartLogin(vadClientId = "client-id")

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
}
