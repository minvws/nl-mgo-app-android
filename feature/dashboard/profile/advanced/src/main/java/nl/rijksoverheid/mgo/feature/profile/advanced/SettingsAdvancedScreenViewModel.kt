package nl.rijksoverheid.mgo.feature.profile.advanced

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggle
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleEntry
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class SettingsAdvancedScreenViewModel
  @Inject
  constructor(
    private val featureToggleRepository: FeatureToggleRepository,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    private val initialViewState =
      SettingsAdvancedScreenViewState(
        featureToggles = featureToggleRepository.get().visibleFeatureToggles(),
      )
    private val _viewState =
      featureToggleRepository.observe().map { toggles ->
        SettingsAdvancedScreenViewState(
          featureToggles = toggles.visibleFeatureToggles(),
        )
      }
    val viewState = _viewState.stateIn(viewModelScope, SharingStarted.Lazily, initialViewState)

    fun setToggle(
      toggle: FeatureToggle<*>,
      value: Any,
    ) {
      viewModelScope.launch(ioDispatcher) {
        featureToggleRepository.set(toggle = toggle, value = value)
      }
    }
  }

/**
 * Returns feature toggles that should be shown in the advanced settings list.
 * Toggles with [FeatureToggle.linkedTo] are only visible when that linked toggle is enabled.
 */
internal fun List<FeatureToggleEntry<*>>.visibleFeatureToggles(): List<FeatureToggleEntry<*>> {
  val valuesById = associate { it.toggle.id to it.value }
  return filter { entry ->
    val linkedTo = entry.toggle.linkedTo ?: return@filter true
    valuesById[linkedTo] == true
  }
}
