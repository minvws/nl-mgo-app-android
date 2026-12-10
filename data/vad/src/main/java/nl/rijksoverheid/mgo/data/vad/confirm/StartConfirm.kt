package nl.rijksoverheid.mgo.data.vad.confirm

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
import com.nimbusds.openid.connect.sdk.OIDCScopeValue
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named

class StartConfirm
  @Inject
  constructor(
    @Named("vadClientId") private val vadClientId: String,
  ) {
    operator fun invoke(
      confirm: VadConfirm,
      redirectUri: URI,
      discovery: OIDCProviderMetadata,
    ): Result<StartConfirmResult> {
      val authorizationRequest =
        AuthorizationRequest
          .Builder(ResponseType.CODE, ClientID(vadClientId))
          .redirectionURI(redirectUri)
          .scope(Scope(OIDCScopeValue.OPENID))
          .state(State(confirm.state))
          .codeChallenge(CodeVerifier(confirm.codeVerifier), CodeChallengeMethod.S256)
          .customParameter("nonce", confirm.nonce)
          .authorizationDetails(confirm.authorizationDetails)
          .build()

      val http =
        PushedAuthorizationRequest(
          discovery.pushedAuthorizationRequestEndpointURI,
          authorizationRequest,
        ).toHTTPRequest()

      val httpResponse =
        try {
          http.sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }
      val parResponse =
        try {
          PushedAuthorizationResponse.parse(httpResponse)
        } catch (e: ParseException) {
          return Result.failure(e)
        }
      if (!parResponse.indicatesSuccess()) {
        val err = parResponse.toErrorResponse().errorObject
        val body = httpResponse.body?.take(2000)
        return Result.failure(
          IOException(
            "PAR failed: code=${err.code} desc=${err.description} http=${httpResponse.statusCode} body=$body",
          ),
        )
      }

      val success = parResponse.toSuccessResponse()
      return Result.success(
        StartConfirmResult(
          requestUri = success.requestURI,
          expiresInSeconds = success.lifetime,
        ),
      )
    }
  }
