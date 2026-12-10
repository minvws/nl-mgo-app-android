package nl.rijksoverheid.mgo.data.vad.confirm

import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.oauth2.sdk.pkce.CodeChallenge
import com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import nl.rijksoverheid.mgo.data.vad.VAD_CONFIRM_AUTHORIZATION_DETAILS_TYPE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateVadConfirmTest {
  private val generateVadConfirm = GenerateVadConfirm()
  private val wul = "eyJ.wul"

  @Test
  fun testInvokeCreatesFreshValues() {
    // When: Preparing two confirm transactions
    val first = generateVadConfirm(wul)
    val second = generateVadConfirm(wul)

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
    // When: Preparing a confirm transaction
    val values = generateVadConfirm(wul)

    // Then: The code challenge is the S256 hash of the verifier
    val expected =
      CodeChallenge.compute(
        CodeChallengeMethod.S256,
        CodeVerifier(values.codeVerifier),
      )
    assertEquals(expected.value, values.codeChallenge)
  }

  @Test
  fun testInvokeBuildsConfirmAuthorizationDetails() {
    // When: Preparing a confirm transaction
    val values = generateVadConfirm(wul)
    val detail = values.authorizationDetails.single()
    val privateKey = ECKey.parse(values.recipientPrivateJwk)

    // Then: The WUL is sent unchanged, without a new care provider selection
    assertEquals(VAD_CONFIRM_AUTHORIZATION_DETAILS_TYPE, detail.type.value)
    assertEquals(wul, detail.getStringField("list_of_consent_jwe"))
    assertEquals(null, detail.getField("care_providers"))
    assertEquals(null, detail.getField("recipient_key"))
    assertTrue(privateKey.isPrivate)
  }
}
