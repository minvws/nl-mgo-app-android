package nl.rijksoverheid.mgo.data.vad.confirm

import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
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

class ConfirmTokensTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo://app/confirm")
  private val authorizationCode = "auth-code"
  private val clientId = "client-id"
  private val vadSessionStore =
    VadSessionStore(
      clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
      keyValueStore = TestKeyValueStore(),
      featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
    )
  private val vadWulStore = VadWulStore(TestKeyValueStore())

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A stored WUL and a token response with a new WUL
      vadWulStore.store("eyJ.old-wul")
      val codeVerifier = CodeVerifier()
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

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: The access token carries the authorization details
      assertTrue(result.isSuccess)
      val tokens = result.getOrThrow()
      assertEquals("access-token", tokens.accessToken.value)
      assertEquals("refresh-token", tokens.refreshToken.value)
      val detail = tokens.accessToken.authorizationDetails!!.single()
      assertEquals("minvws:vad:confirm:token:v1", detail.type.value)
      assertEquals("eyJ.wul", detail.getStringField("list_of_consent"))

      // Then: The new WUL replaces the old one and the tokens are stored
      assertEquals("eyJ.wul", vadWulStore.get())
      assertEquals("access-token", vadSessionStore.get()?.accessToken)

      // Then: The token request includes PKCE and client id, without an OIDC scope
      val request = testServer.getRequest()
      assertNotNull(request)
      assertEquals("POST", request!!.method)
      val body = request.body.readUtf8()
      assertTrue(body.contains("grant_type=authorization_code"))
      assertTrue(body.contains("code=auth-code"))
      assertTrue(body.contains("client_id=$clientId"))
      assertTrue(body.contains("code_verifier=${codeVerifier.value}"))
      assertFalse(body.contains("scope="))
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: The token endpoint returns an OAuth error
      val codeVerifier = CodeVerifier()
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

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: A non-200 token response becomes a failure with the OAuth error and body
      assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("code=invalid_grant"))
      assertTrue(error.message!!.contains("desc=Code expired"))
      assertTrue(error.message!!.contains("http=400"))
      assertTrue(error.message!!.contains("\"error\": \"invalid_grant\""))
    }

  @Test
  fun testInvokeHttp500IncludesBody() =
    runTest {
      // Given: The token endpoint returns an HTML error page
      val codeVerifier = CodeVerifier()
      val html = "<html><title>server error</title></html>"
      testServer.enqueueJson(
        json = html,
        headers = listOf("Content-Type" to "text/html"),
        responseCode = 500,
      )

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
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
      val codeVerifier = CodeVerifier()
      testServer.enqueueJson(
        json = "{}",
        headers = jsonHeaders,
      )

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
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
      val codeVerifier = CodeVerifier()
      val unreachableEndpoint = URI("http://localhost:1")

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
          tokenEndpoint = unreachableEndpoint,
        )

      // Then: The connection error is returned as a failure instead of being thrown
      assertTrue(result.isFailure)
      assertTrue(result.exceptionOrNull() is IOException)
    }

  @Test
  fun testInvokeFailsWithoutRefreshToken() =
    runTest {
      // Given: The token endpoint returns no refresh token
      val codeVerifier = CodeVerifier()
      testServer.enqueueJson(
        json =
          """
          {
            "access_token": "access-token",
            "token_type": "Bearer",
            "expires_in": 3600
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: A failure is returned instead of crashing on the missing refresh token
      assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

  @Test
  fun testInvokeFailsWithoutWul() =
    runTest {
      // Given: A stored WUL and a token endpoint that returns no new WUL
      vadWulStore.store("eyJ.old-wul")
      val codeVerifier = CodeVerifier()
      testServer.enqueueJson(
        json =
          """
          {
            "access_token": "access-token",
            "token_type": "Bearer",
            "expires_in": 3600,
            "refresh_token": "refresh-token"
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Exchanging the authorization code
      val result =
        confirmTokens().invoke(
          codeVerifier = codeVerifier.value,
          redirectUri = redirectUri,
          code = authorizationCode,
          tokenEndpoint = URI(testServer.url()),
        )

      // Then: A failure is returned and the current WUL and tokens are not replaced
      assertEquals("Token response missing list_of_consent", result.exceptionOrNull()?.message)
      assertEquals("eyJ.old-wul", vadWulStore.get())
      assertNull(vadSessionStore.get())
    }

  private fun confirmTokens() =
    ConfirmTokens(
      vadClientId = clientId,
      vadTokenStore = vadSessionStore,
      vadWulStore = vadWulStore,
    )
}
