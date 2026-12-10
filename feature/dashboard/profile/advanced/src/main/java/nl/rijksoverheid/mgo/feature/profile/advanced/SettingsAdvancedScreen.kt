package nl.rijksoverheid.mgo.feature.profile.advanced

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.mgo.mgoListItemCardPosition
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.BackgroundsSecondary
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.copy.R
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggle
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleEntry
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleOption

@Composable
fun SettingsAdvancedScreen(onNavigateBack: () -> Unit) {
  val viewModel = hiltViewModel<SettingsAdvancedScreenViewModel>()
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  SettingsAdvancedScreenContent(
    viewState = viewState,
    onChangeToggle = { entry, value ->
      viewModel.setToggle(entry.toggle, value)
    },
    onClickRestart = { context.restartApp() },
    onClickBack = onNavigateBack,
  )
}

private fun Context.restartApp() {
  val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return
  startActivity(Intent.makeRestartActivityTask(launchIntent.component))
  Runtime.getRuntime().exit(0)
}

@Composable
private fun SettingsAdvancedScreenContent(
  viewState: SettingsAdvancedScreenViewState,
  onChangeToggle: (toggle: FeatureToggleEntry<*>, value: Any) -> Unit,
  onClickRestart: () -> Unit,
  onClickBack: () -> Unit,
) {
  var showRestartDialog by remember { mutableStateOf(false) }
  if (showRestartDialog) {
    MgoAlertDialog(
      onDismissRequest = { showRestartDialog = false },
      positiveButtonText = "Herstarten",
      negativeButtonText = stringResource(R.string.common_cancel),
      onClickPositiveButton = {
        showRestartDialog = false
        onClickRestart()
      },
      onClickNegativeButton = { showRestartDialog = false },
      positiveButtonTextColor = MaterialTheme.colorScheme.ActionsGhostText(),
      heading = "App herstarten",
      subHeading = "Herstart de app om de gewijzigde instelling toe te passen.",
    )
  }

  Scaffold(
    topBar = {
      MgoTopAppBar(
        title = stringResource(R.string.settings_advanced_heading),
        onNavigateBack = onClickBack,
      )
    },
    content = { contentPadding ->
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        viewState.featureToggles.forEachIndexed { index, featureToggle ->
          val value = featureToggle.value
          val position = mgoListItemCardPosition(index = index, size = viewState.featureToggles.size)
          if (value is Boolean) {
            SettingsAdvancedListItem(
              position = position,
              heading = featureToggle.toggle.name,
              subheading = featureToggle.toggle.description,
              enabled = value,
              onClick = { enabled ->
                onChangeToggle(featureToggle, enabled)
              },
            )
          } else {
            SettingsAdvancedDropdownListItem(
              position = position,
              heading = featureToggle.toggle.name,
              subheading = featureToggle.toggle.description,
              options = featureToggle.toggle.options,
              selected = value,
              onSelect = { selected ->
                if (selected != value) {
                  onChangeToggle(featureToggle, selected)
                  showRestartDialog = true
                }
              },
            )
          }
        }
      }
    },
  )
}

@Composable
private fun SettingsAdvancedListItem(
  heading: String,
  subheading: String,
  enabled: Boolean,
  onClick: (enabled: Boolean) -> Unit,
  position: MgoListItemCardPosition,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier, shape = position.getShape()) {
    Row(
      modifier =
        Modifier
          .clickable { onClick(!enabled) }
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SettingsAdvancedListItemText(
        modifier = Modifier.weight(1f),
        heading = heading,
        subheading = subheading,
      )

      Switch(checked = enabled, onCheckedChange = onClick)
    }
  }
}

@Composable
private fun SettingsAdvancedDropdownListItem(
  heading: String,
  subheading: String,
  options: List<FeatureToggleOption<*>>,
  selected: Any?,
  onSelect: (value: Any) -> Unit,
  position: MgoListItemCardPosition,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedLabel = options.firstOrNull { option -> option.value == selected }?.label ?: selected.toString()

  MgoCard(modifier = modifier, shape = position.getShape()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clickable(role = Role.DropdownList) { expanded = true }
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SettingsAdvancedListItemText(
        modifier = Modifier.weight(1f),
        heading = heading,
        subheading = subheading,
      )

      Box(modifier = Modifier.padding(start = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = selectedLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
        }

        DropdownMenu(
          containerColor = MaterialTheme.colorScheme.BackgroundsSecondary(),
          expanded = expanded,
          onDismissRequest = { expanded = false },
        ) {
          for (option in options) {
            DropdownMenuItem(
              text = {
                Text(
                  text = option.label,
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              trailingIcon =
                if (option.value == selected) {
                  { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                } else {
                  null
                },
              onClick = {
                option.value?.let(onSelect)
                expanded = false
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsAdvancedListItemText(
  heading: String,
  subheading: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      text = heading,
      style = MaterialTheme.typography.bodyMedium,
    )
    Text(
      modifier = Modifier.padding(top = 4.dp),
      text = subheading,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
    )
  }
}

@DefaultPreviews
@Composable
internal fun SettingsAdvancedScreenPreview() {
  MgoTheme {
    SettingsAdvancedScreenContent(
      viewState =
        SettingsAdvancedScreenViewState(
          featureToggles =
            listOf(
              FeatureToggleEntry(
                toggle = FeatureToggle<Boolean>(id = "1", name = "Feature toggle #1", description = "This is the first feature toggle", initialValue = true),
                true,
              ),
              FeatureToggleEntry(
                toggle = FeatureToggle<Boolean>(id = "2", name = "Feature toggle #2", description = "This is the second feature toggle", initialValue = false),
                false,
              ),
              FeatureToggleEntry(
                toggle =
                  FeatureToggle(
                    id = "3",
                    name = "Feature toggle #3",
                    description = "This is a feature toggle with options",
                    initialValue = 0,
                    options =
                      listOf(
                        FeatureToggleOption(value = 0, label = "Default"),
                        FeatureToggleOption(value = 90, label = "1 minute 30 seconds"),
                      ),
                  ),
                90,
              ),
            ),
        ),
      onChangeToggle = { _, _ -> },
      onClickRestart = {},
      onClickBack = {},
    )
  }
}
