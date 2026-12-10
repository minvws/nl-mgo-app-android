package nl.rijksoverheid.mgo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.mgo.onboarding.OnboardingRepository
import nl.rijksoverheid.mgo.component.theme.theme.KEY_APP_THEME
import nl.rijksoverheid.mgo.component.theme.theme.setAppTheme
import nl.rijksoverheid.mgo.data.pft.PftRepository
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_FLAG_SECURE
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_SKIP_DIGID_LOGIN
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.javascript.JavascriptEngineRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import nl.rijksoverheid.mgo.init.FhirResponseSyncer
import nl.rijksoverheid.mgo.navigation.dashboard.DashboardNavigation
import nl.rijksoverheid.mgo.navigation.digid.DigidNavigation
import nl.rijksoverheid.mgo.navigation.onboarding.OnboardingNavigation
import nl.rijksoverheid.mgo.reset.ResetApp
import nl.rijksoverheid.mgo.vad.VadActivityTracker
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class MainViewModel
  @Inject
  constructor(
    savedStateHandle: SavedStateHandle,
    private val featureToggleRepository: FeatureToggleRepository,
    private val resetApp: ResetApp,
    private val fhirResponseSyncer: FhirResponseSyncer,
    private val pftRepository: PftRepository,
    private val javascriptEngineRepository: JavascriptEngineRepository,
    private val vadTokensStore: VadSessionStore,
    private val vadActivityTracker: VadActivityTracker,
    private val onboardingRepository: OnboardingRepository,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("sharedPreferencesMgoKeyValueStorage") val keyValueStorage: MgoKeyValueStorage,
  ) : ViewModel() {
    private companion object {
      const val KEY_PROCESS_RESTORED = "process_restored"
    }

    private val _flagSecureFeatureToggle = MutableSharedFlow<Boolean>(replay = 1, extraBufferCapacity = 1)
    val flagSecureFeatureToggle = _flagSecureFeatureToggle.asSharedFlow()

    private val _navigateDialog = MutableSharedFlow<Any>(extraBufferCapacity = 1)
    val navigateDialog = _navigateDialog.asSharedFlow()

    init {
      viewModelScope.launch {
        // Initialize javascript runtime
        launch(ioDispatcher) {
          // Create javascript engine
          javascriptEngineRepository.create()
          // Load javascript file for hcim parser
          javascriptEngineRepository.load("mgo-hcim-api.iife.js")
          // Load javascript file for dicom parser
          javascriptEngineRepository.load("mgo-dicom-api.iife.js")
        }

        // Start fetching FHIR data
        launch(ioDispatcher) {
          fhirResponseSyncer.invoke(coroutineContext).collect()
        }

        // Start syncing patient friendly terms
        launch(ioDispatcher) {
          pftRepository.sync()
        }

        // Handle if the flag secure (allow screenshots) feature toggle is enabled
        launch(ioDispatcher) {
          featureToggleRepository.observe(FEATURE_TOGGLE_FLAG_SECURE).collectLatest { entry ->
            _flagSecureFeatureToggle.tryEmit(entry.value)
          }
        }

        // Handle app theming
        launch {
          keyValueStorage.observe<Int>(KEY_APP_THEME).collectLatest { appTheme ->
            setAppTheme(appTheme)
          }
        }

        launch {
          if (!savedStateHandle.contains(KEY_PROCESS_RESTORED)) {
            Timber.d("VAD Tokens cleared")
            vadTokensStore.clear()
          }
        }

        launch {
          vadTokensStore.init()
        }
      }

      savedStateHandle[KEY_PROCESS_RESTORED] = true
    }

    /**
     * Get the first navigation destination to show when launching the app.
     */
    fun getStartDestination(): Any =
      when {
        !getFinishedOnboarding() -> {
          OnboardingNavigation.Root
        }

        else -> {
          if (featureToggleRepository.get(FEATURE_TOGGLE_SKIP_DIGID_LOGIN).value) {
            DashboardNavigation.Root
          } else {
            DigidNavigation.Root
          }
        }
      }

    fun onUserActive() {
      viewModelScope.launch(ioDispatcher) {
        vadActivityTracker.onInteraction()
      }
    }

    fun resetApp() {
      // Resetting logs out at the VAD, which is a network call
      viewModelScope.launch(ioDispatcher) {
        resetApp.invoke()
      }
    }

    fun getFinishedOnboarding(): Boolean = onboardingRepository.getFinishedOnboarding()
  }
