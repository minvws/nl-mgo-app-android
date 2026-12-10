package nl.rijksoverheid.mgo.feature.profile.home

/**
 * @param amountOfOrganizations The amount of saved organizations, or null while it is not loaded yet.
 */
data class ProfileScreenViewState(
  val amountOfOrganizations: Int?,
  val showAdvancedScreen: Boolean,
)
