package nl.rijksoverheid.mgo.feature.profile.home

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import nl.rijksoverheid.mgo.component.theme.headlineExtraSmall
import nl.rijksoverheid.mgo.component.theme.theme.getAppThemeIcon
import nl.rijksoverheid.mgo.feature.profile.home.ProfileScreenTestTag.RESET_APP_BUTTON
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object ProfileScreenTestTag {
  const val LIST = "ProfileScreenList"
  const val RESET_APP_BUTTON = "ProfileScreenResetAppButton"
}

@Composable
fun ProfileScreen(
  onClickOrganizations: () -> Unit,
  onNavigateToDisplaySettings: () -> Unit,
  onNavigateToAdvancedSettings: () -> Unit,
  onNavigateToAboutThisAppSettings: () -> Unit,
  onResetApp: () -> Unit,
) {
  val viewModel = hiltViewModel<ProfileScreenViewModel>()
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()

  ProfileScreenContent(
    viewState = viewState,
    onClickOrganizations = onClickOrganizations,
    onClickDisplaySettings = onNavigateToDisplaySettings,
    onClickAdvancedSettings = onNavigateToAdvancedSettings,
    onClickAboutThisAppSettings = onNavigateToAboutThisAppSettings,
    onClickResetApp = onResetApp,
  )
}

@Composable
private fun ProfileScreenContent(
  viewState: ProfileScreenViewState,
  onClickOrganizations: () -> Unit,
  onClickDisplaySettings: () -> Unit,
  onClickAdvancedSettings: () -> Unit,
  onClickAboutThisAppSettings: () -> Unit,
  onClickResetApp: () -> Unit,
) {
  var showResetAppDialog by remember { mutableStateOf(false) }
  if (showResetAppDialog) {
    MgoAlertDialog(
      onDismissRequest = { showResetAppDialog = false },
      positiveButtonText = stringResource(CopyR.string.settings_reset_app_dialog_action),
      negativeButtonText = stringResource(CopyR.string.common_cancel),
      onClickPositiveButton = {
        onClickResetApp()
        showResetAppDialog = false
      },
      onClickNegativeButton = { showResetAppDialog = false },
      positiveButtonTextColor = MaterialTheme.colorScheme.ActionsGhostText(),
      heading = stringResource(CopyR.string.settings_reset_app_dialog_heading),
      subHeading = stringResource(CopyR.string.settings_reset_app_dialog_subheading),
    )
  }

  val scrollState = rememberScrollState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(scrollState.canScrollForward, scrollState.canScrollBackward)

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.profile_heading),
        scrollBehavior = scrollBehavior,
      )
    },
    content = { contentPadding ->
      Column(
        modifier =
          Modifier
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(16.dp)
            .testTag(ProfileScreenTestTag.LIST),
      ) {
        SettingsListItem(
          modifier = Modifier.padding(top = 12.dp),
          position = MgoListItemCardPosition.SINGLE,
          onClick = onClickOrganizations,
          icon = ImageVector.vectorResource(id = R.drawable.ic_health_cross),
          heading = stringResource(CopyR.string.profile_healthcare_providers_heading),
          subHeading =
            viewState.amountOfOrganizations?.let { amount ->
              if (amount == 0) {
                stringResource(CopyR.string.profile_healthcare_providers_empty)
              } else {
                stringResource(CopyR.string.profile_healthcare_providers_subheading, amount)
              }
            },
        )

        Text(
          modifier = Modifier.padding(top = 32.dp),
          text = stringResource(CopyR.string.profile_settings_heading),
          style = MaterialTheme.typography.headlineExtraSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.LabelsSecondary(),
        )

        Column(
          modifier = Modifier.padding(top = 8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          SettingsListItem(
            position = if (viewState.showAdvancedScreen) MgoListItemCardPosition.TOP else MgoListItemCardPosition.SINGLE,
            onClick = onClickDisplaySettings,
            icon = AppCompatDelegate.getDefaultNightMode().getAppThemeIcon(),
            heading = stringResource(CopyR.string.settings_display_heading),
            subHeading =
              stringResource(
                when {
                  AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> CopyR.string.settings_display_system_heading
                  AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_NO -> CopyR.string.settings_display_light
                  AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES -> CopyR.string.settings_display_dark
                  else -> CopyR.string.settings_display_system_heading
                },
              ),
          )
          if (viewState.showAdvancedScreen) {
            SettingsListItem(
              position = MgoListItemCardPosition.BOTTOM,
              onClick = onClickAdvancedSettings,
              icon = Icons.Outlined.Code,
              heading = stringResource(CopyR.string.settings_advanced_heading),
              subHeading = stringResource(CopyR.string.settings_advanced_subheading),
            )
          }
        }

        Text(
          modifier = Modifier.padding(top = 32.dp),
          text = stringResource(CopyR.string.profile_information_heading),
          style = MaterialTheme.typography.headlineExtraSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.LabelsSecondary(),
        )

        SettingsListItem(
          modifier = Modifier.padding(top = 12.dp),
          position = MgoListItemCardPosition.SINGLE,
          onClick = onClickAboutThisAppSettings,
          icon = Icons.Outlined.Smartphone,
          heading = stringResource(CopyR.string.settings_about_this_app_heading),
        )

        Text(
          modifier = Modifier.padding(top = 32.dp),
          text = stringResource(CopyR.string.profile_manage_app_heading),
          style = MaterialTheme.typography.headlineExtraSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.LabelsSecondary(),
        )

        SettingsListItem(
          modifier =
            Modifier
              .padding(top = 12.dp)
              .testTag(RESET_APP_BUTTON),
          position = MgoListItemCardPosition.SINGLE,
          onClick = { showResetAppDialog = true },
          icon = Icons.Outlined.RestartAlt,
          heading = stringResource(CopyR.string.settings_reset_app_heading),
          subHeading = stringResource(CopyR.string.settings_reset_app_subheading),
        )
      }
    },
  )
}

@Composable
private fun SettingsListItem(
  position: MgoListItemCardPosition,
  onClick: () -> Unit,
  icon: ImageVector,
  heading: String,
  modifier: Modifier = Modifier,
  subHeading: String? = null,
) {
  MgoCard(modifier = modifier, shape = position.getShape()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clickable(onClick = onClick)
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.SymbolsPrimary(),
      )

      Column(modifier = Modifier.padding(start = 16.dp)) {
        Text(
          text = heading,
          style = MaterialTheme.typography.bodyMedium,
        )
        if (subHeading != null) {
          Text(
            text = subHeading,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
          )
        }
      }
    }
  }
}

@DefaultPreviews
@Composable
internal fun ProfileScreenPreview() {
  MgoTheme {
    ProfileScreenContent(
      viewState = ProfileScreenViewState(showAdvancedScreen = false, amountOfOrganizations = 5),
      onClickOrganizations = {},
      onClickDisplaySettings = {},
      onClickAdvancedSettings = {},
      onClickAboutThisAppSettings = {},
      onClickResetApp = {},
    )
  }
}
