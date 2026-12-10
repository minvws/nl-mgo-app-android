package nl.rijksoverheid.mgo.data.vad.wub

import com.nimbusds.common.contenttype.ContentType
import com.nimbusds.oauth2.sdk.http.HTTPRequest
import com.nimbusds.oauth2.sdk.util.URLUtils
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.sendWithTimeouts
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import java.io.IOException
import java.net.URI
import javax.inject.Inject

/**
 * Exchanges the most recent WUL for a WUB per care provider with consent.
 * WUL = wilsuitinglijst
 * WUB = wilsuitingbewijs
 */
class FetchWub
  @Inject
  constructor(
    private val vadSessionStore: VadSessionStore,
    private val vadWulStore: VadWulStore,
    private val fetchDiscovery: FetchDiscovery,
  ) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend operator fun invoke(): Result<VadWubs> {
      val session = vadSessionStore.get() ?: return Result.failure(IllegalStateException("No VAD session"))
      val wul = vadWulStore.get() ?: return Result.failure(IllegalStateException("No WUL"))
      val discovery = fetchDiscovery.invoke().getOrElse { error -> return Result.failure(error) }
      val endpoint =
        discovery.getCustomURIParameter("proof_of_consent_endpoint")
          ?: return Result.failure(IllegalStateException("Missing required discovery property: proof_of_consent_endpoint"))

      val httpResponse =
        try {
          wubRequest(
            endpoint = endpoint,
            accessToken = session.accessToken,
            wul = wul,
          ).sendWithTimeouts()
        } catch (e: IOException) {
          return Result.failure(e)
        }

      if (!httpResponse.indicatesSuccess()) {
        val body = httpResponse.body?.take(2000)
        return Result.failure(IOException("WUB call failed: http=${httpResponse.statusCode} body=$body"))
      }

      return try {
        Result.success(json.decodeFromString<VadWubs>(httpResponse.body.orEmpty()))
      } catch (e: IllegalArgumentException) {
        Result.failure(e)
      }
    }
  }

private fun wubRequest(
  endpoint: URI,
  accessToken: String,
  wul: String,
): HTTPRequest =
  HTTPRequest(HTTPRequest.Method.POST, endpoint).apply {
    authorization = "Bearer $accessToken"
    entityContentType = ContentType.APPLICATION_URLENCODED
    body = URLUtils.serializeParameters(mapOf("list_of_consent" to listOf(wul)))
  }
