package nl.rijksoverheid.mgo.feature.dashboard.uiSchema

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.mgo.mgoListItemCardPosition
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerAlertDialog
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerBottomSheet
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerState
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRowStaticValue
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRows
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaSection
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceReferenceId
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSchema
import nl.rijksoverheid.mgo.data.pft.Pft
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewer
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.UISchemaRowDetailsLink
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.UiSchemaRowReference
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.UiSchemaRowStatic
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.binary.UiSchemaRowBinary
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.link.UiSchemaRowLink
import java.io.File

object UiSchemaScreenTestTag {
  const val LIST = "UiSchemaScreenList"
  const val LIST_ITEM = "UiSchemaScreenListItem"
}

@Composable
fun UiSchemaScreen(
  organization: MgoOrganization,
  referenceId: MgoResourceReferenceId,
  isSummary: Boolean,
  isBottomSheet: Boolean = false,
  onNavigateBack: (() -> Unit)? = null,
  onNavigateToReference: (organization: MgoOrganization, referenceId: MgoResourceReferenceId) -> Unit,
  onNavigateToDicomViewer: (organization: MgoOrganization, selectedInstance: DicomViewerStudy.Instance, dataServiceId: String) -> Unit,
) {
  var uiSchemaBottomSheet: Pair<MgoOrganization, MgoResourceReferenceId>? by remember { mutableStateOf(null) }
  uiSchemaBottomSheet?.let { uiSchemaData ->
    UiSchemaBottomSheet(
      organization = uiSchemaData.first,
      referenceId = uiSchemaData.second,
      onDismissRequest = { uiSchemaBottomSheet = null },
      onNavigateToDicomViewer = onNavigateToDicomViewer,
    )
  }

  var pftBottomSheet: Pft? by remember { mutableStateOf(null) }
  pftBottomSheet?.let { pft ->
    PftBottomSheet(
      pft = pft,
      onDismissRequest = { pftBottomSheet = null },
    )
  }

  var pdfViewerState: PdfViewerState? by remember { mutableStateOf(null) }
  pdfViewerState?.let { state ->
    PdfViewerBottomSheet(
      state = state,
      onDismissRequest = {
        pdfViewerState = null
      },
    )
  }

  var showExportPdfDialog: PdfViewerState? by remember { mutableStateOf(null) }
  showExportPdfDialog?.let {
    PdfViewerAlertDialog(
      onClickPositiveButton = {
        showExportPdfDialog = null
        pdfViewerState = it
      },
      onClickNegativeButton = {
        showExportPdfDialog = null
      },
      onDismissRequest = {
        showExportPdfDialog = null
      },
    )
  }

  val viewModel =
    hiltViewModel<UiSchemaScreenViewModel, UiSchemaScreenViewModel.Factory>(
      creationCallback = { factory ->
        factory.create(organization = organization, referenceId = referenceId, isSummary = isSummary, isBottomSheet = isBottomSheet)
      },
    )
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()

  // Handle opening pdf in a pdf bottom sheet
  LaunchedEffect(Unit) {
    viewModel.openPdfViewer.collectLatest {
      showExportPdfDialog = it
    }
  }

  // When clicking on a reference, open the ui schema in a bottom sheet
  LaunchedEffect(Unit) {
    viewModel.navigateToBottomSheet.collectLatest { navigateToReferenceId ->
      uiSchemaBottomSheet = Pair(organization, navigateToReferenceId)
    }
  }

  // When clicking on details, open the ui schema as new navigation
  LaunchedEffect(Unit) {
    viewModel.navigateToNewScreen.collectLatest { navigateToReferenceId ->
      onNavigateToReference(organization, navigateToReferenceId)
    }
  }

  UiSchemaScreenContent(
    viewState = viewState,
    onClickDetailLink = {
      viewModel.onClickDetailsLink()
    },
    onClickReference = { row ->
      viewModel.onClickReferenceRow(row)
    },
    onGeneratePdf = { uiSchema -> viewModel.generatePdf(uiSchema) },
    onShowPdf = { file ->
      pdfViewerState = PdfViewerState.Loaded(file)
    },
    onShowPft = { pft ->
      pftBottomSheet = pft
    },
    isBottomSheet = isBottomSheet,
    onNavigateBack = onNavigateBack,
    onNavigateToDicomViewer = onNavigateToDicomViewer,
  )
}

@Composable
private fun UiSchemaScreenContent(
  viewState: UiSchemaScreenViewState,
  isBottomSheet: Boolean,
  onClickDetailLink: (row: UISchemaRow.DetailsLink) -> Unit,
  onClickReference: (row: UISchemaRow.Reference) -> Unit,
  onGeneratePdf: (uiSchema: HealthUiSchema) -> Unit,
  onShowPdf: (file: File) -> Unit,
  onShowPft: (pft: Pft) -> Unit,
  onNavigateBack: (() -> Unit)?,
  onNavigateToDicomViewer: (organization: MgoOrganization, selectedInstance: DicomViewerStudy.Instance, dataServiceId: String) -> Unit,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
  Scaffold(
    modifier =
      Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).then(
        if (isBottomSheet) Modifier.fillMaxHeight(0.95f) else Modifier,
      ),
    topBar = {
      MgoLargeTopAppBar(
        title = viewState.toolbarTitle,
        onNavigateBack = onNavigateBack,
        scrollBehavior = scrollBehavior,
        windowInsets = if (isBottomSheet) WindowInsets(0) else TopAppBarDefaults.windowInsets,
        actions = {
          val uiSchema = viewState.uiSchema
          if (uiSchema != null && !isBottomSheet) {
            IconButton({ onGeneratePdf(uiSchema) }) {
              Icon(painter = painterResource(R.drawable.ic_download), null)
            }
          }
        },
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        LazyColumn(
          modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST),
          state = lazyListState,
        ) {
          items(viewState.sections.size) { position ->
            when (val section = viewState.sections[position]) {
              is UISchemaSection.UISchemaSectionCard -> {
                UiSchemaSectionCard(
                  section = section,
                  organization = viewState.organization,
                  dataServiceId = viewState.dataServiceId,
                  onClickDetailLink = onClickDetailLink,
                  onClickReference = onClickReference,
                  onClickPft = onShowPft,
                  onShowPdf = onShowPdf,
                  modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
                )
              }

              is UISchemaSection.UISchemaDicomViewer -> {
                UISchemaSectionDicomViewer(
                  url = section.url,
                  organization = viewState.organization,
                  dataServiceId = viewState.dataServiceId,
                  onNavigateToDicomViewer = onNavigateToDicomViewer,
                  // Horizontal padding is applied inside compact content so the image can be edge-to-edge.
                  modifier = Modifier.padding(bottom = 32.dp),
                )
              }
            }
          }
        }
      }
    },
  )
}

@Composable
private fun UiSchemaSectionCard(
  section: UISchemaSection.UISchemaSectionCard,
  organization: MgoOrganization,
  dataServiceId: String,
  onClickDetailLink: (row: UISchemaRow.DetailsLink) -> Unit,
  onClickReference: (row: UISchemaRow.Reference) -> Unit,
  onShowPdf: (file: File) -> Unit,
  onClickPft: (pft: Pft) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    val heading = section.heading
    if (heading != null) {
      Text(
        modifier = Modifier.padding(bottom = 12.dp),
        text = heading,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
      )
    } else {
      Spacer(modifier = Modifier.height(12.dp))
    }

    val totalRows = section.rows.sumOf { rowGroup -> rowGroup.rows.size }
    var flatIndex = 0
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      section.rows.forEach { rowGroup ->
        rowGroup.rows.forEachIndexed { rowIndex, row ->
          val additionalPaddingStart = if (rowGroup.rows.size > 1) 16.dp else 0.dp
          MgoCard(
            modifier = Modifier.fillMaxWidth(),
            shape = mgoListItemCardPosition(index = flatIndex++, size = totalRows).getShape(),
          ) {
            Column {
              if (rowIndex == 0) {
                rowGroup.heading?.let { heading ->
                  Text(
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                    text = heading,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              when (row) {
                is UISchemaRow.Static -> {
                  UiSchemaRowStatic(
                    modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM).padding(start = additionalPaddingStart),
                    row = row,
                    onClickPft = onClickPft,
                  )
                }

                is UISchemaRow.Reference -> {
                  UiSchemaRowReference(
                    modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM).padding(start = additionalPaddingStart),
                    row = row,
                    onClick = onClickReference,
                  )
                }

                is UISchemaRow.Binary -> {
                  UiSchemaRowBinary(
                    modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM).padding(start = additionalPaddingStart),
                    row = row,
                    organization = organization,
                    onShowPdf = onShowPdf,
                  )
                }

                is UISchemaRow.Link -> {
                  UiSchemaRowLink(
                    modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM).padding(start = additionalPaddingStart),
                    row = row,
                    organization = organization,
                    dataServiceId = dataServiceId,
                    onShowPdf = onShowPdf,
                  )
                }

                is UISchemaRow.DetailsLink -> {
                  UISchemaRowDetailsLink(
                    modifier = Modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM).padding(start = additionalPaddingStart),
                    row = row,
                    onClick = onClickDetailLink,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UISchemaSectionDicomViewer(
  url: String,
  organization: MgoOrganization,
  dataServiceId: String,
  onNavigateToDicomViewer: (organization: MgoOrganization, selectedInstance: DicomViewerStudy.Instance, dataServiceId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  DicomViewer(
    modifier = modifier.testTag(UiSchemaScreenTestTag.LIST_ITEM),
    organization = organization,
    dataServiceId = dataServiceId,
    dicomMetaDataUrl = url,
    onClickImage = { instance -> onNavigateToDicomViewer(organization, instance, dataServiceId) },
  )
}

@DefaultPreviews
@Composable
internal fun UiSchemaScreenContentCardsPreview() {
  MgoTheme {
    UiSchemaScreenContent(
      viewState =
        UiSchemaScreenViewState(
          toolbarTitle = "Titel",
          organization = TEST_MGO_ORGANIZATION,
          dataServiceId = "48",
          uiSchema = null,
          sections =
            listOf(
              UISchemaSection.UISchemaSectionCard(
                heading = null,
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Static(
                            heading = "Row Heading 1",
                            value = listOf(UISchemaRowStaticValue("Row Value 1")),
                          ),
                          UISchemaRow.Static(
                            heading = "Row Heading 2",
                            value = listOf(UISchemaRowStaticValue("Row Value 2")),
                          ),
                        ),
                    ),
                    UISchemaRows(
                      heading = "Subgroep",
                      rows =
                        listOf(
                          UISchemaRow.Static(
                            heading = "Row Heading 3",
                            value = listOf(UISchemaRowStaticValue("Row Value 3")),
                          ),
                          UISchemaRow.Static(
                            heading = "Row Heading 4",
                            value = listOf(UISchemaRowStaticValue("Row Value 4")),
                          ),
                        ),
                    ),
                  ),
              ),
              UISchemaSection.UISchemaSectionCard(
                heading = "Section Heading 1",
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Static(
                            heading = "Row Heading 3",
                            listOf(UISchemaRowStaticValue("Row Value 3")),
                          ),
                        ),
                    ),
                  ),
              ),
              UISchemaSection.UISchemaSectionCard(
                heading = "Section Heading 2",
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Reference(
                            heading = null,
                            value = "Reference",
                            icon = null,
                            referenceId = "1",
                          ),
                        ),
                    ),
                  ),
              ),
              UISchemaSection.UISchemaSectionCard(
                heading = "Section Heading 3",
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Binary.NotDownloaded.Idle(
                            heading = null,
                            value = "File",
                            binary = "",
                          ),
                        ),
                    ),
                  ),
              ),
              UISchemaSection.UISchemaSectionCard(
                heading = "Section Heading 4",
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Link.NotDownloaded.Idle(
                            heading = null,
                            value = "Link",
                            url = "https://www.google.com",
                          ),
                        ),
                    ),
                  ),
              ),
            ),
        ),
      onClickReference = {},
      onClickDetailLink = {},
      onNavigateBack = {},
      isBottomSheet = false,
      onShowPft = {},
      onGeneratePdf = {},
      onShowPdf = {},
      onNavigateToDicomViewer = { _, _, _ -> },
    )
  }
}

@DefaultPreviews
@Composable
internal fun UiSchemaScreenContentDicomViewerPreview() {
  MgoTheme {
    UiSchemaScreenContent(
      viewState =
        UiSchemaScreenViewState(
          toolbarTitle = "Titel",
          organization = TEST_MGO_ORGANIZATION,
          dataServiceId = "48",
          uiSchema = null,
          sections =
            listOf(
              UISchemaSection.UISchemaDicomViewer(
                url = "https://www.google.com",
              ),
              UISchemaSection.UISchemaSectionCard(
                heading = null,
                rows =
                  listOf(
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Static(
                            heading = "Row Heading 1",
                            value = listOf(UISchemaRowStaticValue("Row Value 1")),
                          ),
                        ),
                    ),
                    UISchemaRows(
                      heading = null,
                      rows =
                        listOf(
                          UISchemaRow.Static(
                            heading = "Row Heading 2",
                            value = listOf(UISchemaRowStaticValue("Row Value 2")),
                          ),
                        ),
                    ),
                  ),
              ),
            ),
        ),
      onClickReference = {},
      onClickDetailLink = {},
      onNavigateBack = {},
      isBottomSheet = false,
      onShowPft = {},
      onGeneratePdf = {},
      onShowPdf = {},
      onNavigateToDicomViewer = { _, _, _ -> },
    )
  }
}
