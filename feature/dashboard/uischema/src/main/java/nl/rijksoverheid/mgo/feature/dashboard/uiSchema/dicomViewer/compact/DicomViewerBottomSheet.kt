package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.mgo.MgoBottomSheet
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewerMenu
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
internal fun DicomViewerBottomSheet(
  study: DicomViewerStudy,
  organization: MgoOrganization,
  dataServiceId: String,
  selectedInstance: DicomViewerStudy.Instance,
  onInstanceSelected: (instance: DicomViewerStudy.Instance) -> Unit,
  onDismissRequest: () -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  MgoBottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
  ) {
    DicomViewerBottomSheetContent(
      study = study,
      organization = organization,
      dataServiceId = dataServiceId,
      selectedInstance = selectedInstance,
      onClickInstance = { instance ->
        coroutineScope.launch {
          sheetState.hide()
          onDismissRequest()
          onInstanceSelected(instance)
        }
      },
      onNavigateBack = {
        coroutineScope.launch {
          sheetState.hide()
          onDismissRequest()
        }
      },
    )
  }
}

@Composable
private fun DicomViewerBottomSheetContent(
  study: DicomViewerStudy,
  organization: MgoOrganization,
  dataServiceId: String,
  selectedInstance: DicomViewerStudy.Instance,
  onClickInstance: (instance: DicomViewerStudy.Instance) -> Unit,
  onNavigateBack: () -> Unit,
) {
  Scaffold(
    modifier = Modifier.fillMaxWidth().fillMaxHeight(0.95f),
    topBar = {
      MgoTopAppBar(
        title = stringResource(CopyR.string.dicom_viewer_dicom_picker_heading),
        windowInsets = WindowInsets(0),
        navigationIcon = Icons.Rounded.Close,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onNavigateBack = onNavigateBack,
      )
    },
    content = { contentPadding ->
      DicomViewerMenu(
        modifier = Modifier.padding(contentPadding),
        study = study,
        organization = organization,
        dataServiceId = dataServiceId,
        selectedInstance = selectedInstance,
        onClickInstance = onClickInstance,
      )
    },
  )
}

@PreviewLightDark
@Composable
internal fun DicomViewerBottomSheetPreview() {
  MgoTheme {
    val study = TEST_DICOM_VIEWER_STUDY
    DicomViewerBottomSheetContent(
      study = study,
      selectedInstance =
        study.series
          .first()
          .instances
          .first(),
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      onClickInstance = {},
      onNavigateBack = {},
    )
  }
}
