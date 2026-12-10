package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.fullscreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import net.engawapg.lib.zoomable.rememberZoomState
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.BackgroundsSecondary
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_STUDY_MULTIPLE_FRAMES
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY_INSTANCE
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewerImageScrubber
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image.DicomViewerImage
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image.DicomViewerImageZoomConfig
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun DicomViewerFullScreen(
  organization: MgoOrganization,
  dataServiceId: String,
  selectedInstance: DicomViewerStudy.Instance,
  onNavigateBack: () -> Unit,
) {
  var selectedFrame by
    remember(selectedInstance) {
      mutableStateOf(selectedInstance.frameUrls?.first() ?: selectedInstance.renderUrl)
    }
  val zoomState = rememberZoomState()
  var controlsVisible by remember { mutableStateOf(true) }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = Color.Black,
    contentWindowInsets = WindowInsets(0),
  ) { contentPadding ->
    Box(
      modifier = Modifier.padding(contentPadding).fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      DicomViewerImage(
        modifier = Modifier.fillMaxSize(),
        imageGatewayUrl = selectedFrame,
        organization = organization,
        dataServiceId = dataServiceId,
        contentScale = ContentScale.Fit,
        zoomConfig =
          DicomViewerImageZoomConfig(
            zoomState = zoomState,
            onTap = { controlsVisible = !controlsVisible },
          ),
      )
      DicomViewerFullScreenCloseButton(
        visible = controlsVisible,
        onNavigateBack = onNavigateBack,
        modifier = Modifier.align(Alignment.TopStart),
      )
      DicomViewerFullScreenScrubber(
        visible = controlsVisible,
        selectedInstance = selectedInstance,
        selectedFrame = selectedFrame,
        onSetFrame = { frame -> selectedFrame = frame },
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }
}

@Composable
private fun DicomViewerFullScreenCloseButton(
  visible: Boolean,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter = fadeIn(),
    exit = fadeOut(),
  ) {
    Box(
      modifier =
        Modifier
          .windowInsetsPadding(WindowInsets.systemBars)
          .padding(8.dp),
    ) {
      FilledIconButton(
        onClick = onNavigateBack,
        colors =
          IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.BackgroundsSecondary(),
            contentColor = MaterialTheme.colorScheme.LabelsPrimary(),
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(CopyR.string.common_close),
        )
      }
    }
  }
}

@Composable
private fun DicomViewerFullScreenScrubber(
  visible: Boolean,
  selectedInstance: DicomViewerStudy.Instance,
  selectedFrame: String,
  onSetFrame: (frame: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalFrames = selectedInstance.numberOfFrames?.toInt() ?: 1
  if (totalFrames <= 1) return
  val currentFrame = selectedInstance.frameUrls?.indexOf(selectedFrame)?.plus(1) ?: 1

  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter = fadeIn(),
    exit = fadeOut(),
  ) {
    DicomViewerImageScrubber(
      currentFrame = currentFrame,
      totalFrames = totalFrames,
      onSetFrame = { position ->
        selectedInstance.frameUrls?.get(position)?.let { frame -> onSetFrame(frame) }
      },
      modifier =
        Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.systemBars)
          .padding(16.dp),
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerFullScreenPreview() {
  MgoTheme {
    DicomViewerFullScreen(
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      selectedInstance = TEST_DICOM_VIEWER_STUDY_INSTANCE,
      onNavigateBack = {},
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerFullScreenWithScrubberPreview() {
  MgoTheme {
    DicomViewerFullScreen(
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      selectedInstance =
        TEST_DICOM_STUDY_MULTIPLE_FRAMES.series
          .first()
          .instances
          .first(),
      onNavigateBack = {},
    )
  }
}
