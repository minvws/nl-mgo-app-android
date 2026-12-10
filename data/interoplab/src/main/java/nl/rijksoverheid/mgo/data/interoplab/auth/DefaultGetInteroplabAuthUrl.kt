package nl.rijksoverheid.mgo.data.interoplab.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.nl.rijksoverheid.mgo.framework.network.executeRequest
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Named

/**
 * Requests an authentication URL from our proxy in order to authenticate with Interoplab.
 *
 * The returned URL should be opened in the browser to let the user complete the authentication
 * flow with Interoplab.
 *
 * This is for development purposes only, so we don't handle missing data gracefully (e.g. a
 * missing [MgoDataService] on the organization results in a crash rather than a proper error).
 */
internal class DefaultGetInteroplabAuthUrl
  @Inject
  constructor(
    private val okHttpClient: OkHttpClient,
    @Named("dvaApiBaseUrl") private val dvaApiBaseUrl: String,
    private val environmentRepository: EnvironmentRepository,
  ) : GetInteroplabAuthUrl {
    private val json = Json.Default

    override suspend fun invoke(organization: MgoOrganization): Result<String> {
      val dataService = organization.dataServices!!.first()

      val requestBody =
        GetStateRequestBody(
          authorizationServerUrl = dataService.authEndpoint,
          tokenEndpointUrl = dataService.tokenEndpoint,
          medmijScope = organization.medMijId!!,
          clientTargetUrl = "${environmentRepository.getEnvironment().deeplinkHost}://app/interoplab",
        )

      val request =
        Request
          .Builder()
          .url("$dvaApiBaseUrl/getstate")
          .post(json.encodeToString(requestBody).toRequestBody("application/json".toMediaType()))
          .build()

      return okHttpClient.executeRequest(request).mapCatching { response ->
        json.decodeFromString<GetStateResponseBody>(response.body.string()).urlToRequest
      }
    }
  }

@Serializable
data class GetStateRequestBody(
  @SerialName("authorization_server_url") val authorizationServerUrl: String,
  @SerialName("token_endpoint_url") val tokenEndpointUrl: String,
  @SerialName("medmij_scope") val medmijScope: String,
  @SerialName("client_target_url") val clientTargetUrl: String,
)

@Serializable
data class GetStateResponseBody(
  @SerialName("url_to_request") val urlToRequest: String,
)
