package nl.rijksoverheid.mgo.data.vad

import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.http.HTTPResponse

internal const val VAD_CONNECT_TIMEOUT_MILLIS = 10_000
internal const val VAD_READ_TIMEOUT_MILLIS = 15_000

/**
 * Sends the request with a connect and read timeout. Nimbus has no timeouts by default, so without them a request to a
 * server that does not respond waits forever.
 */
internal fun HTTPRequest.sendWithTimeouts(): HTTPResponse {
  connectTimeout = VAD_CONNECT_TIMEOUT_MILLIS
  readTimeout = VAD_READ_TIMEOUT_MILLIS
  return send()
}
