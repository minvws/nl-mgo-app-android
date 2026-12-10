package nl.rijksoverheid.mgo.feature.localisation.manual.vad

import androidx.core.net.toUri
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.vad.create.GenerateVadCreate
import nl.rijksoverheid.mgo.data.vad.create.StartCreate
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import java.net.URI
import javax.inject.Inject
import javax.inject.Named

open class FetchCreateUrl
  @Inject
  constructor(
    private val fetchDiscovery: FetchDiscovery,
    private val generateVadCreate: GenerateVadCreate,
    private val startCreate: StartCreate,
    @param:Named("vadClientId") private val vadClientId: String,
  ) {
    open operator fun invoke(
      redirectUri: URI,
      organizations: List<MgoOrganization>,
    ): Result<FetchCreateUrlResult> {
      // Fetch discovery to get the endpoints
      val organizationIds = organizations.map { organization -> organization.id }
      val discoveryResult = fetchDiscovery.invoke()
      return discoveryResult.mapCatching { discovery ->
        // Create object with required data to make the request
        val vadCreate = generateVadCreate(organizationIds)

        // Execute request
        val startCreateResult = startCreate.invoke(create = vadCreate, redirectUri = redirectUri, discovery = discovery)
        return startCreateResult.mapCatching { startCreate ->

          // Create the url that the browser needs to open
          val url =
            discovery.authorizationEndpointURI
              .toString()
              .toUri()
              .buildUpon()
              .appendQueryParameter("client_id", vadClientId)
              .appendQueryParameter("request_uri", startCreate.requestUri.toString())
              .build()
              .toString()

          return Result.success(
            FetchCreateUrlResult(
              url = url,
              tokenEndpoint = discovery.tokenEndpointURI.toString(),
              codeVerifier = vadCreate.codeVerifier,
            ),
          )
        }
      }
    }
  }
