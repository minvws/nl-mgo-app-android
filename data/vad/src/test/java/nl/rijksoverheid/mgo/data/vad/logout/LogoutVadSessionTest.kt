package nl.rijksoverheid.mgo.data.vad.logout

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.minutes

class LogoutVadSessionTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val vadSessionStore =
    VadSessionStore(
      clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
      keyValueStore = TestKeyValueStore(),
      featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
    )

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A session and a logout endpoint that ends it
      givenSession()
      enqueueDiscovery()
      testServer.enqueueJson(json = "", responseCode = 204)

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: The logout succeeds and the local session is removed
      assertTrue(result.isSuccess)
      assertNull(vadSessionStore.get())

      // Then: The request is a POST with the access token and exactly the JSON accept header
      testServer.getRequest()
      val request = testServer.getRequest()
      assertNotNull(request)
      assertEquals("POST", request!!.method)
      assertEquals("/logout", request.path)
      assertEquals("Bearer access-token", request.getHeader("Authorization"))
      assertEquals("application/json", request.getHeader("Accept"))
    }

  @Test
  fun testInvokeKeepsWul() =
    runTest {
      // Given: A session and a WUL
      val vadWulStore = VadWulStore(TestKeyValueStore())
      givenSession()
      vadWulStore.store("eyJ.wul")
      enqueueDiscovery()
      testServer.enqueueJson(json = "", responseCode = 204)

      // When: Logging out
      logoutVadSession().invoke()

      // Then: The WUL is kept, so the choices can be confirmed again after a next login
      assertEquals("eyJ.wul", vadWulStore.get())
    }

  @Test
  fun testInvokeWithoutSession() =
    runTest {
      // Given: No session

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: There is nothing to log out, so it succeeds without calling the VAD
      assertTrue(result.isSuccess)
    }

  @Test
  fun testInvokeInvalidToken() =
    runTest {
      // Given: The access token is expired
      givenSession()
      enqueueDiscovery()
      testServer.enqueueJson(
        json = """{"error": "invalid_token", "error_description": "The access token expired"}""",
        headers = jsonHeaders + ("WWW-Authenticate" to "Bearer error=\"invalid_token\""),
        responseCode = 401,
      )

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: The session has already ended, so the logout succeeds and the local session is removed
      assertTrue(result.isSuccess)
      assertNull(vadSessionStore.get())
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: The VAD returns a server error
      givenSession()
      enqueueDiscovery()
      testServer.enqueue500()

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: A failure with the status is returned, but the local session is still removed
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("http=500"))
      assertNull(vadSessionStore.get())
    }

  @Test
  fun testInvokeNetworkFailure() =
    runTest {
      // Given: The logout endpoint cannot be reached
      givenSession()
      enqueueDiscovery(logoutEndpoint = "http://localhost:1")

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: The connection error is returned as a failure, and the local session is removed
      assertTrue(result.exceptionOrNull() is IOException)
      assertNull(vadSessionStore.get())
    }

  @Test
  fun testInvokeFailsWhenDiscoveryFails() =
    runTest {
      // Given: Discovery returns a server error
      givenSession()
      testServer.enqueue500()

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: The discovery error is returned, and the local session is removed
      assertTrue(result.exceptionOrNull()!!.message!!.startsWith("Discovery failed"))
      assertNull(vadSessionStore.get())
    }

  @Test
  fun testInvokeFailsWhenEndpointIsMissingFromDiscovery() =
    runTest {
      // Given: Discovery does not contain the logout endpoint
      givenSession()
      enqueueDiscovery(logoutEndpoint = null)

      // When: Logging out
      val result = logoutVadSession().invoke()

      // Then: A failure is returned, and the local session is removed
      assertEquals("Missing required discovery property: vad_logout_endpoint", result.exceptionOrNull()?.message)
      assertNull(vadSessionStore.get())
    }

  private suspend fun givenSession() {
    vadSessionStore.store(accessTokenExpiresIn = 15.minutes, accessToken = "access-token", refreshToken = "refresh-token")
  }

  private fun enqueueDiscovery(logoutEndpoint: String? = "${testServer.url()}logout") {
    val issuer = testServer.url()
    val logoutEndpointField = logoutEndpoint?.let { "\"vad_logout_endpoint\": \"$it\"," }.orEmpty()
    testServer.enqueueJson(
      json =
        """
        {
          $logoutEndpointField
          "issuer": "$issuer",
          "authorization_endpoint": "${issuer}authorize",
          "pushed_authorization_request_endpoint": "${issuer}par",
          "token_endpoint": "${issuer}token",
          "jwks_uri": "${issuer}jwks",
          "response_types_supported": ["code"],
          "subject_types_supported": ["public"],
          "id_token_signing_alg_values_supported": ["RS256"],
          "authorization_details_types_supported": ["minvws:vad:login:authorization:v1"]
        }
        """.trimIndent(),
      headers = jsonHeaders,
    )
  }

  private fun logoutVadSession() =
    LogoutVadSession(
      vadSessionStore = vadSessionStore,
      fetchDiscovery = FetchDiscovery(vadUrl = testServer.url()),
    )
}
