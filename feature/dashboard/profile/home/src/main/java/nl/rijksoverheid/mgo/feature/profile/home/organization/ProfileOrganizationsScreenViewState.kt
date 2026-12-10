package nl.rijksoverheid.mgo.feature.profile.home.organization

import nl.rijksoverheid.mgo.component.organization.MgoOrganization

/**
 * @param organizations The saved organizations, or null while they are not loaded yet.
 */
data class ProfileOrganizationsScreenViewState(
  val organizations: List<MgoOrganization>?,
)
