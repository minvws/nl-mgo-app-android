package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarDefaults.inputFieldColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicator
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicatorType
import nl.rijksoverheid.mgo.component.theme.BackgroundsSecondary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsSecondary
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun ManualLocalisationScreenSearchTextField(
  loading: Boolean,
  query: String,
  onSearch: (query: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  SearchBar(
    modifier = modifier,
    windowInsets = WindowInsets(0.dp),
    inputField = {
      SearchBarDefaults.InputField(
        modifier = Modifier.testTag(ManualLocalisationScreenTestTag.SEARCH_INPUT),
        query = query,
        placeholder = {
          Text(text = stringResource(CopyR.string.search_organization_search_placeholder), style = MaterialTheme.typography.bodyMedium)
        },
        onQueryChange = { query ->
          onSearch(query)
        },
        onSearch = {
          focusManager.clearFocus()
          keyboardController?.hide()
        },
        expanded = false,
        onExpandedChange = { },
        leadingIcon = {
          if (loading) {
            MgoProgressIndicator(type = MgoProgressIndicatorType.SMALL)
          } else {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = stringResource(CopyR.string.common_search))
          }
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onSearch("") }) {
              Icon(
                painter = painterResource(R.drawable.ic_clear),
                contentDescription = stringResource(CopyR.string.common_clear),
                tint = MaterialTheme.colorScheme.SymbolsSecondary(),
              )
            }
          }
        },
        colors =
          inputFieldColors(
            unfocusedTrailingIconColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            focusedTrailingIconColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            focusedLeadingIconColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            focusedContainerColor = MaterialTheme.colorScheme.BackgroundsSecondary(),
            unfocusedContainerColor = MaterialTheme.colorScheme.BackgroundsSecondary(),
            focusedPlaceholderColor = MaterialTheme.colorScheme.LabelsSecondary(),
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.LabelsSecondary(),
          ),
      )
    },
    expanded = false,
    onExpandedChange = {},
    content = {},
  )
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationSearchScreenTextFieldEmptyPreview() {
  MgoTheme {
    ManualLocalisationScreenSearchTextField(
      modifier = Modifier.padding(16.dp),
      loading = false,
      query = "",
      onSearch = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationSearchScreenTextFieldLoadingPreview() {
  MgoTheme {
    ManualLocalisationScreenSearchTextField(
      modifier = Modifier.padding(16.dp),
      loading = true,
      query = "Ziekenhuis",
      onSearch = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationSearchScreenTextFieldSearchedPreview() {
  MgoTheme {
    ManualLocalisationScreenSearchTextField(
      modifier = Modifier.padding(16.dp),
      loading = false,
      query = "Ziekenhuis",
      onSearch = {},
    )
  }
}
