package nl.rijksoverheid.mgo.data.vad.refresh

import com.nimbusds.oauth2.sdk.AccessTokenResponse
import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.RefreshTokenGrant
import com.nimbusds.oauth2.sdk.Scope
import com.nimbusds.oauth2.sdk.TokenErrorResponse
import com.nimbusds.oauth2.sdk.TokenRequest
import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.http.HTTPResponse
import com.nimbusds.oauth2.sdk.id.ClientID
import com.nimbusds.oauth2.sdk.token.RefreshToken
import com.nimbusds.oauth2.sdk.token.Tokens
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named
import kotlin.time.Duration.Companion.seconds

class RefreshTokens
  @Inject
  constructor(
    @Named("vadClientId") private val vadClientId: String,
    private val vadTokensStore: VadSessionStore,
  ) {
    suspend operator fun invoke(
      refreshToken: String,
      tokenEndpoint: URI,
    ): Result<Tokens> {
      val httpResponse =
        try {
          tokenRequest(
            tokenEndpoint = tokenEndpoint,
            clientId = vadClientId,
            refreshToken = refreshToken,
          ).sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }

      if (!httpResponse.indicatesSuccess()) {
        return Result.failure(httpResponse.toTokenFailure())
      }

      val tokensResult = httpResponse.toTokensResult()
      tokensResult.onSuccess { tokens ->
        vadTokensStore.store(
          accessTokenExpiresIn = tokens.accessToken.lifetime.seconds,
          accessToken = tokens.accessToken.value,
          // The server does not have to send a new refresh token, in that case the current one stays valid
          refreshToken = tokens.refreshToken?.value ?: refreshToken,
        )
      }
      return tokensResult
    }
  }

private fun tokenRequest(
  tokenEndpoint: URI,
  clientId: String,
  refreshToken: String,
): HTTPRequest =
  TokenRequest(
    tokenEndpoint,
    ClientID(clientId),
    RefreshTokenGrant(RefreshToken(refreshToken)),
    null as Scope?,
  ).toHTTPRequest()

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
