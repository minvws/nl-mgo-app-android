package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.mgo.window.LocalWindowSizeClass
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.PreviewTabletLightDark
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact.DicomViewerContentCompact
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact.DicomViewerLoadingCompact
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.expanded.DicomViewerContentExpanded
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.expanded.DicomViewerLoadingExpanded

@Composable
fun DicomViewer(
  organization: MgoOrganization,
  dataServiceId: String,
  dicomMetaDataUrl: String,
  onClickImage: (instance: DicomViewerStudy.Instance) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (LocalInspectionMode.current) {
    DicomViewerContent(
      viewState = DicomViewerViewState(retry = true, contentState = DicomViewerContentState.Loading),
      onRetry = {},
      onClickImage = onClickImage,
      modifier = modifier,
    )
  } else {
    val viewModel =
      hiltViewModel<DicomViewerViewModel, DicomViewerViewModel.Factory>(
        creationCallback = { factory -> factory.create(organization, dataServiceId, dicomMetaDataUrl) },
        key = "dicom",
      )
    val viewState by viewModel.viewState.collectAsState()

    DicomViewerContent(
      viewState = viewState,
      onRetry = {
        viewModel.fetchStudy()
      },
      onClickImage = onClickImage,
      modifier = modifier,
    )
  }
}

@Composable
private fun DicomViewerContent(
  viewState: DicomViewerViewState,
  onRetry: () -> Unit,
  onClickImage: (instance: DicomViewerStudy.Instance) -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = viewState,
    transitionSpec = {
      fadeIn() togetherWith fadeOut()
    },
  ) { state ->

    if (LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Compact) {
      when (state.contentState) {
        is DicomViewerContentState.Loading -> {
          DicomViewerLoadingCompact(modifier = modifier.fillMaxSize())
        }

        is DicomViewerContentState.Loaded -> {
          DicomViewerContentCompact(
            modifier = modifier.fillMaxSize(),
            viewState = state.contentState,
            onClickImage = onClickImage,
          )
        }

        is DicomViewerContentState.Error -> {
          DicomViewerErrorState(
            modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
            error = state.contentState.toRemoteError(),
            loading = state.retry,
            onClickRetry = onRetry,
          )
        }
      }
    } else {
      when (state.contentState) {
        is DicomViewerContentState.Loading -> {
          DicomViewerLoadingExpanded(modifier = modifier.fillMaxWidth().height(680.dp).padding(horizontal = 16.dp))
        }

        is DicomViewerContentState.Loaded -> {
          DicomViewerContentExpanded(
            modifier = modifier.fillMaxWidth().height(680.dp).padding(horizontal = 16.dp),
            viewState = state.contentState,
            onClickImage = onClickImage,
          )
        }

        is DicomViewerContentState.Error -> {
          DicomViewerErrorState(
            modifier = modifier.fillMaxWidth().height(680.dp).padding(horizontal = 16.dp),
            error = state.contentState.toRemoteError(),
            loading = state.retry,
            onClickRetry = onRetry,
          )
        }
      }
    }
  }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@PreviewLightDark
@PreviewTabletLightDark
@Composable
internal fun DicomViewerContentLoadingPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      DicomViewerContent(
        modifier = Modifier.fillMaxWidth(),
        viewState = DicomViewerViewState(retry = true, contentState = DicomViewerContentState.Loading),
        onRetry = {
        },
        onClickImage = { _ -> },
      )
    }
  }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@PreviewLightDark
@PreviewTabletLightDark
@Composable
internal fun DicomViewerLoadedPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      val study =
        TEST_DICOM_VIEWER_STUDY
      DicomViewerContent(
        modifier = Modifier.fillMaxWidth(),
        viewState =
          DicomViewerViewState(
            retry = false,
            contentState =
              DicomViewerContentState.Loaded(
                study = study,
                organization = TEST_MGO_ORGANIZATION,
                dataServiceId = "61",
              ),
          ),
        onRetry = {},
        onClickImage = { _ -> },
      )
    }
  }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@PreviewLightDark
@PreviewTabletLightDark
@Composable
internal fun DicomViewerErrorPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      DicomViewerContent(
        modifier = Modifier.fillMaxWidth(),
        viewState =
          DicomViewerViewState(
            retry = false,
            contentState = DicomViewerContentState.Error.User,
          ),
        onRetry = {},
        onClickImage = { _ -> },
      )
    }
  }
}
