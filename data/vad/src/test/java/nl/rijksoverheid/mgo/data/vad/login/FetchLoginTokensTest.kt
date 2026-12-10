package nl.rijksoverheid.mgo.data.vad.login

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Date

class FetchLoginTokensTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val jsonHeaders = listOf("Content-Type" to "application/json")
  private val redirectUri = URI("mgo://app/login")
  private val authorizationCode = "auth-code"
  private val expectedNonce = "nonce"
  private val issuer = "https://vad.example"
  private val clientId = "client-id"

  @Test
  fun testInvokeSuccess() =
    runTest {
      // Given: A pending login and a successful OIDC token response with a valid id token
      val codeVerifier = CodeVerifier()
      val pendingLogin = pendingLogin(codeVerifier = codeVerifier.value)
      val idTokenJwt = signedIdToken(nonce = expectedNonce)
      enqueueTokenResponse(idTokenJwt)
      enqueueJwks()

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: VAD tokens are returned, including the id token
      Assert.assertTrue(result.isSuccess)
      val tokens = result.getOrThrow()
      Assert.assertEquals("access-token", tokens.accessToken.value)
      Assert.assertEquals("refresh-token", tokens.refreshToken?.value)
      Assert.assertEquals(idTokenJwt, tokens.idToken.serialize())

      // Then: The token request includes PKCE and client id
      val request = testServer.getRequest()
      Assert.assertNotNull(request)
      Assert.assertEquals("POST", request!!.method)
      val body = request.body.readUtf8()
      Assert.assertTrue(body.contains("grant_type=authorization_code"))
      Assert.assertTrue(body.contains("code=auth-code"))
      Assert.assertTrue(body.contains("client_id=$clientId"))
      Assert.assertTrue(body.contains("code_verifier=${codeVerifier.value}"))
    }

  @Test
  fun testInvokeHttpFailure() =
    runTest {
      // Given: A pending login and a token error response
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value)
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

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: A non-200 token response becomes a failure with the OAuth error and body
      Assert.assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      Assert.assertTrue(error is IOException)
      Assert.assertTrue(error!!.message!!.contains("code=invalid_grant"))
      Assert.assertTrue(error.message!!.contains("desc=Code expired"))
      Assert.assertTrue(error.message!!.contains("http=400"))
      Assert.assertTrue(error.message!!.contains("\"error\": \"invalid_grant\""))
    }

  @Test
  fun testInvokeHttp500IncludesBody() =
    runTest {
      // Given: The token endpoint returns an HTML error page
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value)
      val html = "<html><title>server error</title></html>"
      testServer.enqueueJson(
        json = html,
        headers = listOf("Content-Type" to "text/html"),
        responseCode = 500,
      )

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: The HTML page is returned as a failure instead of a thrown parse exception
      Assert.assertTrue(result.isFailure)
      val error = result.exceptionOrNull()
      Assert.assertTrue(error is IOException)
      Assert.assertTrue(error!!.message!!.contains("code=null"))
      Assert.assertTrue(error.message!!.contains("http=500"))
      Assert.assertTrue(error.message!!.contains(html))
    }

  @Test
  fun testInvokeIdTokenNonceMismatch() =
    runTest {
      // Given: A token response whose id token nonce does not match the pending login
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value)
      enqueueTokenResponse(signedIdToken(nonce = "other-nonce"))
      enqueueJwks()

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: The id token validation fails
      Assert.assertTrue(result.isFailure)
      Assert.assertNotNull(result.exceptionOrNull())
    }

  @Test
  fun testInvokeIdTokenAlgorithmNotAdvertised() =
    runTest {
      // Given: The provider only advertised RS256, but the id token is signed with ES256
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value, idTokenSigningAlgorithms = listOf("RS256"))
      enqueueTokenResponse(signedIdToken(nonce = expectedNonce))

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: The id token is rejected
      Assert.assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

  @Test
  fun testInvokeIdTokenSymmetricAlgorithmIsRejected() =
    runTest {
      // Given: The id token is signed with a symmetric algorithm, even though the provider advertised it
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value, idTokenSigningAlgorithms = listOf("HS256"))
      enqueueTokenResponse(hmacSignedIdToken(nonce = expectedNonce))

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: The id token is rejected
      Assert.assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

  @Test
  fun testInvokeFailsWithoutRefreshToken() =
    runTest {
      // Given: A valid token response without a refresh token
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value)
      enqueueTokenResponse(signedIdToken(nonce = expectedNonce), refreshToken = null)
      enqueueJwks()

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: A failure is returned instead of crashing on the missing refresh token
      Assert.assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

  @Test
  fun testInvokeNetworkFailure() =
    runTest {
      // Given: The token endpoint cannot be reached
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value, tokenEndpointUrl = "http://localhost:1")

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: The connection error is returned as a failure instead of being thrown
      Assert.assertTrue(result.exceptionOrNull() is IOException)
    }

  @Test
  fun testInvokeInvalidSuccessBody() =
    runTest {
      // Given: The token endpoint returns HTTP 200 with a body that is not a token response
      val pendingLogin = pendingLogin(codeVerifier = CodeVerifier().value)
      testServer.enqueueJson(json = "{}", headers = jsonHeaders)

      // When: Fetching tokens
      val result =
        getVadTokens().invoke(
          pendingLogin = pendingLogin,
          redirectUri = redirectUri,
          code = authorizationCode,
        )

      // Then: Parsing the body fails without throwing out of the call
      Assert.assertTrue(result.exceptionOrNull() is ParseException)
    }

  private fun getVadTokens() =
    LoginFetchTokens(
      vadClientId = clientId,
      vadTokensStore =
        VadSessionStore(
          clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
          keyValueStore = TestKeyValueStore(),
          featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
        ),
    )

  private fun pendingLogin(
    codeVerifier: String,
    tokenEndpointUrl: String = testServer.url(),
    idTokenSigningAlgorithms: List<String> = listOf("ES256"),
  ) = VadPendingLogin(
    state = "state",
    nonce = expectedNonce,
    codeVerifier = codeVerifier,
    tokenEndpointUrl = tokenEndpointUrl,
    issuer = issuer,
    jwkSetUrl = testServer.url() + "jwks",
    idTokenSigningAlgorithms = idTokenSigningAlgorithms,
  )

  private fun enqueueTokenResponse(
    idTokenJwt: String,
    refreshToken: String? = "refresh-token",
  ) {
    val refreshTokenField = if (refreshToken == null) "" else "\"refresh_token\": \"$refreshToken\","
    testServer.enqueueJson(
      json =
        """
        {
          "access_token": "access-token",
          "token_type": "Bearer",
          "expires_in": 3600,
          $refreshTokenField
          "id_token": "$idTokenJwt"
        }
        """.trimIndent(),
      headers = jsonHeaders,
    )
  }

  private fun enqueueJwks() {
    testServer.enqueueJson(
      json = """{"keys":[${idTokenKey.toPublicJWK().toJSONString()}]}""",
      headers = jsonHeaders,
    )
  }

  private fun signedIdToken(nonce: String): String {
    val now = Date()
    val claims =
      JWTClaimsSet
        .Builder()
        .issuer(issuer)
        .subject("user")
        .audience(clientId)
        .expirationTime(Date(now.time + 3_600_000))
        .issueTime(now)
        .claim("nonce", nonce)
        .build()
    val jwt =
      SignedJWT(
        JWSHeader
          .Builder(JWSAlgorithm.ES256)
          .keyID(idTokenKey.keyID)
          .type(JOSEObjectType.JWT)
          .build(),
        claims,
      )
    jwt.sign(ECDSASigner(idTokenKey))
    return jwt.serialize()
  }

  private fun hmacSignedIdToken(nonce: String): String {
    val now = Date()
    val claims =
      JWTClaimsSet
        .Builder()
        .issuer(issuer)
        .subject("user")
        .audience(clientId)
        .expirationTime(Date(now.time + 3_600_000))
        .issueTime(now)
        .claim("nonce", nonce)
        .build()
    val jwt = SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims)
    jwt.sign(MACSigner(ByteArray(32)))
    return jwt.serialize()
  }

  companion object {
    private val idTokenKey = ECKeyGenerator(Curve.P_256).keyID("1").generate()
  }
}
