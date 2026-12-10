package nl.rijksoverheid.mgo.feature.digid.vad

import androidx.core.net.toUri
import com.nimbusds.oauth2.sdk.token.Tokens
import nl.rijksoverheid.mgo.data.vad.confirm.ConfirmTokens
import java.net.URI
import javax.inject.Inject

open class ParseConfirmCallback
  @Inject
  constructor(
    private val confirmTokens: ConfirmTokens,
  ) {
    open suspend operator fun invoke(
      callbackString: String?,
      redirectUri: URI,
      tokenEndpointString: String?,
      codeVerifierString: String?,
    ): Result<Tokens> {
      if (callbackString == null) {
        return Result.failure(IllegalStateException("Missing callback uri"))
      }
      val callbackUri = callbackString.toUri()
      val code = callbackUri.getQueryParameter("code") ?: return Result.failure(IllegalStateException("Missing code query parameter in callback uri"))
      val tokenEndpoint = tokenEndpointString ?: return Result.failure(IllegalStateException("Missing token endpoint"))
      val codeVerifier = codeVerifierString ?: return Result.failure(IllegalStateException("Missing code verifier"))
      val result =
        confirmTokens(codeVerifier = codeVerifier, redirectUri = URI(redirectUri.toString()), code = code, tokenEndpoint = URI.create(tokenEndpoint))
      return result
    }
  }
