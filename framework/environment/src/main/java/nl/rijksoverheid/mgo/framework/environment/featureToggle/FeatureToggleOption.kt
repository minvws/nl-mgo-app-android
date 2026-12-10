package nl.rijksoverheid.mgo.framework.environment.featureToggle

/**
 * A selectable value for a [FeatureToggle] that is not a simple on/off switch.
 */
data class FeatureToggleOption<T>(
  val value: T,
  val label: String,
)
