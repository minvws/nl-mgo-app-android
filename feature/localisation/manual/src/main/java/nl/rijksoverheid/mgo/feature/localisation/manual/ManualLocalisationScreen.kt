package nl.rijksoverheid.mgo.feature.localisation.manual

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.util.Consumer
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import nl.rijksoverheid.mgo.component.mgo.ListLastItemCenteredArrangement
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollLazyColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.util.launchBrowser
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object ManualLocalisationScreenTestTag {
  const val SEARCH_INPUT = "ManualLocalisationScreenSearchInput"
  const val LIST = "ManualLocalisationScreenList"
}

@Composable
fun ManualLocalisationScreen(
  onNavigateToDashboard: () -> Unit,
  onNavigateBack: (() -> Unit)?,
) {
  val activity = LocalActivity.current as FragmentActivity
  var showSelectedOrganizationsSheet by remember { mutableStateOf(false) }
  val viewModel: ManualLocalisationScreenViewModel = hiltViewModel()
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()
  var showErrorDialog by remember(viewState.error) { mutableStateOf<Throwable?>(null) }

  showErrorDialog?.let { error ->
    MgoAlertDialog(
      heading = stringResource(CopyR.string.common_error_heading),
      subHeading = error.message ?: stringResource(CopyR.string.common_error_heading),
      onDismissRequest = {
        showErrorDialog = null
      },
      positiveButtonText = stringResource(CopyR.string.common_ok),
      onClickPositiveButton = {
        showErrorDialog = null
      },
    )
  }

  if (showSelectedOrganizationsSheet) {
    ManualLocalisationSelectedOrganizationsBottomSheet(
      viewModel = viewModel,
      onDismissRequest = {
        showSelectedOrganizationsSheet = false
      },
    )
  }

  LaunchedEffect(Unit) {
    viewModel.navigateToUrl.collectLatest { url ->
      activity.launchBrowser(url)
    }
  }

  DisposableEffect(Unit) {
    val listener =
      Consumer<Intent> { intent ->
        viewModel.handleCallback(intent.dataString)
      }
    activity.addOnNewIntentListener(listener)
    onDispose { activity.removeOnNewIntentListener(listener) }
  }

  LaunchedEffect(Unit) {
    viewModel.onOrganizationsAdded.collectLatest {
      onNavigateToDashboard()
    }
  }

  ManualLocalisationScreenContent(
    viewState = viewState,
    onSearch = { query ->
      viewModel.search(query)
    },
    onSelectOrganization = { organization, selected ->
      viewModel.onSelectOrganization(organization, selected)
    },
    onClickSelectedOrganizationsButton = {
      showSelectedOrganizationsSheet = true
    },
    onClickDoneButton = {
      viewModel.onAddOrganizations()
    },
    onNavigateBack = onNavigateBack,
  )
}

@Composable
private fun ManualLocalisationScreenContent(
  viewState: ManualLocalisationScreenViewState,
  onSearch: (query: String) -> Unit,
  onSelectOrganization: (organization: MgoOrganization, selected: Boolean) -> Unit,
  onClickDoneButton: () -> Unit,
  onClickSelectedOrganizationsButton: () -> Unit,
  onNavigateBack: (() -> Unit)?,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      val title = if (onNavigateBack == null) CopyR.string.search_organization_onboarding_heading else CopyR.string.search_organization_heading
      MgoLargeTopAppBar(
        title = stringResource(title),
        onNavigateBack = onNavigateBack,
        scrollBehavior = scrollBehavior,
      )
    },
    contentWindowInsets = WindowInsets.statusBars,
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        MgoAutoScrollLazyColumn(
          modifier =
            Modifier
              .weight(1f)
              .padding(horizontal = 16.dp)
              .testTag(ManualLocalisationScreenTestTag.LIST),
          state = lazyListState,
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement =
            if (viewState.error != null ||
              viewState.searchedOrganizations?.isEmpty() == true
            ) {
              ListLastItemCenteredArrangement
            } else {
              Arrangement.Top
            },
        ) {
          item {
            Text(
              text = stringResource(id = CopyR.string.search_organization_subheading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.LabelsSecondary(),
            )
          }

          item {
            ManualLocalisationScreenSearchTextField(
              modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
              loading = viewState.loading,
              query = viewState.query,
              onSearch = onSearch,
            )
          }

          when {
            viewState.error != null -> {
              item(key = "error") {
                ManualLocalisationScreenEmpty(
                  heading = stringResource(viewState.error.getHeading()),
                  subheading = stringResource(viewState.error.getSubheading()),
                  image = viewState.error.getImage(),
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp).animateItem(),
                )
              }
            }

            viewState.searchedOrganizations?.isEmpty() == true -> {
              item(key = "empty") {
                ManualLocalisationScreenEmpty(
                  heading = stringResource(CopyR.string.search_organization_no_results_heading, viewState.query),
                  subheading = stringResource(CopyR.string.search_organization_no_results_subheading),
                  image = MgoR.drawable.illustration_search_no_results,
                  modifier =
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp).animateItem(),
                )
              }
            }

            viewState.searchedOrganizations != null -> {
              manualLocalisationScreenSearchResults(
                organizations = viewState.searchedOrganizations,
                savedOrganizations = viewState.savedOrganizations ?: listOf(),
                onSelectOrganization = onSelectOrganization,
              )
            }
          }
        }

        val addedOrganizations = viewState.savedOrganizations?.size ?: 0
        AnimatedVisibility(
          visible = addedOrganizations != 0,
          enter =
            fadeIn(animationSpec = tween(180)) +
              expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 380f),
              ) +
              slideInVertically(
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f),
                initialOffsetY = { fullHeight -> fullHeight / 2 },
              ),
          exit =
            fadeOut(animationSpec = tween(160)) +
              shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = tween(200),
              ) +
              slideOutVertically(
                animationSpec = tween(200),
                targetOffsetY = { fullHeight -> fullHeight / 2 },
              ),
        ) {
          MgoBottomButtons(
            primaryButton =
              MgoBottomButton(
                text = stringResource(id = CopyR.string.search_organization_done),
                onClick = onClickDoneButton,
                theme = MgoButtonTheme.SOLID,
              ),
            secondaryButton =
              MgoBottomButton(
                text =
                  stringResource(
                    id = CopyR.string.search_organization_selected_count,
                    addedOrganizations,
                  ),
                onClick = onClickSelectedOrganizationsButton,
                theme = MgoButtonTheme.TONAL,
              ),
            isElevated = lazyListState.canScrollForward,
          )
        }
      }
    },
  )
}

@StringRes
private fun ManualLocalisationScreenViewState.Error.getHeading() =
  when (this) {
    ManualLocalisationScreenViewState.Error.Client -> CopyR.string.search_organization_error_client_heading
    ManualLocalisationScreenViewState.Error.Server -> CopyR.string.search_organization_error_server_heading
  }

@StringRes
private fun ManualLocalisationScreenViewState.Error.getSubheading() =
  when (this) {
    ManualLocalisationScreenViewState.Error.Client -> CopyR.string.errorstate_clientside_subheading
    ManualLocalisationScreenViewState.Error.Server -> CopyR.string.search_organization_error_server_subheading
  }

@DrawableRes
private fun ManualLocalisationScreenViewState.Error.getImage() =
  when (this) {
    ManualLocalisationScreenViewState.Error.Client -> MgoR.drawable.illustration_no_internet
    ManualLocalisationScreenViewState.Error.Server -> MgoR.drawable.illustration_search_error
  }

private fun LazyListScope.manualLocalisationScreenSearchResults(
  organizations: List<MgoOrganization>,
  savedOrganizations: List<MgoOrganization>,
  onSelectOrganization: (organization: MgoOrganization, selected: Boolean) -> Unit,
) {
  item(key = "result-count") {
    Text(
      modifier = Modifier.padding(top = 24.dp, start = 16.dp, end = 16.dp, bottom = 12.dp).animateItem(),
      text = pluralStringResource(CopyR.plurals.search_organization_result_count, organizations.size, organizations.size),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
    )
  }

  items(organizations.size, key = { organizations[it].id }) { position ->
    val organization = organizations[position]

    val cardPosition =
      when {
        organizations.size == 1 -> MgoListItemCardPosition.SINGLE
        position == 0 -> MgoListItemCardPosition.TOP
        position == organizations.lastIndex -> MgoListItemCardPosition.BOTTOM
        else -> MgoListItemCardPosition.MIDDLE
      }

    ManualLocalisationScreenListItemCard(
      modifier = Modifier.padding(top = 2.dp).animateItem(),
      position = cardPosition,
      organization = organizations[position],
      added = savedOrganizations.map { organization -> organization.id }.contains(organization.id),
      onSelectOrganization = onSelectOrganization,
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenIdlePreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationScreenContent(
        viewState =
          ManualLocalisationScreenViewState(
            loading = false,
            savedOrganizations = null,
            searchedOrganizations = null,
            error = null,
            query = "",
          ),
        onSearch = {},
        onSelectOrganization = { _, _ -> },
        onClickDoneButton = {},
        onClickSelectedOrganizationsButton = {},
        onNavigateBack = null,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenErrorServerPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationScreenContent(
        viewState =
          ManualLocalisationScreenViewState(
            loading = false,
            savedOrganizations = null,
            searchedOrganizations = listOf(),
            error = ManualLocalisationScreenViewState.Error.Server,
            query = "Zoekopdracht",
          ),
        onSearch = {},
        onSelectOrganization = { _, _ -> },
        onClickDoneButton = {},
        onClickSelectedOrganizationsButton = {},
        onNavigateBack = null,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenErrorClientPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationScreenContent(
        viewState =
          ManualLocalisationScreenViewState(
            loading = false,
            savedOrganizations = null,
            searchedOrganizations = listOf(),
            error = ManualLocalisationScreenViewState.Error.Server,
            query = "Zoekopdracht",
          ),
        onSearch = {},
        onSelectOrganization = { _, _ -> },
        onClickDoneButton = {},
        onClickSelectedOrganizationsButton = {},
        onNavigateBack = null,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationScreenContent(
        viewState =
          ManualLocalisationScreenViewState(
            loading = false,
            savedOrganizations = null,
            searchedOrganizations =
              listOf(
                TEST_MGO_ORGANIZATION.copy(id = "1", added = false),
                TEST_MGO_ORGANIZATION.copy(id = "2", added = false),
                TEST_MGO_ORGANIZATION.copy(id = "3", added = false),
              ),
            error = null,
            query = "Zoekopdracht",
          ),
        onSearch = {},
        onSelectOrganization = { _, _ -> },
        onClickDoneButton = {},
        onClickSelectedOrganizationsButton = {},
        onNavigateBack = null,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenSelectedOrganizationsPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      ManualLocalisationScreenContent(
        viewState =
          ManualLocalisationScreenViewState(
            loading = false,
            savedOrganizations =
              listOf(
                TEST_MGO_ORGANIZATION.copy(id = "1"),
                TEST_MGO_ORGANIZATION.copy(id = "2"),
              ),
            searchedOrganizations =
              listOf(
                TEST_MGO_ORGANIZATION.copy(id = "1"),
                TEST_MGO_ORGANIZATION.copy(id = "2"),
                TEST_MGO_ORGANIZATION.copy(id = "3"),
              ),
            error = null,
            query = "Zoekopdracht",
          ),
        onSearch = {},
        onSelectOrganization = { _, _ -> },
        onClickDoneButton = {},
        onClickSelectedOrganizationsButton = {},
        onNavigateBack = null,
      )
    }
  }
}
