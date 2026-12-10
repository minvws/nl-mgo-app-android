package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollLazyColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoBottomSheet
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun ManualLocalisationSelectedOrganizationsBottomSheet(
  viewModel: ManualLocalisationScreenViewModel,
  onDismissRequest: () -> Unit,
) {
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()
  ManualLocalisationSelectedOrganizationsBottomSheet(
    organizations = viewState.savedOrganizations ?: listOf(),
    onSelectOrganization = { organization, selected ->
      viewModel.onSelectOrganization(organization, selected)
    },
    onDismissRequest = onDismissRequest,
  )
}

@Composable
private fun ManualLocalisationSelectedOrganizationsBottomSheet(
  organizations: List<MgoOrganization>,
  onSelectOrganization: (organization: MgoOrganization, selected: Boolean) -> Unit,
  onDismissRequest: () -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)

  fun dismiss() {
    coroutineScope.launch {
      sheetState.hide()
      currentOnDismissRequest()
    }
  }

  LaunchedEffect(organizations.size) {
    if (organizations.isEmpty()) {
      sheetState.hide()
      currentOnDismissRequest()
    }
  }

  MgoBottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
  ) {
    ManualLocalisationSelectedOrganizationsBottomSheetContent(
      organizations = organizations,
      onSelectOrganization = onSelectOrganization,
      onClose = { dismiss() },
    )
  }
}

@Composable
private fun ManualLocalisationSelectedOrganizationsBottomSheetContent(
  organizations: List<MgoOrganization>,
  onSelectOrganization: (organization: MgoOrganization, selected: Boolean) -> Unit,
  onClose: () -> Unit,
) {
  val lazyListState = rememberLazyListState()
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0),
    topBar = {
      MgoTopAppBar(
        title =
          pluralStringResource(
            id = CopyR.plurals.search_organization_result_count,
            organizations.size,
            organizations.size,
          ),
        onNavigateBack = onClose,
        windowInsets = WindowInsets(0),
        navigationIcon = Icons.Rounded.Close,
      )
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      MgoAutoScrollLazyColumn(
        modifier =
          Modifier
            .weight(1f)
            .padding(horizontal = 16.dp),
        state = lazyListState,
        contentPadding = PaddingValues(vertical = 16.dp),
      ) {
        items(organizations.size, key = { organizations[it].id }) { position ->
          val cardPosition =
            when {
              organizations.size == 1 -> MgoListItemCardPosition.SINGLE
              position == 0 -> MgoListItemCardPosition.TOP
              position == organizations.lastIndex -> MgoListItemCardPosition.BOTTOM
              else -> MgoListItemCardPosition.MIDDLE
            }
          val organization = organizations[position]
          ManualLocalisationScreenListItemCard(
            modifier = Modifier.padding(top = 2.dp),
            position = cardPosition,
            organization = organization,
            onSelectOrganization = onSelectOrganization,
            added = organizations.map { organization -> organization.id }.contains(organization.id),
          )
        }
      }

      MgoBottomButtons(
        primaryButton =
          MgoBottomButton(
            text = stringResource(id = CopyR.string.common_close),
            onClick = onClose,
            theme = MgoButtonTheme.SOLID,
          ),
        isElevated = lazyListState.canScrollForward,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationSelectedOrganizationsBottomSheetPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationSelectedOrganizationsBottomSheetContent(
        organizations =
          listOf(
            TEST_MGO_ORGANIZATION.copy(id = "1", added = true),
            TEST_MGO_ORGANIZATION.copy(id = "2", added = true),
          ),
        onSelectOrganization = { _, _ -> },
        onClose = {},
      )
    }
  }
}
