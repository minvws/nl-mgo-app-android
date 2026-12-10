package nl.rijksoverheid.mgo.feature.profile.display

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import nl.rijksoverheid.mgo.component.theme.theme.getAppThemeIcon
import nl.rijksoverheid.mgo.framework.copy.R

@Composable
fun SettingsDisplayScreen(onNavigateBack: () -> Unit) {
  val viewModel = hiltViewModel<SettingsDisplayScreenViewModel>()
  val selectedTheme by viewModel.appTheme.collectAsStateWithLifecycle()

  SettingsDisplayScreenContent(
    selectedTheme = selectedTheme,
    onSelectTheme = { theme ->
      viewModel.setTheme(theme)
    },
    onClickBack = onNavigateBack,
  )
}

@Composable
private fun SettingsDisplayScreenContent(
  selectedTheme: Int,
  onSelectTheme: (theme: Int) -> Unit,
  onClickBack: () -> Unit,
) {
  Scaffold(
    topBar = {
      MgoTopAppBar(
        title = stringResource(R.string.settings_display_heading),
        onNavigateBack = onClickBack,
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(16.dp)) {
        Column(
          modifier = Modifier.padding(top = 8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          ThemeListItem(
            modifier =
              Modifier
                .fillMaxWidth(),
            theme = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            onSelectTheme = {
              onSelectTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            },
            selected = selectedTheme == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            position = MgoListItemCardPosition.TOP,
          )
          ThemeListItem(
            modifier =
              Modifier
                .fillMaxWidth(),
            theme = AppCompatDelegate.MODE_NIGHT_NO,
            onSelectTheme = {
              onSelectTheme(AppCompatDelegate.MODE_NIGHT_NO)
            },
            selected = selectedTheme == AppCompatDelegate.MODE_NIGHT_NO,
            position = MgoListItemCardPosition.MIDDLE,
          )
          ThemeListItem(
            modifier =
              Modifier
                .fillMaxWidth(),
            theme = AppCompatDelegate.MODE_NIGHT_YES,
            onSelectTheme = {
              onSelectTheme(AppCompatDelegate.MODE_NIGHT_YES)
            },
            selected = selectedTheme == AppCompatDelegate.MODE_NIGHT_YES,
            position = MgoListItemCardPosition.BOTTOM,
          )
        }
      }
    },
  )
}

@Composable
private fun ThemeListItem(
  theme: Int,
  onSelectTheme: () -> Unit,
  selected: Boolean,
  position: MgoListItemCardPosition,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val selectTheme = {
    if (!selected) {
      ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.CLOCK_TICK)
    }
    onSelectTheme()
  }
  MgoCard(shape = position.getShape()) {
    Row(
      modifier =
        modifier
          .clickable { selectTheme() }
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = theme.getAppThemeIcon(),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.SymbolsPrimary(),
      )

      Column(
        modifier =
          Modifier
            .weight(1f)
            .padding(start = 16.dp),
      ) {
        Text(
          text = stringResource(theme.getHeading()),
          style = MaterialTheme.typography.bodyMedium,
        )

        theme.getSubHeading()?.let { subHeading ->
          Text(
            text = stringResource(subHeading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
          )
        }
      }

      RadioButton(
        selected = selected,
        onClick = { selectTheme() },
      )
    }
  }
}

@StringRes
private fun Int.getHeading(): Int =
  when {
    this == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> R.string.settings_display_system_heading
    this == AppCompatDelegate.MODE_NIGHT_NO -> R.string.settings_display_light
    this == AppCompatDelegate.MODE_NIGHT_YES -> R.string.settings_display_dark
    else -> R.string.settings_display_system_heading
  }

@StringRes
private fun Int.getSubHeading(): Int? {
  if (this == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
    return R.string.settings_display_system_subheading
  }
  return null
}

@DefaultPreviews
@Composable
internal fun SettingsDisplayScreenPreview() {
  MgoTheme {
    SettingsDisplayScreenContent(
      selectedTheme = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
      onSelectTheme = {},
      onClickBack = {},
    )
  }
}
