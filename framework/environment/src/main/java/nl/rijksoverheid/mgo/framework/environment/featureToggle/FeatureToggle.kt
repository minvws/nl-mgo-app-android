package nl.rijksoverheid.mgo.framework.environment.featureToggle

import nl.rijksoverheid.mgo.framework.storage.keyvalue.KeyValueStorageKey

/**
 * @param options The values that can be chosen for this toggle. When empty, the toggle is expected to be a [Boolean] switch.
 */
data class FeatureToggle<T>(
  val id: KeyValueStorageKey,
  val name: String,
  val description: String,
  val initialValue: T,
  val linkedTo: KeyValueStorageKey? = null,
  val options: List<FeatureToggleOption<T>> = emptyList(),
)
