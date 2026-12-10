package nl.rijksoverheid.mgo.data.vad.discovery

import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI

class FetchDiscoveryTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")

  @Test
  fun testFetchDiscoverySuccess() {
    // Given: Discovery succeeds with all required properties
    val issuer = testServer.url()
    testServer.enqueueJson(json = discoveryJson(issuer = issuer), headers = jsonHeaders)

    // When: Fetching discovery
    val result = FetchDiscovery(vadUrl = issuer).invoke()

    // Then: Endpoints are returned
    assertTrue(result.isSuccess)
    val endpoints = result.getOrThrow()
    assertEquals(URI("${issuer}authorize"), endpoints.authorizationEndpointURI)
    assertEquals(URI("${issuer}par"), endpoints.pushedAuthorizationRequestEndpointURI)
    assertEquals(URI("${issuer}token"), endpoints.tokenEndpointURI)
    assertEquals(issuer, endpoints.issuer.value)
    assertEquals(URI("${issuer}jwks"), endpoints.jwkSetURI)
  }

  @Test
  fun testFetchDiscoveryHttpFailure() {
    // Given: Discovery returns a server error
    testServer.enqueue500()

    // When: Fetching discovery
    val result = FetchDiscovery(vadUrl = testServer.url()).invoke()

    // Then: Failure is returned
    assertTrue(result.isFailure)
    val error = result.exceptionOrNull()
    assertTrue(error is IOException)
    assertTrue(error!!.message!!.startsWith("Discovery failed: http=500"))
  }

  @Test
  fun testFetchDiscoveryIssuerMismatch() {
    // Given: Discovery issuer does not match the configured VAD url
    val issuer = testServer.url()
    testServer.enqueueJson(json = discoveryJson(issuer = "https://vad.example"), headers = jsonHeaders)

    // When: Fetching discovery
    val result = FetchDiscovery(vadUrl = issuer).invoke()

    // Then: Failure is returned
    assertEquals("Issuer does not match", result.exceptionOrNull()?.message)
  }

  @Test
  fun testFetchDiscoveryMissingRequiredProperties() {
    // Given: Discovery misses required properties
    val issuer = testServer.url()
    testServer.enqueueJson(
      json =
        discoveryJson(
          issuer = issuer,
          pushedAuthorizationRequestEndpoint = null,
        ),
      headers = jsonHeaders,
    )

    // When: Fetching discovery
    val result = FetchDiscovery(vadUrl = issuer).invoke()

    // Then: Failure is returned
    assertEquals(
      "Missing required discovery properties: pushed_authorization_request_endpoint",
      result.exceptionOrNull()?.message,
    )
  }

  @Test
  fun testFetchDiscoveryMissingLoginAuthorizationDetailsType() {
    // Given: Discovery does not advertise login:v1
    val issuer = testServer.url()
    testServer.enqueueJson(
      json = discoveryJson(issuer = issuer, authorizationDetailsTypes = listOf("other:type")),
      headers = jsonHeaders,
    )

    // When: Fetching discovery
    val result = FetchDiscovery(vadUrl = issuer).invoke()

    // Then: Failure is returned
    assertEquals(
      "Missing required authorization details type: minvws:vad:login:authorization:v1",
      result.exceptionOrNull()?.message,
    )
  }

  private fun discoveryJson(
    issuer: String,
    authorizationEndpoint: String? = "${issuer}authorize",
    pushedAuthorizationRequestEndpoint: String? = "${issuer}par",
    tokenEndpoint: String? = "${issuer}token",
    jwksUri: String? = "${issuer}jwks",
    authorizationDetailsTypes: List<String>? = listOf("minvws:vad:login:authorization:v1"),
  ): String {
    val fields =
      buildList {
        add("\"issuer\":\"$issuer\"")
        authorizationEndpoint?.let { add("\"authorization_endpoint\":\"$it\"") }
        pushedAuthorizationRequestEndpoint?.let { add("\"pushed_authorization_request_endpoint\":\"$it\"") }
        tokenEndpoint?.let { add("\"token_endpoint\":\"$it\"") }
        jwksUri?.let { add("\"jwks_uri\":\"$it\"") }
        add("\"response_types_supported\":[\"code\"]")
        add("\"subject_types_supported\":[\"public\"]")
        add("\"id_token_signing_alg_values_supported\":[\"RS256\"]")
        authorizationDetailsTypes?.let { types ->
          add("\"authorization_details_types_supported\":[${types.joinToString { "\"$it\"" }}]")
        }
      }
    return "{${fields.joinToString(",")}}"
  }
}
