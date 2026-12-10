package nl.rijksoverheid.mgo.data.vad.wub

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.minutes

class FetchWubTest {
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
  private val vadWulStore = VadWulStore(TestKeyValueStore())

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A session, a WUL and an endpoint that returns a WUB per care provider
      givenSessionAndWul()
      enqueueDiscovery()
      testServer.enqueueJson(
        json =
          """
          {
            "list_of_consent_identifier": "wul-identifier",
            "proofs": [
              {
                "identifier": { "system": "http://fhir.nl/fhir/NamingSystem/ura", "value": "12345678" },
                "proof_of_consent": "wub-1"
              },
              {
                "identifier": { "system": "http://fhir.nl/fhir/NamingSystem/ura", "value": "87654321" },
                "proof_of_consent": "wub-2",
                "unknown_field": "ignored"
              }
            ]
          }
          """.trimIndent(),
        headers = jsonHeaders,
      )

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: The WUL identifier and a WUB per care provider are returned
      assertEquals(
        VadWubs(
          wulIdentifier = "wul-identifier",
          wubs =
            listOf(
              VadWub(
                identifier = VadCareProviderIdentifier(system = "http://fhir.nl/fhir/NamingSystem/ura", value = "12345678"),
                wub = "wub-1",
              ),
              VadWub(
                identifier = VadCareProviderIdentifier(system = "http://fhir.nl/fhir/NamingSystem/ura", value = "87654321"),
                wub = "wub-2",
              ),
            ),
        ),
        result.getOrThrow(),
      )

      // Then: The request contains the access token and the form encoded WUL
      testServer.getRequest()
      val request = testServer.getRequest()
      assertNotNull(request)
      assertEquals("POST", request!!.method)
      assertEquals("/wilsuitingsbewijzen", request.path)
      assertEquals("Bearer access-token", request.getHeader("Authorization"))
      assertTrue(request.getHeader("Content-Type")!!.startsWith("application/x-www-form-urlencoded"))
      assertEquals("list_of_consent=eyJ.wul%2Bvalue", request.body.readUtf8())
    }

  @Test
  fun testInvokeReturnsEmptyListWithoutWubs() =
    runTest {
      // Given: None of the care providers have consent
      givenSessionAndWul()
      enqueueDiscovery()
      testServer.enqueueJson(
        json = """{"list_of_consent_identifier": "wul-identifier", "proofs": []}""",
        headers = jsonHeaders,
      )

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: No WUBs are returned
      assertEquals(VadWubs(wulIdentifier = "wul-identifier", wubs = emptyList()), result.getOrThrow())
    }

  @Test
  fun testInvokeFailsWithoutSession() =
    runTest {
      // Given: A WUL, but no session
      vadWulStore.store("eyJ.wul+value")

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: A failure is returned
      assertEquals("No VAD session", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeFailsWithoutWul() =
    runTest {
      // Given: A session, but no WUL
      vadSessionStore.store(accessTokenExpiresIn = 15.minutes, accessToken = "access-token", refreshToken = "refresh-token")

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: A failure is returned
      assertEquals("No WUL", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeFailsWhenDiscoveryFails() =
    runTest {
      // Given: Discovery returns a server error
      givenSessionAndWul()
      testServer.enqueue500()

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: The discovery error is returned
      assertTrue(result.exceptionOrNull()!!.message!!.startsWith("Discovery failed"))
    }

  @Test
  fun testInvokeFailsWhenEndpointIsMissingFromDiscovery() =
    runTest {
      // Given: Discovery does not contain the WUB endpoint
      givenSessionAndWul()
      enqueueDiscovery(wubEndpoint = null)

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: A failure is returned
      assertEquals("Missing required discovery property: proof_of_consent_endpoint", result.exceptionOrNull()?.message)
    }

  @Test
  fun testInvokeNetworkFailure() =
    runTest {
      // Given: The WUB endpoint cannot be reached
      givenSessionAndWul()
      enqueueDiscovery(wubEndpoint = "http://localhost:1")

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: The connection error is returned as a failure instead of being thrown
      assertTrue(result.exceptionOrNull() is IOException)
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: The WUL is not the most recent one of the session
      givenSessionAndWul()
      enqueueDiscovery()
      testServer.enqueueJson(
        json = """{"error": "invalid_request", "error_description": "Outdated WUL"}""",
        headers = jsonHeaders,
        responseCode = 400,
      )

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: A failure with the status and the error is returned
      val error = result.exceptionOrNull()
      assertTrue(error is IOException)
      assertTrue(error!!.message!!.contains("http=400"))
      assertTrue(error.message!!.contains("invalid_request"))
    }

  @Test
  fun testInvokeInvalidSuccessBody() =
    runTest {
      // Given: The endpoint returns HTTP 200 with the old body that is a list of WUBs
      givenSessionAndWul()
      enqueueDiscovery()
      testServer.enqueueJson(json = "[]", headers = jsonHeaders)

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: Parsing the body fails without throwing out of the call
      assertTrue(result.exceptionOrNull() is SerializationException)
    }

  @Test
  fun testInvokeEmptySuccessBody() =
    runTest {
      // Given: The endpoint returns HTTP 200 without a body
      givenSessionAndWul()
      enqueueDiscovery()
      testServer.enqueue200()

      // When: Requesting the WUBs
      val result = fetchWub().invoke()

      // Then: Parsing the missing body fails without throwing out of the call
      assertTrue(result.exceptionOrNull() is SerializationException)
    }

  private suspend fun givenSessionAndWul() {
    vadSessionStore.store(accessTokenExpiresIn = 15.minutes, accessToken = "access-token", refreshToken = "refresh-token")
    vadWulStore.store("eyJ.wul+value")
  }

  private fun enqueueDiscovery(wubEndpoint: String? = "${testServer.url()}wilsuitingsbewijzen") {
    val issuer = testServer.url()
    val wubEndpointField = wubEndpoint?.let { "\"proof_of_consent_endpoint\": \"$it\"," }.orEmpty()
    testServer.enqueueJson(
      json =
        """
        {
          $wubEndpointField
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

  private fun fetchWub() =
    FetchWub(
      vadSessionStore = vadSessionStore,
      vadWulStore = vadWulStore,
      fetchDiscovery = FetchDiscovery(vadUrl = testServer.url()),
    )
}
