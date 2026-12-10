package nl.rijksoverheid.mgo.data.vad.logout

import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.http.HTTPResponse
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import timber.log.Timber
import java.io.IOException
import java.net.URI
import javax.inject.Inject

private const val DISCOVERY_LOGOUT_ENDPOINT = "vad_logout_endpoint"
private const val HTTP_NO_CONTENT = 204
private const val HTTP_UNAUTHORIZED = 401

/**
 * Ends the VAD session of the user. The VAD revokes the refresh token and invalidates the access tokens.
 *
 * The local session is always removed, also when the logout call fails: without a session no refresh happens anymore,
 * and a session that the VAD did not end expires after its idle timeout. The WUL is kept, so it can be confirmed
 * again after a next login.
 */
class LogoutVadSession
  @Inject
  constructor(
    private val vadSessionStore: VadSessionStore,
    private val fetchDiscovery: FetchDiscovery,
  ) {
    /**
     * @return Success when the VAD ended the session or the session had already ended, a failure when the VAD could
     * not be told. In both cases the local session is removed.
     */
    suspend operator fun invoke(): Result<Unit> {
      val session = vadSessionStore.get()
      if (session == null) {
        Timber.d("VAD logout skipped: no VAD session")
        return Result.success(Unit)
      }
      val result =
        try {
          logout(accessToken = session.accessToken)
        } finally {
          vadSessionStore.clear()
        }
      result
        .onSuccess { Timber.d("VAD logout succeeded") }
        .onFailure { error -> Timber.d(error, "VAD logout failed") }
      return result
    }

    private suspend fun logout(accessToken: String): Result<Unit> {
      val discovery = fetchDiscovery.invoke().getOrElse { error -> return Result.failure(error) }
      val endpoint =
        discovery.getCustomURIParameter(DISCOVERY_LOGOUT_ENDPOINT)
          ?: return Result.failure(IllegalStateException("Missing required discovery property: $DISCOVERY_LOGOUT_ENDPOINT"))

      val httpResponse =
        try {
          logoutRequest(endpoint = endpoint, accessToken = accessToken).sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }

      return when {
        httpResponse.statusCode == HTTP_NO_CONTENT -> Result.success(Unit)
        // The access token is expired or invalid, so the session has already ended or ends after the idle timeout
        httpResponse.isInvalidToken() -> Result.success(Unit)
        else -> {
          val body = httpResponse.body?.take(2000)
          Result.failure(IOException("Logout call failed: http=${httpResponse.statusCode} body=$body"))
        }
      }
    }
  }

private fun logoutRequest(
  endpoint: URI,
  accessToken: String,
): HTTPRequest =
  HTTPRequest(HTTPRequest.Method.POST, endpoint).apply {
    authorization = "Bearer $accessToken"
    // The VAD returns errors as an HTML page for any other value than exactly this one
    accept = "application/json"
  }

private fun HTTPResponse.isInvalidToken(): Boolean =
  statusCode == HTTP_UNAUTHORIZED &&
    (body?.contains("\"invalid_token\"") == true || getHeaderValue("WWW-Authenticate")?.contains("invalid_token") == true)
