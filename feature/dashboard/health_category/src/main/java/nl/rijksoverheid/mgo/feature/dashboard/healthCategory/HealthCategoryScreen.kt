package nl.rijksoverheid.mgo.feature.dashboard.healthCategory

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.hilt.navigation.compose.hiltViewModel
import getString
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.error.ErrorBanner
import nl.rijksoverheid.mgo.component.error.ErrorBannerLoading
import nl.rijksoverheid.mgo.component.error.ErrorBannerState
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollLazyColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicator
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicatorType
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.snackbar.LocalSnackbarHostState
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerAlertDialog
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerBottomSheet
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerState
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceReferenceId
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_MEDICATION
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_PROBLEMS
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.listItemGroup.ListItemsGroup
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.type.HealthCategoryScreenType
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun HealthCategoryScreen(
  category: HealthCategoryGroup.HealthCategory,
  onClickListItem: (organization: MgoOrganization, referenceId: MgoResourceReferenceId) -> Unit,
  onNavigateBack: () -> Unit,
) {
  val viewModel =
    hiltViewModel<HealthCategoryScreenViewModel, HealthCategoryScreenViewModel.Factory>(
      creationCallback = { factory -> factory.create(category = category) },
    )
  val viewState by viewModel.viewState.collectAsState()

  var pdfViewerState: PdfViewerState? by remember { mutableStateOf(null) }
  pdfViewerState?.let { state ->
    PdfViewerBottomSheet(
      state = state,
      onDismissRequest = {
        pdfViewerState = null
      },
    )
  }

  LaunchedEffect(Unit) {
    viewModel.openPdfViewer.collectLatest { state ->
      pdfViewerState = state
    }
  }

  var showExportPdfDialog by remember { mutableStateOf(false) }
  if (showExportPdfDialog) {
    PdfViewerAlertDialog(
      onClickPositiveButton = {
        showExportPdfDialog = false
        viewModel.generatePdf()
      },
      onClickNegativeButton = {
        showExportPdfDialog = false
      },
      onDismissRequest = {
        showExportPdfDialog = false
      },
    )
  }

  HealthCategoryScreenContent(
    viewState = viewState,
    onClickListItem = { organization, referenceId ->
      onClickListItem(organization, referenceId)
    },
    onRetry = { viewModel.retry() },
    onGeneratePdf = {
      showExportPdfDialog = true
    },
    onTogglePinned = { viewModel.togglePinned() },
    onNavigateBack = onNavigateBack,
  )
}

@Composable
private fun HealthCategoryScreenContent(
  viewState: HealthCategoryScreenViewState,
  onRetry: () -> Unit,
  onClickListItem: (organization: MgoOrganization, referenceId: MgoResourceReferenceId) -> Unit,
  onGeneratePdf: () -> Unit,
  onTogglePinned: () -> Unit,
  onNavigateBack: () -> Unit,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)
  val snackbarHostState = LocalSnackbarHostState.current
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val resources = LocalResources.current
  val view = LocalView.current
  var snackbarJob by remember { mutableStateOf<Job?>(null) }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      MgoLargeTopAppBar(
        title = context.getString(viewState.category.heading),
        onNavigateBack = onNavigateBack,
        scrollBehavior = scrollBehavior,
        actions = {
          IconButton(
            onClick = {
              val willBePinned = !viewState.isPinned
              onTogglePinned()
              val message =
                resources.getString(
                  if (willBePinned) {
                    CopyR.string.toast_favorite_added_heading
                  } else {
                    CopyR.string.toast_favorite_removed_heading
                  },
                )
              snackbarJob?.cancel()
              snackbarHostState.currentSnackbarData?.dismiss()
              ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.CONFIRM)
              snackbarJob =
                coroutineScope.launch {
                  snackbarHostState.showSnackbar(message)
                }
            },
          ) {
            Icon(
              painter =
                painterResource(
                  if (viewState.isPinned) R.drawable.ic_push_pin_filled else R.drawable.ic_push_pin,
                ),
              contentDescription =
                stringResource(
                  if (viewState.isPinned) {
                    CopyR.string.overview_favorites_menu_remove
                  } else {
                    CopyR.string.overview_favorites_menu_add
                  },
                ),
            )
          }
          if (viewState.listItemsState is HealthCategoryScreenViewState.ListItemsState.Loaded) {
            IconButton(onGeneratePdf) {
              Icon(painter = painterResource(R.drawable.ic_download), null)
            }
          }
        },
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        MgoAutoScrollLazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          state = lazyListState,
        ) { canScroll ->

          item {
            Text(
              modifier = Modifier.padding(bottom = 16.dp),
              text = context.getString(viewState.category.description),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.LabelsSecondary(),
            )
          }

          when (val listItemState = viewState.listItemsState) {
            HealthCategoryScreenViewState.ListItemsState.Loading -> {
              item {
                LoadingContent(canScroll)
              }
            }

            HealthCategoryScreenViewState.ListItemsState.NoData -> {
              item {
                EmptyContent(
                  icon = MgoR.drawable.illustration_emptystate,
                  heading = CopyR.string.health_category_empty_heading,
                  subheading = CopyR.string.health_category_empty_subheading,
                  buttonText = CopyR.string.health_category_empty_action,
                  onClickButton = onNavigateBack,
                  canScroll = canScroll,
                )
              }
            }

            is HealthCategoryScreenViewState.ListItemsState.Error -> {
              item {
                EmptyContent(
                  icon =
                    when (listItemState) {
                      HealthCategoryScreenViewState.ListItemsState.Error.ServerError -> MgoR.drawable.illustration_no_access
                      HealthCategoryScreenViewState.ListItemsState.Error.UserError -> MgoR.drawable.illustration_no_internet
                    },
                  heading = CopyR.string.health_category_errornodata_heading,
                  subheading =
                    when (listItemState) {
                      HealthCategoryScreenViewState.ListItemsState.Error.ServerError -> CopyR.string.errorstate_serverside_heading
                      HealthCategoryScreenViewState.ListItemsState.Error.UserError -> CopyR.string.errorstate_clientside_heading
                    },
                  buttonText = CopyR.string.common_try_again,
                  onClickButton = onRetry,
                  canScroll = canScroll,
                )
              }
            }

            is HealthCategoryScreenViewState.ListItemsState.Loaded -> {
              LoadedContent(
                type = viewState.type,
                listItemsGroup = listItemState.listItemsGroup,
                onClickListItem = onClickListItem,
                banner = viewState.banner,
                onRetryClick = onRetry,
              )
            }
          }
        }
      }
    },
  )
}

@Composable
private fun LazyItemScope.LoadingContent(canScroll: Boolean) {
  Box(
    modifier = if (canScroll) Modifier else Modifier.fillParentMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      MgoProgressIndicator(type = MgoProgressIndicatorType.LARGE)
      Text(
        modifier = Modifier.padding(top = 16.dp),
        text = stringResource(id = CopyR.string.errorstate_loading),
        style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Suppress("ktlint:standard:function-naming")
private fun LazyListScope.LoadedContent(
  type: HealthCategoryScreenType,
  listItemsGroup: List<ListItemsGroup>,
  onClickListItem: (organization: MgoOrganization, referenceId: MgoResourceReferenceId) -> Unit,
  banner: ErrorBannerState?,
  onRetryClick: () -> Unit,
) {
  item(key = banner.hashCode()) {
    when (banner) {
      ErrorBannerState.Loading -> {
        ErrorBannerLoading(
          modifier = Modifier.padding(bottom = 32.dp).animateItem(),
        )
      }

      is ErrorBannerState.Error.ServerError -> {
        ErrorBanner(
          modifier = Modifier.padding(bottom = 32.dp).animateItem(),
          state =
            ErrorBannerState.Error
              .ServerError(banner.partial),
          onClickRetry = onRetryClick,
        )
      }

      is ErrorBannerState.Error.UserError -> {
        ErrorBanner(
          modifier = Modifier.padding(bottom = 32.dp).animateItem(),
          state =
            ErrorBannerState.Error
              .ServerError(banner.partial),
          onClickRetry = onRetryClick,
        )
      }

      null -> {
      }
    }
  }

  item(key = "amount") {
    val amount = listItemsGroup.sumOf { group -> group.items.size }
    val amountText = pluralStringResource(CopyR.plurals.health_category_num_results, amount, amount)
    Text(
      modifier = Modifier.padding(bottom = 12.dp),
      text = amountText,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
      fontWeight = FontWeight.SemiBold,
    )
  }

  when (type) {
    HealthCategoryScreenType.DATE -> ListItemsGroupedByDate(listItemGroups = listItemsGroup, onClickListItem = onClickListItem)
    HealthCategoryScreenType.SUBCATEGORY -> ListItemsGroupedBySubcategory(listItemGroups = listItemsGroup, onClickListItem = onClickListItem)
  }
}

@Composable
private fun LazyItemScope.EmptyContent(
  @DrawableRes icon: Int,
  @StringRes heading: Int,
  @StringRes subheading: Int,
  @StringRes buttonText: Int,
  onClickButton: () -> Unit,
  canScroll: Boolean,
) {
  Column(
    modifier = if (canScroll) Modifier.padding(top = 16.dp) else Modifier.fillParentMaxSize().padding(top = 16.dp),
  ) {
    Column(
      modifier = if (canScroll) Modifier else Modifier.weight(1f),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        modifier =
          Modifier
            .width(200.dp),
        painter = painterResource(id = icon),
        contentDescription = null,
      )

      Text(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        text = stringResource(id = heading),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
      )

      Text(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 16.dp),
        text = stringResource(id = subheading),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsSecondary(),
        textAlign = TextAlign.Center,
      )
    }

    MgoBottomButtons(
      primaryButton =
        MgoBottomButton(
          text = stringResource(id = buttonText),
          onClick = onClickButton,
          theme = MgoButtonTheme.SOLID,
        ),
      isElevated = false,
      horizontalPadding = 0.dp,
    )
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenLoadingPreview() {
  MgoTheme {
    HealthCategoryScreenContent(
      viewState =
        HealthCategoryScreenViewState(
          category = TEST_HEALTH_CATEGORY_PROBLEMS,
          listItemsState = HealthCategoryScreenViewState.ListItemsState.Loading,
          banner = null,
          type = HealthCategoryScreenType.SUBCATEGORY,
        ),
      onClickListItem = { _, _ -> },
      onRetry = {},
      onGeneratePdf = {},
      onTogglePinned = {},
      onNavigateBack = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenLoadedGroupedBySubcategoryPreview() {
  MgoTheme {
    HealthCategoryScreenContent(
      viewState =
        HealthCategoryScreenViewState(
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          listItemsState =
            HealthCategoryScreenViewState.ListItemsState.Loaded(
              listItemsGroup = listOf(TEST_LIST_ITEM_GROUP_GROUPED_BY_SUBCATEGORY),
            ),
          banner = null,
          type = HealthCategoryScreenType.SUBCATEGORY,
        ),
      onClickListItem = { _, _ -> },
      onRetry = {},
      onGeneratePdf = {},
      onTogglePinned = {},
      onNavigateBack = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenLoadedGroupedByDatePreview() {
  MgoTheme {
    HealthCategoryScreenContent(
      viewState =
        HealthCategoryScreenViewState(
          category = TEST_HEALTH_CATEGORY_MEDICATION,
          listItemsState =
            HealthCategoryScreenViewState.ListItemsState.Loaded(
              listItemsGroup = listOf(TEST_LIST_ITEM_GROUP_GROUPED_BY_DATE_1, TEST_LIST_ITEM_GROUP_GROUPED_BY_DATE_2, TEST_LIST_ITEM_GROUP_GROUPED_BY_DATE_3),
            ),
          banner = null,
          type = HealthCategoryScreenType.DATE,
        ),
      onClickListItem = { _, _ -> },
      onRetry = {},
      onGeneratePdf = {},
      onTogglePinned = {},
      onNavigateBack = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenNoDataPreview() {
  MgoTheme {
    MgoTheme {
      HealthCategoryScreenContent(
        viewState =
          HealthCategoryScreenViewState(
            category = TEST_HEALTH_CATEGORY_MEDICATION,
            listItemsState = HealthCategoryScreenViewState.ListItemsState.NoData,
            banner = null,
            type = HealthCategoryScreenType.SUBCATEGORY,
          ),
        onClickListItem = { _, _ -> },
        onRetry = {},
        onGeneratePdf = {},
        onTogglePinned = {},
        onNavigateBack = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenUserErrorPreview() {
  MgoTheme {
    MgoTheme {
      HealthCategoryScreenContent(
        viewState =
          HealthCategoryScreenViewState(
            category = TEST_HEALTH_CATEGORY_MEDICATION,
            listItemsState = HealthCategoryScreenViewState.ListItemsState.Error.UserError,
            banner = null,
            type = HealthCategoryScreenType.SUBCATEGORY,
          ),
        onClickListItem = { _, _ -> },
        onRetry = {},
        onGeneratePdf = {},
        onTogglePinned = {},
        onNavigateBack = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun HealthCategoryScreenServerErrorPreview() {
  MgoTheme {
    MgoTheme {
      HealthCategoryScreenContent(
        viewState =
          HealthCategoryScreenViewState(
            category = TEST_HEALTH_CATEGORY_MEDICATION,
            listItemsState = HealthCategoryScreenViewState.ListItemsState.Error.ServerError,
            banner = null,
            type = HealthCategoryScreenType.SUBCATEGORY,
          ),
        onClickListItem = { _, _ -> },
        onRetry = {},
        onGeneratePdf = {},
        onTogglePinned = {},
        onNavigateBack = {},
      )
    }
  }
}
