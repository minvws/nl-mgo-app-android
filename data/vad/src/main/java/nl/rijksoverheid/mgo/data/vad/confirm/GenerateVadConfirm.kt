package nl.rijksoverheid.mgo.data.vad.confirm

import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.oauth2.sdk.id.State
import com.nimbusds.oauth2.sdk.pkce.CodeChallenge
import com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import com.nimbusds.oauth2.sdk.rar.AuthorizationDetail
import com.nimbusds.oauth2.sdk.rar.AuthorizationType
import com.nimbusds.openid.connect.sdk.Nonce
import nl.rijksoverheid.mgo.data.vad.VAD_CONFIRM_AUTHORIZATION_DETAILS_TYPE
import javax.inject.Inject

/**
 * Prepares a confirm transaction for the given WUL. The WUL is sent to the VAD unchanged.
 */
class GenerateVadConfirm
  @Inject
  constructor() {
    operator fun invoke(wul: String): VadConfirm {
      val state = State()
      val nonce = Nonce()
      val codeVerifier = CodeVerifier()
      val codeChallenge = CodeChallenge.compute(CodeChallengeMethod.S256, codeVerifier)
      val recipientKey =
        ECKeyGenerator(Curve.P_256)
          .keyUse(KeyUse.ENCRYPTION)
          .generate()

      val authorizationDetails =
        listOf(
          AuthorizationDetail
            .Builder(AuthorizationType(VAD_CONFIRM_AUTHORIZATION_DETAILS_TYPE))
            // The VAD test environment expects this field name, the documentation does not name it yet.
            .field("list_of_consent_jwe", wul)
            .build(),
        )

      return VadConfirm(
        state = state.value,
        nonce = nonce.value,
        codeVerifier = codeVerifier.value,
        codeChallenge = codeChallenge.value,
        recipientPrivateJwk = recipientKey.toJSONString(),
        authorizationDetails = authorizationDetails,
      )
    }
  }
