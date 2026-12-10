package nl.rijksoverheid.mgo.data.organization

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.MgoOrganizationDataService

typealias OrganizationId = String
typealias DataServiceId = String
typealias EndpointId = String

@Serializable
internal data class OrganizationInsert(
  val id: OrganizationId,
  @SerialName("medmij_id") val medmijId: String? = null,
  @SerialName("name") val displayName: String,
  @SerialName("search_blob") val searchBlob: String = "",
  @SerialName("address") val addressLine: String? = null,
  @SerialName("city") val city: String? = null,
  @SerialName("data_services") val dataServices: List<Organization.DataService>? = null,
)

@Serializable
internal data class Organization(
  val id: OrganizationId,
  @SerialName("medmij_id") val medmijId: String? = null,
  @SerialName("name") val displayName: String,
  @SerialName("search_blob") val searchBlob: String,
  @SerialName("address") val addressLine: String?,
  @SerialName("city") val city: String? = null,
  @SerialName("added") val added: Boolean? = false,
  @SerialName("data_services") val dataServices: List<DataService>? = null,
  @SerialName("permission") val permission: Boolean? = false,
) {
  @Serializable
  data class DataService(
    val id: DataServiceId,
    @SerialName("auth_endpoint") val authEndpointId: String,
    @SerialName("token_endpoint") val tokenEndpointId: String,
    @SerialName("resource_endpoint") val resourceEndpointId: String,
  )
}

internal fun Organization.toMgoOrganization(
  supportedDataServiceIds: List<String>,
  getEndpoint: (id: EndpointId) -> String?,
) = MgoOrganization(
  id = id,
  medMijId = medmijId,
  name = displayName,
  address = addressLine,
  city = city,
  dataServices =
    dataServices?.mapNotNull { dataService ->
      dataService.toMgoOrganizationDataService(isSupported = supportedDataServiceIds.contains(dataService.id), getEndpoint = getEndpoint)
    },
  added = added ?: false,
  permission = permission ?: false,
)

internal fun Organization.DataService.toMgoOrganizationDataService(
  isSupported: Boolean,
  getEndpoint: (id: EndpointId) -> String?,
): MgoOrganizationDataService? {
  val resourceEndpoint = getEndpoint(resourceEndpointId) ?: return null
  val authEndpoint = getEndpoint(authEndpointId) ?: return null
  val tokenEndpoint = getEndpoint(tokenEndpointId) ?: return null
  return MgoOrganizationDataService(
    id = id,
    resourceEndpoint = resourceEndpoint,
    authEndpoint = authEndpoint,
    tokenEndpoint = tokenEndpoint,
    isSupported = isSupported,
  )
}
