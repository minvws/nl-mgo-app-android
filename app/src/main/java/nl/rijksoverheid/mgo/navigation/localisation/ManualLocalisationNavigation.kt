package nl.rijksoverheid.mgo.navigation.localisation

import kotlinx.serialization.Serializable

/**
 * Represents all navigation destinations for manual health care provider search.
 */
@Serializable
sealed class ManualLocalisationNavigation {
  @Serializable
  data object Root : ManualLocalisationNavigation()

  @Serializable
  data object Manual : ManualLocalisationNavigation()
}
