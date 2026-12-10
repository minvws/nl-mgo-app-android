package nl.rijksoverheid.mgo.feature.dashboard.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.ListLastItemCenteredArrangement
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyState
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyStateBottomButtons
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_GROUP_HEALTH
import nl.rijksoverheid.mgo.feature.dashboard.overview.pinned.OverviewScreenPinned
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object OverviewScreenTestTag {
  const val LIST = "OverviewScreenList"
  const val EMPTY_STATE = "OverviewScreenEmptyState"
}

@Composable
fun OverviewScreen(
  onNavigateToLocalisation: () -> Unit,
  onNavigateToHealthCategory: (category: HealthCategoryGroup.HealthCategory) -> Unit,
  onShowBottomSheet: () -> Unit,
) {
  val viewModel = hiltViewModel<OverviewScreenViewModel>()
  val viewState: OverviewScreenViewState by viewModel.viewState.collectAsStateWithLifecycle()

  OverviewScreenContent(
    viewState = viewState,
    onClickAddOrganizations = onNavigateToLocalisation,
    onClickPinned = onNavigateToHealthCategory,
    onShowBottomSheet = onShowBottomSheet,
    onReorderPinned = viewModel::reorderPinned,
  )
}

@Composable
private fun OverviewScreenContent(
  viewState: OverviewScreenViewState,
  onClickAddOrganizations: () -> Unit,
  onClickPinned: (category: HealthCategoryGroup.HealthCategory) -> Unit,
  onShowBottomSheet: () -> Unit,
  onReorderPinned: (pinned: List<HealthCategoryGroup.HealthCategory>) -> Unit = {},
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.overview_heading),
        scrollBehavior = scrollBehavior,
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        LazyColumn(
          modifier = Modifier.weight(1f).testTag(OverviewScreenTestTag.LIST),
          contentPadding = PaddingValues(16.dp),
          state = lazyListState,
          verticalArrangement = if (viewState.providers.isEmpty()) ListLastItemCenteredArrangement else Arrangement.Top,
        ) {
          if (viewState.providers.isEmpty()) {
            item {
              OrganizationsEmptyState(modifier = Modifier.testTag(OverviewScreenTestTag.EMPTY_STATE))
            }
          } else {
            item(key = "pinned") {
              OverviewScreenPinned(
                pinned = viewState.pinned,
                onClickAddPinned = onShowBottomSheet,
                onClickPinned = onClickPinned,
                onReorderPinned = onReorderPinned,
              )
            }
          }
        }

        if (viewState.providers.isEmpty()) {
          OrganizationsEmptyStateBottomButtons(
            onClickAddOrganizations = onClickAddOrganizations,
            isElevated = lazyListState.canScrollForward,
          )
        }
      }
    },
  )
}

@PreviewLightDark
@Composable
internal fun OverviewScreenNoProvidersPreview() {
  MgoTheme {
    OverviewScreenContent(
      viewState = OverviewScreenViewState(providers = listOf(), pinned = listOf()),
      onClickAddOrganizations = {},
      onClickPinned = {},
      onShowBottomSheet = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun OverviewScreenNoPinnedPreview() {
  MgoTheme {
    OverviewScreenContent(
      viewState = OverviewScreenViewState(providers = listOf(TEST_MGO_ORGANIZATION), pinned = listOf()),
      onClickAddOrganizations = {},
      onClickPinned = {},
      onShowBottomSheet = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun OverviewScreenWithPinnedPreview() {
  MgoTheme {
    OverviewScreenContent(
      viewState = OverviewScreenViewState(providers = listOf(TEST_MGO_ORGANIZATION), pinned = TEST_HEALTH_CATEGORY_GROUP_HEALTH.categories),
      onClickAddOrganizations = {},
      onClickPinned = {},
      onShowBottomSheet = {},
    )
  }
}
