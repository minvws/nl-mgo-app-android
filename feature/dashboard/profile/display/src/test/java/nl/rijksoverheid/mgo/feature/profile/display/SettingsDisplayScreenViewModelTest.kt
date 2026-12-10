package nl.rijksoverheid.mgo.feature.profile.display

import androidx.appcompat.app.AppCompatDelegate
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal class SettingsDisplayScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  @Test
  fun testSetAppTheme() =
    runTest {
      // Given: Viewmodel
      val viewModel =
        SettingsDisplayScreenViewModel(
          ioDispatcher = mainDispatcherRule.testDispatcher,
          keyValueStorage = MemoryMgoKeyValueStorage(),
        )

      // When: Calling setAppTheme
      viewModel.setTheme(AppCompatDelegate.MODE_NIGHT_YES)

      // Then: App theme is set to dark
      viewModel.appTheme.test {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, awaitItem())
      }
    }

  @Test
  fun testDefaultAppThemeFollowsSystem() =
    runTest {
      // Given: Viewmodel without a stored app theme
      val viewModel =
        SettingsDisplayScreenViewModel(
          ioDispatcher = mainDispatcherRule.testDispatcher,
          keyValueStorage = MemoryMgoKeyValueStorage(),
        )

      // Then: App theme follows the system
      viewModel.appTheme.test {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, awaitItem())
      }
    }
}
