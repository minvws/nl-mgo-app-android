package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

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
import nl.rijksoverheid.mgo.component.error.ErrorBannerState
import nl.rijksoverheid.mgo.component.mgo.ListLastItemCenteredArrangement
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyState
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyStateBottomButtons
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_GROUP_HEALTH
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object MedicalRecordScreenTestTag {
  const val LIST = "MedicalRecordScreenList"
  const val EMPTY_STATE = "MedicalRecordScreenEmptyState"
}

@Composable
fun MedicalRecordScreen(
  onNavigateToLocalisation: () -> Unit,
  onNavigateToHealthCategory: (category: HealthCategoryGroup.HealthCategory) -> Unit,
) {
  val viewModel = hiltViewModel<MedicalRecordScreenViewModel>()
  val viewState: MedicalRecordScreenViewState by viewModel.viewState.collectAsStateWithLifecycle()

  MedicalRecordScreenContent(
    viewState = viewState,
    onClickAddProvider = onNavigateToLocalisation,
    onClickListItem = onNavigateToHealthCategory,
    onRetry = {
      viewModel.retry()
    },
  )
}

@Composable
private fun MedicalRecordScreenContent(
  viewState: MedicalRecordScreenViewState,
  onClickListItem: (category: HealthCategoryGroup.HealthCategory) -> Unit,
  onClickAddProvider: () -> Unit,
  onRetry: () -> Unit,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.medical_record_heading),
        scrollBehavior = scrollBehavior,
      )
    },
    content = { contentPadding ->
      Column(
        modifier = Modifier.padding(contentPadding),
      ) {
        LazyColumn(
          modifier = Modifier.weight(1f).testTag(MedicalRecordScreenTestTag.LIST),
          contentPadding = PaddingValues(16.dp),
          state = lazyListState,
          verticalArrangement = if (viewState.providers.isEmpty()) ListLastItemCenteredArrangement else Arrangement.spacedBy(32.dp),
        ) {
          if (viewState.providers.isEmpty()) {
            item {
              OrganizationsEmptyState(modifier = Modifier.testTag(MedicalRecordScreenTestTag.EMPTY_STATE))
            }
          } else {
            viewState.banner?.let { banner ->
              item(key = banner.hashCode()) {
                MedicalRecordScreenErrorBanner(
                  modifier = Modifier.animateItem(),
                  banner = banner,
                  onRetry = onRetry,
                )
              }
            }

            for (group in viewState.groups) {
              if (group.categories.isNotEmpty()) {
                item(key = group.id) {
                  MedicalRecordScreenGroup(
                    modifier = Modifier.animateItem(),
                    group = group,
                    onClickListItem = onClickListItem,
                  )
                }
              }
            }
          }
        }

        if (viewState.providers.isEmpty()) {
          OrganizationsEmptyStateBottomButtons(
            onClickAddOrganizations = onClickAddProvider,
            isElevated = lazyListState.canScrollForward,
          )
        }
      }
    },
  )
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenNoProvidersPreview() {
  MgoTheme {
    MedicalRecordScreenContent(
      viewState =
        MedicalRecordScreenViewState(
          providers = listOf(),
          groups = listOf(),
          banner = null,
        ),
      onClickAddProvider = {},
      onClickListItem = {},
      onRetry = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenWithProvidersPreview() {
  MgoTheme {
    MedicalRecordScreenContent(
      viewState =
        MedicalRecordScreenViewState(
          providers = listOf(TEST_MGO_ORGANIZATION),
          groups = listOf(TEST_HEALTH_CATEGORY_GROUP_HEALTH),
          banner = null,
        ),
      onClickAddProvider = {},
      onClickListItem = {},
      onRetry = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenWithProvidersAndErrorPreview() {
  MgoTheme {
    MedicalRecordScreenContent(
      viewState =
        MedicalRecordScreenViewState(
          providers = listOf(TEST_MGO_ORGANIZATION),
          groups = listOf(TEST_HEALTH_CATEGORY_GROUP_HEALTH),
          banner = ErrorBannerState.Error.ServerError(true),
        ),
      onClickAddProvider = {},
      onClickListItem = {},
      onRetry = {},
    )
  }
}
