package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_STUDY_MULTIPLE_FRAMES
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewerContentState
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewerImageScrubber
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image.DicomViewerImage
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun DicomViewerContentCompact(
  viewState: DicomViewerContentState.Loaded,
  onClickImage: (instance: DicomViewerStudy.Instance) -> Unit,
  modifier: Modifier = Modifier,
) {
  val instances by remember(viewState.study) {
    derivedStateOf { viewState.study.series.flatMap { it.instances } }
  }
  var selectedInstance by remember { mutableStateOf(instances.first()) }
  var selectedFrame by remember { mutableStateOf(selectedInstance.frameUrls?.first() ?: selectedInstance.renderUrl) }
  var bottomSheetState: DicomViewerStudy? by remember { mutableStateOf(null) }
  bottomSheetState?.let { study ->
    DicomViewerBottomSheet(
      study = study,
      organization = viewState.organization,
      dataServiceId = viewState.dataServiceId,
      selectedInstance = selectedInstance,
      onInstanceSelected = { instance ->
        selectedInstance = instance
      },
      onDismissRequest = {
        bottomSheetState = null
      },
    )
  }

  Column(modifier = modifier) {
    MgoListItemCard(
      modifier = Modifier.padding(horizontal = 16.dp),
      position = MgoListItemCardPosition.SINGLE,
      headline = selectedInstance.title,
      supporting = selectedInstance.description,
      trailing = stringResource(CopyR.string.dicom_viewer_selected_instance_selected_instance, instances.indexOf(selectedInstance) + 1, instances.size),
      onClick = {
        bottomSheetState = viewState.study
      },
    )
    DicomViewerImage(
      modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(top = 16.dp),
      imageGatewayUrl = selectedFrame,
      organization = viewState.organization,
      dataServiceId = viewState.dataServiceId,
      contentScale = ContentScale.Crop,
      onClick = { onClickImage(selectedInstance) },
    )
    val currentFrame = selectedInstance.frameUrls?.indexOf(selectedFrame)?.plus(1) ?: 1
    val totalFrames = selectedInstance.numberOfFrames?.toInt() ?: 1
    if (totalFrames > 1) {
      DicomViewerImageScrubber(
        currentFrame = currentFrame,
        totalFrames = totalFrames,
        onSetFrame = { position ->
          selectedInstance.frameUrls?.get(position)?.let { frame ->
            selectedFrame = frame
          }
        },
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
      )
    }
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerContentCompactPreview() {
  MgoTheme {
    DicomViewerContentCompact(
      modifier = Modifier.fillMaxWidth(),
      viewState = DicomViewerContentState.Loaded(study = TEST_DICOM_VIEWER_STUDY, organization = TEST_MGO_ORGANIZATION, dataServiceId = "61"),
      onClickImage = {},
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerContentCompactWithScrubberPreview() {
  MgoTheme {
    DicomViewerContentCompact(
      modifier = Modifier.fillMaxWidth(),
      viewState =
        DicomViewerContentState.Loaded(
          study = TEST_DICOM_STUDY_MULTIPLE_FRAMES,
          organization = TEST_MGO_ORGANIZATION,
          dataServiceId = "61",
        ),
      onClickImage = {},
    )
  }
}
