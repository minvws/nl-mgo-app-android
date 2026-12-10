package nl.rijksoverheid.mgo.feature.digid.vad

import androidx.core.net.toUri
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.confirm.GenerateVadConfirm
import nl.rijksoverheid.mgo.data.vad.confirm.StartConfirm
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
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
class FetchConfirmUrlTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo-tst://app/login")
  private val clientId = "client-id"
  private val requestUri = "urn:ietf:params:oauth:request_uri:par-request"
  private val authorizationEndpoint = "https://vad.example/authorize"
  private val tokenEndpoint = "https://vad.example/token"
  private val wul = "eyJ.wul"
  private val vadWulStore = VadWulStore(TestKeyValueStore())

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A stored WUL and discovery and the pushed authorization request succeed
      vadWulStore.store(wul)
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
        fetchConfirmUrl().invoke(redirectUri = redirectUri)

      // Then: The browser url, token endpoint and code verifier are returned
      assertTrue(result.isSuccess)
      val confirmUrl = result.getOrThrow()
      val url = confirmUrl.url.toUri()
      assertEquals(authorizationEndpoint, url.buildUpon().clearQuery().build().toString())
      assertEquals(clientId, url.getQueryParameter("client_id"))
      assertEquals(requestUri, url.getQueryParameter("request_uri"))
      assertEquals(tokenEndpoint, confirmUrl.tokenEndpoint)
      assertTrue(confirmUrl.codeVerifier.isNotEmpty())

      // Then: The pushed authorization request contains the stored WUL
      testServer.getRequest()
      val par = testServer.getRequest()
      assertEquals("POST", par!!.method)
      val body = URLDecoder.decode(par.body.readUtf8(), Charsets.UTF_8)
      assertTrue(body.contains("redirect_uri=$redirectUri"))
      assertTrue(body.contains("minvws:vad:confirm:authorization:v1"))
      assertTrue(body.contains(wul))
    }

  @Test
  fun testInvokeDiscoveryFailure() =
    runTest {
      // Given: A stored WUL and discovery returns a server error
      vadWulStore.store(wul)
      testServer.enqueue500()

      // When: Building the authorization url
      val result =
        fetchConfirmUrl().invoke(redirectUri = redirectUri)

      // Then: The discovery failure is returned
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.startsWith("Discovery failed: http=500"))
    }

  @Test
  fun testInvokeParFailure() =
    runTest {
      // Given: A stored WUL, discovery succeeds and the pushed authorization request fails
      vadWulStore.store(wul)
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
        fetchConfirmUrl().invoke(redirectUri = redirectUri)

      // Then: The pushed authorization failure is returned
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.startsWith("PAR failed:"))
      assertTrue(error.message!!.contains("400"))
    }

  @Test
  fun testInvokeFailsWithoutWul() {
    // Given: No stored WUL

    // When: Building the authorization url
    val result = fetchConfirmUrl().invoke(redirectUri = redirectUri)

    // Then: A failure is returned
    assertEquals("Missing WUL", result.exceptionOrNull()?.message)
  }

  private fun fetchConfirmUrl() =
    FetchConfirmUrl(
      fetchDiscovery = FetchDiscovery(vadUrl = testServer.url()),
      vadWulStore = vadWulStore,
      generateVadConfirm = GenerateVadConfirm(),
      startConfirm = StartConfirm(vadClientId = clientId),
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
      "authorization_details_types_supported": ["minvws:vad:login:authorization:v1", "minvws:vad:confirm:authorization:v1"]
    }
    """.trimIndent()
}
