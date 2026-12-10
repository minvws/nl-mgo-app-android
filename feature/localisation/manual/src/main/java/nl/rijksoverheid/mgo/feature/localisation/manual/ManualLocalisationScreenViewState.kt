package nl.rijksoverheid.mgo.feature.localisation.manual

import nl.rijksoverheid.mgo.component.organization.MgoOrganization

data class ManualLocalisationScreenViewState(
  val loading: Boolean,
  val query: String,
  val savedOrganizations: List<MgoOrganization>?,
  val searchedOrganizations: List<MgoOrganization>?,
  val error: Error?,
) {
  companion object {
    val initialState = ManualLocalisationScreenViewState(loading = false, query = "", savedOrganizations = null, searchedOrganizations = null, error = null)
  }

  sealed class Error {
    data object Client : Error()

    data object Server : Error()
  }
}
