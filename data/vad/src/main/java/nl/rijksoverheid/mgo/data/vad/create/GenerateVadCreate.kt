package nl.rijksoverheid.mgo.data.vad.create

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
import nl.rijksoverheid.mgo.data.vad.URA_CODE_SYSTEM
import nl.rijksoverheid.mgo.data.vad.VAD_CREATE_AUTHORIZATION_DETAILS_TYPE
import javax.inject.Inject

class GenerateVadCreate
  @Inject
  constructor() {
    operator fun invoke(careProviders: List<String>): VadCreate {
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
            .Builder(AuthorizationType(VAD_CREATE_AUTHORIZATION_DETAILS_TYPE))
            .field(
              "care_providers",
              careProviders.map { ura -> mapOf("system" to URA_CODE_SYSTEM, "value" to ura) },
            ).build(),
        )

      return VadCreate(
        state = state.value,
        nonce = nonce.value,
        codeVerifier = codeVerifier.value,
        codeChallenge = codeChallenge.value,
        recipientPrivateJwk = recipientKey.toJSONString(),
        authorizationDetails = authorizationDetails,
      )
    }
  }
