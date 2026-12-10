package nl.rijksoverheid.mgo.feature.profile.about.accessibility

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun SettingsAboutAccessibilityScreen(onNavigateBack: () -> Unit) {
  val viewModel = hiltViewModel<SettingsAboutAccessibilityScreenViewModel>()
  SettingsAboutAccessibilityScreenContent(
    url = stringResource(viewModel.getUrl()),
    onClickBack = onNavigateBack,
  )
}

@Composable
private fun SettingsAboutAccessibilityScreenContent(
  url: String,
  onClickBack: () -> Unit,
) {
  Scaffold(
    topBar = {
      MgoTopAppBar(
        title = stringResource(CopyR.string.settings_accessibility_heading),
        onNavigateBack = onClickBack,
      )
    },
    content = { contentPadding ->
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(16.dp),
      ) {
        MgoCard(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(top = 8.dp),
          shape = MgoListItemCardPosition.SINGLE.getShape(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = stringResource(CopyR.string.settings_accessibility_subheading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.LabelsPrimary(),
            )

            // Button disabled for now, since there is no decision if a url is needed
//                    MgoButton(
//                        modifier = Modifier.padding(top = 16.dp),
//                        buttonText = stringResource(CopyR.string.settings_accessibility_more_information),
//                        onClick = { context.launchBrowser(url) },
//                        buttonTheme = MgoButtonTheme.LINK,
//                    )
          }
        }
      }
    },
  )
}

@DefaultPreviews
@Composable
internal fun SettingsAboutAccessibilityScreenPreview() {
  MgoTheme {
    SettingsAboutAccessibilityScreenContent(
      url = "",
      onClickBack = {},
    )
  }
}
