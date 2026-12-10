package nl.rijksoverheid.mgo.data.vad.refresh

import com.nimbusds.oauth2.sdk.ParseException
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RefreshTokensTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val refreshToken = "refresh-token"
  private val clientId = "client-id"
  private val vadSessionStore =
    VadSessionStore(
      clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
      keyValueStore = TestKeyValueStore(),
      featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
    )

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: The token endpoint returns a new access token and a usable refresh token
      testServer.enqueueJson(
        json =
          """
          {
            "access_token": "access-token",
            "token_type": "Bearer",
            "expires_in": 900,
            "refresh_token": "next-refresh-token"
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: The new tokens are returned
      assertTrue(result.isSuccess)
      val tokens = result.getOrThrow()
      assertEquals("access-token", tokens.accessToken.value)
      assertEquals("next-refresh-token", tokens.refreshToken.value)
      assertEquals(900L, tokens.accessToken.lifetime)

      // Then: The body is a public-client refresh without a scope or DPoP proof
      val request = testServer.getRequest()
      assertNotNull(request)
      assertEquals("POST", request!!.method)
      val body = request.body.readUtf8()
      assertTrue(body.contains("grant_type=refresh_token"))
      assertTrue(body.contains("refresh_token=$refreshToken"))
      assertTrue(body.contains("client_id=$clientId"))
      assertFalse(body.contains("scope="))
      assertNull(request.getHeader("DPoP"))
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: The refresh token is no longer valid
      testServer.enqueueJson(
        json =
          """
          {
            "error": "invalid_grant",
            "error_description": "Refresh token expired"
          }
          """.trimIndent(),
        headers = jsonHeaders,
        responseCode = 400,
      )

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: A non-200 token response becomes a failure with the OAuth error and body
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("code=invalid_grant"))
      assertTrue(error.message!!.contains("desc=Refresh token expired"))
      assertTrue(error.message!!.contains("http=400"))
      assertTrue(error.message!!.contains("\"error\": \"invalid_grant\""))
    }

  @Test
  fun testInvokeHttp500IncludesBody() =
    runTest {
      // Given: The token endpoint returns an HTML error page
      val html = "<html><title>server error</title></html>"
      testServer.enqueueJson(
        json = html,
        headers = listOf("Content-Type" to "text/html"),
        responseCode = 500,
      )

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: The HTML page is returned as a failure instead of a thrown parse exception
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("code=null"))
      assertTrue(error.message!!.contains("http=500"))
      assertTrue(error.message!!.contains(html))
    }

  @Test
  fun testInvokeInvalidSuccessBody() =
    runTest {
      // Given: The token endpoint returns HTTP 200 with a body that is not a token response
      testServer.enqueueJson(
        json = "{}",
        headers = jsonHeaders,
      )

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: Parsing the body fails without throwing out of the call
      assertTrue(result.isFailure)
      assertTrue(result.exceptionOrNull() is ParseException)
    }

  @Test
  fun testInvokeNetworkFailure() =
    runTest {
      // Given: The token endpoint cannot be reached
      val unreachableEndpoint = URI("http://localhost:1")

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = unreachableEndpoint,
        )

      // Then: The connection error is returned as a failure instead of being thrown
      assertTrue(result.isFailure)
      assertTrue(result.exceptionOrNull() is IOException)
    }

  @Test
  fun testInvokeKeepsTheRefreshTokenWhenNoNewOneIsSent() =
    runTest {
      // Given: The token endpoint returns a new access token without a new refresh token
      testServer.enqueueJson(
        json =
          """
          {
            "access_token": "access-token",
            "token_type": "Bearer",
            "expires_in": 900
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Refreshing the session
      val result =
        refreshTokens().invoke(
          refreshToken = refreshToken,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: The current refresh token is stored with the new access token
      assertTrue(result.isSuccess)
      assertEquals("access-token", vadSessionStore.get()?.accessToken)
      assertEquals(refreshToken, vadSessionStore.get()?.refreshToken)
    }

  private fun refreshTokens() =
    RefreshTokens(
      vadClientId = clientId,
      vadTokensStore = vadSessionStore,
    )
}
