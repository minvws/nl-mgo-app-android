package nl.rijksoverheid.mgo.data.vad.login

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jwt.SignedJWT
import com.nimbusds.oauth2.sdk.AuthorizationCode
import com.nimbusds.oauth2.sdk.AuthorizationCodeGrant
import com.nimbusds.oauth2.sdk.ParseException
import com.nimbusds.oauth2.sdk.Scope
import com.nimbusds.oauth2.sdk.TokenErrorResponse
import com.nimbusds.oauth2.sdk.TokenRequest
import com.nimbusds.oauth2.sdk.id.ClientID
import com.nimbusds.oauth2.sdk.id.Issuer
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier
import com.nimbusds.openid.connect.sdk.Nonce
import com.nimbusds.openid.connect.sdk.OIDCScopeValue
import com.nimbusds.openid.connect.sdk.OIDCTokenResponse
import com.nimbusds.openid.connect.sdk.token.OIDCTokens
import com.nimbusds.openid.connect.sdk.validators.IDTokenValidator
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named
import kotlin.time.Duration.Companion.seconds

class LoginFetchTokens
  @Inject
  constructor(
    @Named("vadClientId") private val vadClientId: String,
    private val vadTokensStore: VadSessionStore,
  ) {
    suspend operator fun invoke(
      pendingLogin: VadPendingLogin,
      redirectUri: URI,
      code: VadAuthorizationCode,
    ): Result<OIDCTokens> {
      val grant =
        AuthorizationCodeGrant(
          AuthorizationCode(code),
          redirectUri,
          CodeVerifier(pendingLogin.codeVerifier),
        )
      val httpRequest =
        TokenRequest(
          URI(pendingLogin.tokenEndpointUrl),
          ClientID(vadClientId),
          grant,
          Scope(OIDCScopeValue.OPENID),
        ).toHTTPRequest()

      val httpResponse =
        try {
          httpRequest.sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }
      if (!httpResponse.indicatesSuccess()) {
        val err = TokenErrorResponse.parse(httpResponse).errorObject
        val body = httpResponse.body?.take(2000)
        return Result.failure(
          IOException("Token call failed: code=${err.code} desc=${err.description} http=${err.httpStatusCode} body=$body"),
        )
      } else {
        val oidcTokens =
          try {
            OIDCTokenResponse.parse(httpResponse).oidcTokens
          } catch (e: ParseException) {
            return Result.failure(e)
          }
        oidcTokens.validateIdToken(pendingLogin, vadClientId).getOrElse { return Result.failure(it) }
        val refreshToken =
          oidcTokens.refreshToken ?: return Result.failure(IllegalStateException("Token response missing refresh token"))
        vadTokensStore.store(
          accessTokenExpiresIn = oidcTokens.accessToken.lifetime.seconds,
          accessToken = oidcTokens.accessToken.value,
          refreshToken = refreshToken.value,
        )
        return Result.success(oidcTokens)
      }
    }
  }

private fun OIDCTokens.validateIdToken(
  pendingLogin: VadPendingLogin,
  clientId: String,
): Result<Unit> {
  val jwt =
    idToken as? SignedJWT
      ?: return Result.failure(IllegalStateException("Token response missing signed id_token"))
  // Only accept an asymmetric algorithm that the provider advertised, instead of trusting the algorithm in the token
  val algorithm = jwt.header.algorithm
  if (algorithm.name !in pendingLogin.idTokenSigningAlgorithms || algorithm !in JWSAlgorithm.Family.SIGNATURE) {
    return Result.failure(IllegalStateException("Unexpected id_token signing algorithm: $algorithm"))
  }
  return try {
    IDTokenValidator(
      Issuer(pendingLogin.issuer),
      ClientID(clientId),
      algorithm,
      URI(pendingLogin.jwkSetUrl).toURL(),
    ).validate(jwt, Nonce(pendingLogin.nonce))
    Result.success(Unit)
  } catch (e: Exception) {
    Result.failure(e)
  }
}

private fun OIDCTokens.toVadTokens() =
  LoginTokens(
    idToken = idTokenString,
    accessToken = accessToken.value,
    refreshToken = refreshToken.value,
  )
