package nl.rijksoverheid.mgo.framework.environment.featureToggle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import javax.inject.Inject
import javax.inject.Named

val FEATURE_TOGGLE_FLAG_SECURE =
  FeatureToggle(
    id = "FEATURE_TOGGLE_FLAG_SECURE",
    name = "Flag secure",
    description = "Schermafbeeldingen zijn uitgeschakeld in productie om privacy te waarborgen. Schakel dit in om screenshots te kunnen maken.",
    initialValue = true,
  )

val FEATURE_TOGGLE_SKIP_DIGID_LOGIN =
  FeatureToggle(
    id = "FEATURE_TOGGLE_SKIP_DIGID_LOGIN",
    name = "Skip login",
    description = "Sla de DigiD-inlogstap over bij het eerste opstarten van de app.",
    initialValue = false,
  )

/**
 * Overrides the VAD access token lifetime (in seconds) returned by the backend.
 * A value of [VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND] means the backend value is used.
 */
const val VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND = 0

val FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN =
  FeatureToggle(
    id = "FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN",
    name = "VAD sessieduur",
    description = "Overschrijf de sessieduur van de vad.",
    initialValue = VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND,
    options =
      listOf(
        FeatureToggleOption(value = VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND, label = "VAD Backend"),
        FeatureToggleOption(value = 70, label = "1 minuut 10 seconden"),
        FeatureToggleOption(value = 90, label = "1 minuut 30 seconden"),
        FeatureToggleOption(value = 120, label = "2 minuten"),
        FeatureToggleOption(value = 180, label = "3 minuten"),
      ),
  )

private val featureToggles: List<FeatureToggle<out Any>> =
  listOf(FEATURE_TOGGLE_FLAG_SECURE, FEATURE_TOGGLE_SKIP_DIGID_LOGIN, FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN)

class FeatureToggleRepository
  @Inject
  constructor(
    @Named("sharedPreferencesMgoKeyValueStorage") private val keyValueStore: MgoKeyValueStorage,
  ) {
    fun get(): List<FeatureToggleEntry<*>> = featureToggles.map { toggle -> get(toggle) }

    fun <T : Any> get(toggle: FeatureToggle<T>): FeatureToggleEntry<T> =
      FeatureToggleEntry(
        toggle = toggle,
        value = keyValueStore.get(toggle.id) ?: toggle.initialValue,
      )

    fun observe(): Flow<List<FeatureToggleEntry<*>>> {
      val flows = featureToggles.map { toggle -> observe(toggle) }
      return combine(flows) { it.toList() }
    }

    fun <T : Any> observe(toggle: FeatureToggle<T>): Flow<FeatureToggleEntry<T>> =
      keyValueStore.observe<T>(toggle.id).map { value ->
        FeatureToggleEntry(
          toggle = toggle,
          value = value ?: toggle.initialValue,
        )
      }

    fun <T : Any> set(
      toggle: FeatureToggle<out Any?>,
      value: T,
    ) {
      keyValueStore.save(toggle.id, value)
    }
  }
