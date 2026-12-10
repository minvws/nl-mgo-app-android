package nl.rijksoverheid.mgo.data.vad.confirm

import com.nimbusds.oauth2.sdk.AccessTokenResponse
import com.nimbusds.oauth2.sdk.AuthorizationCode
import com.nimbusds.oauth2.sdk.AuthorizationCodeGrant
import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.Scope
import com.nimbusds.oauth2.sdk.TokenErrorResponse
import com.nimbusds.oauth2.sdk.TokenRequest
import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.http.HTTPResponse
import com.nimbusds.oauth2.sdk.id.ClientID
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import com.nimbusds.oauth2.sdk.token.Tokens
import nl.rijksoverheid.mgo.data.vad.login.VadAuthorizationCode
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named
import kotlin.time.Duration.Companion.seconds

class ConfirmTokens
  @Inject
  constructor(
    @Named("vadClientId") private val vadClientId: String,
    private val vadTokenStore: VadSessionStore,
    private val vadWulStore: VadWulStore,
  ) {
    suspend operator fun invoke(
      codeVerifier: String,
      redirectUri: URI,
      code: VadAuthorizationCode,
      tokenEndpoint: URI,
    ): Result<Tokens> {
      val httpResponse =
        try {
          tokenRequest(
            tokenEndpoint = tokenEndpoint,
            clientId = vadClientId,
            redirectUri = redirectUri,
            code = code,
            codeVerifier = codeVerifier,
          ).sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }

      if (!httpResponse.indicatesSuccess()) {
        return Result.failure(httpResponse.toTokenFailure())
      }
      val tokens = httpResponse.toTokensResult().getOrElse { error -> return Result.failure(error) }
      val newRefreshToken =
        tokens.refreshToken ?: return Result.failure(IllegalStateException("Token response missing refresh token"))
      val wul =
        tokens.accessToken.authorizationDetails
          ?.firstNotNullOfOrNull { detail -> detail.getStringField("list_of_consent") }
          ?: return Result.failure(IllegalStateException("Token response missing list_of_consent"))
      vadWulStore.store(wul)
      vadTokenStore.store(
        accessTokenExpiresIn = tokens.accessToken.lifetime.seconds,
        accessToken = tokens.accessToken.value,
        refreshToken = newRefreshToken.value,
      )
      return Result.success(tokens)
    }
  }

private fun tokenRequest(
  tokenEndpoint: URI,
  clientId: String,
  redirectUri: URI,
  code: VadAuthorizationCode,
  codeVerifier: String,
): HTTPRequest {
  val grant =
    AuthorizationCodeGrant(
      AuthorizationCode(code),
      redirectUri,
      CodeVerifier(codeVerifier),
    )
  return TokenRequest(
    tokenEndpoint,
    ClientID(clientId),
    grant,
    null as Scope?,
  ).toHTTPRequest()
}

private fun HTTPResponse.toTokenFailure(): IOException {
  val err = TokenErrorResponse.parse(this).errorObject
  val body = body?.take(2000)
  return IOException("Token call failed: code=${err.code} desc=${err.description} http=${err.httpStatusCode} body=$body")
}

private fun HTTPResponse.toTokensResult(): Result<Tokens> =
  try {
    Result.success(AccessTokenResponse.parse(this).tokens)
  } catch (e: ParseException) {
    Result.failure(e)
  }
