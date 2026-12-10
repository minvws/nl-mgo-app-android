package nl.rijksoverheid.mgo.component.theme.samples.theme

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsApplications
import nl.rijksoverheid.mgo.component.theme.theme.getAppThemeIcon
import nl.rijksoverheid.mgo.component.theme.theme.setAppTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
internal class AppThemeTest {
  @Test
  fun testSetAppThemeFollowsSystemWhenUnset() {
    setAppTheme(null)

    assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.getDefaultNightMode())
  }

  @Test
  fun testSetAppThemeUsesTheGivenNightMode() {
    setAppTheme(AppCompatDelegate.MODE_NIGHT_YES)
    assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode())

    setAppTheme(AppCompatDelegate.MODE_NIGHT_NO)
    assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode())

    setAppTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.getDefaultNightMode())
  }

  @Test
  fun testGetAppThemeIcon() {
    assertEquals(Icons.Outlined.SettingsApplications, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM.getAppThemeIcon())
    assertEquals(Icons.Outlined.LightMode, AppCompatDelegate.MODE_NIGHT_NO.getAppThemeIcon())
    assertEquals(Icons.Outlined.DarkMode, AppCompatDelegate.MODE_NIGHT_YES.getAppThemeIcon())
    assertEquals(Icons.Outlined.SettingsApplications, null.getAppThemeIcon())
    assertEquals(Icons.Outlined.SettingsApplications, AppCompatDelegate.MODE_NIGHT_UNSPECIFIED.getAppThemeIcon())
  }
}
