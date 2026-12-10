package nl.rijksoverheid.mgo.feature.digid.vad

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.confirm.ConfirmTokens
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.text.Charsets

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class ParseConfirmCallbackTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo-tst://app/login")
  private val codeVerifier = "a".repeat(43)
  private val clientId = "client-id"

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: The callback contains an authorization code and the token endpoint accepts it
      testServer.enqueueJson(
        json =
          """
          {
            "access_token": "access-token",
            "token_type": "Bearer",
            "expires_in": 3600,
            "refresh_token": "refresh-token",
            "authorization_details": [
              {
                "type": "minvws:vad:confirm:token:v1",
                "list_of_consent": "eyJ.wul"
              }
            ]
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Parsing the callback
      val result =
        parseConfirmCallback().invoke(
          callbackString = "mgo-tst://app/login?code=auth-code&state=abc",
          redirectUri = redirectUri,
          tokenEndpointString = testServer.url(),
          codeVerifierString = codeVerifier,
        )

      // Then: The tokens are returned
      assertTrue(result.isSuccess)
      val tokens = result.getOrThrow()
      assertEquals("access-token", tokens.accessToken.value)
      assertEquals("refresh-token", tokens.refreshToken.value)

      // Then: The token request uses the callback code and the stored verifier
      val request = testServer.getRequest()
      assertEquals("POST", request!!.method)
      val body = URLDecoder.decode(request.body.readUtf8(), Charsets.UTF_8)
      assertTrue(body.contains("code=auth-code"))
      assertTrue(body.contains("code_verifier=$codeVerifier"))
      assertTrue(body.contains("redirect_uri=$redirectUri"))
    }

  @Test
  fun testInvokeMissingCallback() =
    runTest {
      val result =
        parseConfirmCallback().invoke(
          callbackString = null,
          redirectUri = redirectUri,
          tokenEndpointString = "https://vad.example/token",
          codeVerifierString = codeVerifier,
        )

      assertEquals("Missing callback uri", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeMissingCode() =
    runTest {
      val result =
        parseConfirmCallback().invoke(
          callbackString = "mgo-tst://app/login?state=abc",
          redirectUri = redirectUri,
          tokenEndpointString = "https://vad.example/token",
          codeVerifierString = codeVerifier,
        )

      assertEquals("Missing code query parameter in callback uri", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeMissingTokenEndpoint() =
    runTest {
      val result =
        parseConfirmCallback().invoke(
          callbackString = "mgo-tst://app/login?code=auth-code",
          redirectUri = redirectUri,
          tokenEndpointString = null,
          codeVerifierString = codeVerifier,
        )

      assertEquals("Missing token endpoint", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeMissingCodeVerifier() =
    runTest {
      val result =
        parseConfirmCallback().invoke(
          callbackString = "mgo-tst://app/login?code=auth-code",
          redirectUri = redirectUri,
          tokenEndpointString = "https://vad.example/token",
          codeVerifierString = null,
        )

      assertEquals("Missing code verifier", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeTokenFailure() =
    runTest {
      // Given: The token endpoint rejects the authorization code
      testServer.enqueueJson(
        json =
          """
          {
            "error": "invalid_grant",
            "error_description": "Code expired"
          }
          """.trimIndent(),
        headers = jsonHeaders,
        responseCode = 400,
      )

      // When: Parsing the callback
      val result =
        parseConfirmCallback().invoke(
          callbackString = "mgo-tst://app/login?code=auth-code",
          redirectUri = redirectUri,
          tokenEndpointString = testServer.url(),
          codeVerifierString = codeVerifier,
        )

      // Then: The token failure is returned
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("code=invalid_grant"))
    }

  private fun parseConfirmCallback() =
    ParseConfirmCallback(
      confirmTokens =
        ConfirmTokens(
          vadClientId = clientId,
          vadTokenStore =
            VadSessionStore(
              clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
              keyValueStore = TestKeyValueStore(),
              featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
            ),
          vadWulStore = VadWulStore(TestKeyValueStore()),
        ),
    )
}
