package nl.rijksoverheid.mgo.data.vad.login

import com.nimbusds.oauth2.sdk.AuthorizationRequest
import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.PushedAuthorizationRequest
import com.nimbusds.oauth2.sdk.PushedAuthorizationResponse
import com.nimbusds.oauth2.sdk.ResponseType
import com.nimbusds.oauth2.sdk.Scope
import com.nimbusds.oauth2.sdk.id.ClientID
import com.nimbusds.oauth2.sdk.id.State
import com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import com.nimbusds.oauth2.sdk.rar.AuthorizationDetail
import com.nimbusds.oauth2.sdk.rar.AuthorizationType
import com.nimbusds.openid.connect.sdk.AuthenticationRequest
import com.nimbusds.openid.connect.sdk.Nonce
import com.nimbusds.openid.connect.sdk.OIDCScopeValue
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import nl.rijksoverheid.mgo.data.vad.VAD_LOGIN_AUTHORIZATION_DETAILS_TYPE
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named

class StartLogin
  @Inject
  constructor(
    @Named("vadClientId") private val vadClientId: String,
  ) {
    operator fun invoke(
      redirectUri: URI,
      discovery: OIDCProviderMetadata,
    ): Result<StartLoginResult> {
      val pkce = CodeVerifier()
      val state = State()
      val nonce = Nonce()

      val details =
        listOf(
          AuthorizationDetail
            .Builder(
              AuthorizationType(VAD_LOGIN_AUTHORIZATION_DETAILS_TYPE),
            ).build(),
        )

      val authRequest =
        AuthenticationRequest
          .Builder(
            ResponseType.CODE,
            Scope(OIDCScopeValue.OPENID),
            ClientID(vadClientId),
            redirectUri,
          ).endpointURI(discovery.authorizationEndpointURI)
          .state(state)
          .nonce(nonce)
          .codeChallenge(pkce, CodeChallengeMethod.S256)
          .authorizationDetails(details)
          .build()

      val http =
        PushedAuthorizationRequest(
          discovery.pushedAuthorizationRequestEndpointURI,
          authRequest,
        ).toHTTPRequest()

      val parResponse =
        try {
          PushedAuthorizationResponse.parse(http.sendWithTimeouts())
        } catch (e: IOException) {
          return Result.failure(e)
        } catch (e: ParseException) {
          return Result.failure(e)
        }
      if (!parResponse.indicatesSuccess()) {
        val err = parResponse.toErrorResponse().errorObject
        return Result.failure(IOException("PAR failed: code=${err.code} desc=${err.description} http=${err.httpStatusCode}"))
      }

      val uri =
        AuthorizationRequest
          .Builder(
            parResponse.toSuccessResponse().requestURI,
            ClientID(vadClientId),
          ).endpointURI(discovery.authorizationEndpointURI)
          .build()
          .toURI()

      val pendingLogin =
        VadPendingLogin(
          state = state.value,
          nonce = nonce.value,
          codeVerifier = pkce.value,
          tokenEndpointUrl = discovery.tokenEndpointURI.toString(),
          issuer = discovery.issuer.value,
          jwkSetUrl = discovery.jwkSetURI.toString(),
          idTokenSigningAlgorithms = discovery.idTokenJWSAlgs.orEmpty().map { algorithm -> algorithm.name },
        )
      val result = StartLoginResult(authUri = uri, pendingLogin = pendingLogin)

      return Result.success(result)
    }
  }
