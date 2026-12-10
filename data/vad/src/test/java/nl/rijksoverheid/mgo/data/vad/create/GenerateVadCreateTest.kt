package nl.rijksoverheid.mgo.data.vad.create

import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.oauth2.sdk.pkce.CodeChallenge
import com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import nl.rijksoverheid.mgo.data.vad.URA_CODE_SYSTEM
import nl.rijksoverheid.mgo.data.vad.VAD_CREATE_AUTHORIZATION_DETAILS_TYPE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateVadCreateTest {
  private val generateVadCreate = GenerateVadCreate()
  private val careProviders = listOf("ura-1", "ura-2")

  @Test
  fun testInvokeCreatesFreshValues() {
    // When: Preparing two create transactions
    val first = generateVadCreate(careProviders)
    val second = generateVadCreate(careProviders)

    // Then: State, nonce, PKCE verifier and recipient key are new for each transaction
    assertTrue(first.state.isNotBlank())
    assertNotEquals(first.state, second.state)
    assertTrue(first.nonce.isNotBlank())
    assertNotEquals(first.nonce, second.nonce)
    assertNotEquals(first.codeVerifier, second.codeVerifier)
    assertNotEquals(first.recipientPrivateJwk, second.recipientPrivateJwk)
  }

  @Test
  fun testInvokeUsesS256CodeChallenge() {
    // When: Preparing a create transaction
    val values = generateVadCreate(careProviders)

    // Then: The code challenge is the S256 hash of the verifier
    val expected =
      CodeChallenge.compute(
        CodeChallengeMethod.S256,
        CodeVerifier(values.codeVerifier),
      )
    assertEquals(expected.value, values.codeChallenge)
  }

  @Test
  fun testInvokeBuildsCreateAuthorizationDetails() {
    // When: Preparing a create transaction
    val values = generateVadCreate(careProviders)
    val detail = values.authorizationDetails.single()
    val privateKey = ECKey.parse(values.recipientPrivateJwk)

    // Then: care_providers follows the create:v1 identifier schema
    assertEquals(VAD_CREATE_AUTHORIZATION_DETAILS_TYPE, detail.type.value)
    val providers = detail.getField("care_providers") as List<*>
    assertEquals(
      listOf(
        mapOf("system" to URA_CODE_SYSTEM, "value" to "ura-1"),
        mapOf("system" to URA_CODE_SYSTEM, "value" to "ura-2"),
      ),
      providers,
    )
    assertEquals(null, detail.getField("recipient_key"))
    assertTrue(privateKey.isPrivate)
  }
}
