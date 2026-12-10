package nl.rijksoverheid.mgo.feature.dashboard.bottombar

import kotlinx.serialization.Serializable

/**
 * Represents the root navigation of the bottom bar item.
 */
sealed class BottomBarItemNavigation {
  @Serializable
  data object Overview : BottomBarItemNavigation()

  @Serializable
  data object MedicalRecord : BottomBarItemNavigation()

  @Serializable
  data object Profile : BottomBarItemNavigation()
}
