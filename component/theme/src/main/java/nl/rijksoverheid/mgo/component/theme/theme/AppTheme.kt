package nl.rijksoverheid.mgo.component.theme.theme

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.ui.graphics.vector.ImageVector

const val KEY_APP_THEME = "KEY_APP_THEME"

fun setAppTheme(appTheme: Int?) {
  AppCompatDelegate.setDefaultNightMode(appTheme ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
}

fun Int?.getAppThemeIcon(): ImageVector =
  when {
    this == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> Icons.Outlined.SettingsApplications
    this == AppCompatDelegate.MODE_NIGHT_NO -> Icons.Outlined.LightMode
    this == AppCompatDelegate.MODE_NIGHT_YES -> Icons.Outlined.DarkMode
    else -> Icons.Outlined.SettingsApplications
  }
