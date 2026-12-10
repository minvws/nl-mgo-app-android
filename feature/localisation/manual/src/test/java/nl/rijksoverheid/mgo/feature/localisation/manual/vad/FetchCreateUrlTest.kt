package nl.rijksoverheid.mgo.feature.localisation.manual.vad

import androidx.core.net.toUri
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.vad.create.GenerateVadCreate
import nl.rijksoverheid.mgo.data.vad.create.StartCreate
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import kotlin.text.Charsets

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class FetchCreateUrlTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo-tst://app/login")
  private val clientId = "client-id"
  private val requestUri = "urn:ietf:params:oauth:request_uri:par-request"
  private val authorizationEndpoint = "https://vad.example/authorize"
  private val tokenEndpoint = "https://vad.example/token"

  @Test
  fun testInvokeSuccess() {
    // Given: Discovery and the pushed authorization request succeed
    val issuer = testServer.url()
    testServer.enqueueJson(json = discoveryJson(issuer = issuer), headers = jsonHeaders)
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

    // When: Building the authorization url
    val result =
      fetchCreateUrl().invoke(
        redirectUri = redirectUri,
        organizations = listOf(TEST_MGO_ORGANIZATION),
      )

    // Then: The browser url, token endpoint and code verifier are returned
    assertTrue(result.isSuccess)
    val createUrl = result.getOrThrow()
    val url = createUrl.url.toUri()
    assertEquals(authorizationEndpoint, url.buildUpon().clearQuery().build().toString())
    assertEquals(clientId, url.getQueryParameter("client_id"))
    assertEquals(requestUri, url.getQueryParameter("request_uri"))
    assertEquals(tokenEndpoint, createUrl.tokenEndpoint)
    assertTrue(createUrl.codeVerifier.isNotEmpty())

    // Then: The pushed authorization request contains the organization id
    testServer.getRequest()
    val par = testServer.getRequest()
    assertEquals("POST", par!!.method)
    val body = URLDecoder.decode(par.body.readUtf8(), Charsets.UTF_8)
    assertTrue(body.contains("redirect_uri=$redirectUri"))
    assertTrue(body.contains(TEST_MGO_ORGANIZATION.id))
  }

  @Test
  fun testInvokeDiscoveryFailure() {
    // Given: Discovery returns a server error
    testServer.enqueue500()

    // When: Building the authorization url
    val result =
      fetchCreateUrl().invoke(
        redirectUri = redirectUri,
        organizations = listOf(TEST_MGO_ORGANIZATION),
      )

    // Then: The discovery failure is returned
    assertTrue(result.isFailure)
    val error = result.exceptionOrNull()
    assertTrue(error is IOException)
    assertTrue(error!!.message!!.startsWith("Discovery failed: http=500"))
  }

  @Test
  fun testInvokeParFailure() {
    // Given: Discovery succeeds and the pushed authorization request fails
    val issuer = testServer.url()
    testServer.enqueueJson(json = discoveryJson(issuer = issuer), headers = jsonHeaders)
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

    // When: Building the authorization url
    val result =
      fetchCreateUrl().invoke(
        redirectUri = redirectUri,
        organizations = listOf(TEST_MGO_ORGANIZATION),
      )

    // Then: The pushed authorization failure is returned
    assertTrue(result.isFailure)
    val error = result.exceptionOrNull()
    assertTrue(error is IOException)
    assertTrue(error!!.message!!.startsWith("PAR failed:"))
    assertTrue(error.message!!.contains("400"))
  }

  private fun fetchCreateUrl() =
    FetchCreateUrl(
      fetchDiscovery = FetchDiscovery(vadUrl = testServer.url()),
      generateVadCreate = GenerateVadCreate(),
      startCreate = StartCreate(vadClientId = clientId),
      vadClientId = clientId,
    )

  private fun discoveryJson(issuer: String): String =
    """
    {
      "issuer": "$issuer",
      "authorization_endpoint": "$authorizationEndpoint",
      "pushed_authorization_request_endpoint": "$issuer",
      "token_endpoint": "$tokenEndpoint",
      "jwks_uri": "https://vad.example/jwks",
      "response_types_supported": ["code"],
      "subject_types_supported": ["public"],
      "id_token_signing_alg_values_supported": ["RS256"],
      "authorization_details_types_supported": ["minvws:vad:login:authorization:v1"]
    }
    """.trimIndent()
}
