package nl.rijksoverheid.mgo.data.vad.login

import com.nimbusds.openid.connect.sdk.AuthenticationResponseParser
import java.io.IOException
import java.net.URI
import javax.inject.Inject

typealias VadAuthorizationCode = String

class ParseAuthCallbackUri
  @Inject
  constructor() {
    operator fun invoke(
      callbackUri: String,
      expectedState: String,
    ): Result<VadAuthorizationCode> {
      return try {
        val response = AuthenticationResponseParser.parse(URI(callbackUri))
        val actualState =
          if (response.indicatesSuccess()) {
            response.toSuccessResponse().state
          } else {
            response.toErrorResponse().state
          }
        if (actualState?.value != expectedState) {
          return Result.failure(IllegalStateException("Authorization state mismatch"))
        }
        if (!response.indicatesSuccess()) {
          val err = response.toErrorResponse().errorObject
          Result.failure(
            IOException("Auth callback failed: code=${err.code} desc=${err.description} http=${err.httpStatusCode}"),
          )
        } else {
          Result.success(response.toSuccessResponse().authorizationCode.value)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }
