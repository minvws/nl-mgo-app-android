package nl.rijksoverheid.mgo.feature.profile.advanced

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_FLAG_SECURE
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_SKIP_DIGID_LOGIN
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.environment.featureToggle.VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsAdvancedScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()
  private val keyValueStore = MemoryMgoKeyValueStorage()
  private val featureToggleRepository = FeatureToggleRepository(keyValueStore)

  private lateinit var viewModel: SettingsAdvancedScreenViewModel

  @Before
  fun setup() {
    viewModel = SettingsAdvancedScreenViewModel(featureToggleRepository = featureToggleRepository, ioDispatcher = mainDispatcherRule.testDispatcher)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun testSetToggle() =
    runTest {
      viewModel.viewState.test {
        // Given: Toggle is false
        val firstViewState = awaitItem()
        assertFalse(firstViewState.featureToggles.first { it.toggle == FEATURE_TOGGLE_SKIP_DIGID_LOGIN }.value as Boolean)

        // When: Set toggle is called
        advanceUntilIdle()
        viewModel.setToggle(toggle = FEATURE_TOGGLE_SKIP_DIGID_LOGIN, value = true)

        // Then: Toggle is true
        val secondViewState = awaitItem()
        assertTrue(secondViewState.featureToggles.first { it.toggle == FEATURE_TOGGLE_SKIP_DIGID_LOGIN }.value as Boolean)
      }
    }

  @Test
  fun testVisibleToggles() =
    runTest {
      viewModel.viewState.test {
        val toggles = awaitItem().featureToggles.map { entry -> entry.toggle }
        assertEquals(listOf(FEATURE_TOGGLE_FLAG_SECURE, FEATURE_TOGGLE_SKIP_DIGID_LOGIN, FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN), toggles)
      }
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun testSetOptionToggle() =
    runTest {
      viewModel.viewState.test {
        // Given: The backend value is used
        val firstViewState = awaitItem()
        assertEquals(
          VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND,
          firstViewState.featureToggles.first { it.toggle == FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN }.value,
        )

        // When: An option is selected
        advanceUntilIdle()
        viewModel.setToggle(toggle = FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN, value = 90)

        // Then: The option is selected
        val secondViewState = awaitItem()
        assertEquals(90, secondViewState.featureToggles.first { it.toggle == FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN }.value)
      }
    }
}
