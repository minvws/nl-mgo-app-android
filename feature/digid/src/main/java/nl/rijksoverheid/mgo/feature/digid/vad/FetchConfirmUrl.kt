package nl.rijksoverheid.mgo.feature.digid.vad

import androidx.core.net.toUri
import nl.rijksoverheid.mgo.data.vad.confirm.GenerateVadConfirm
import nl.rijksoverheid.mgo.data.vad.confirm.StartConfirm
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import java.net.URI
import javax.inject.Inject
import javax.inject.Named

open class FetchConfirmUrl
  @Inject
  constructor(
    private val fetchDiscovery: FetchDiscovery,
    private val vadWulStore: VadWulStore,
    private val generateVadConfirm: GenerateVadConfirm,
    private val startConfirm: StartConfirm,
    @param:Named("vadClientId") private val vadClientId: String,
  ) {
    open operator fun invoke(redirectUri: URI): Result<FetchConfirmUrlResult> {
      // The WUL from the create flow contains the choices that need to be confirmed
      val wul = vadWulStore.get() ?: return Result.failure(IllegalStateException("Missing WUL"))

      // Fetch discovery to get the endpoints
      val discoveryResult = fetchDiscovery.invoke()
      return discoveryResult.mapCatching { discovery ->
        // Create object with required data to make the request
        val vadConfirm = generateVadConfirm(wul)

        // Execute request
        val startConfirmResult = startConfirm.invoke(confirm = vadConfirm, redirectUri = redirectUri, discovery = discovery)
        return startConfirmResult.mapCatching { startConfirm ->

          // Create the url that the browser needs to open
          val url =
            discovery.authorizationEndpointURI
              .toString()
              .toUri()
              .buildUpon()
              .appendQueryParameter("client_id", vadClientId)
              .appendQueryParameter("request_uri", startConfirm.requestUri.toString())
              .build()
              .toString()

          return Result.success(
            FetchConfirmUrlResult(
              url = url,
              tokenEndpoint = discovery.tokenEndpointURI.toString(),
              codeVerifier = vadConfirm.codeVerifier,
            ),
          )
        }
      }
    }
  }
