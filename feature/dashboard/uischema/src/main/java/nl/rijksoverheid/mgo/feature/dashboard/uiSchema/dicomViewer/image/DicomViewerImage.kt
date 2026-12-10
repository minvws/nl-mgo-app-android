package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.sensitiveContent
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import net.engawapg.lib.zoomable.ZoomState
import net.engawapg.lib.zoomable.zoomable
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.theme.BackgroundsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.DicomViewerErrorState

internal data class DicomViewerImageZoomConfig(
  val zoomState: ZoomState,
  val onTap: (() -> Unit)? = null,
)

@Composable
internal fun DicomViewerImage(
  imageGatewayUrl: String,
  organization: MgoOrganization,
  dataServiceId: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit,
  zoomConfig: DicomViewerImageZoomConfig? = null,
  onClick: (() -> Unit)? = null,
) {
  val clickableModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
  if (LocalInspectionMode.current) {
    DicomViewerImageLoading(
      modifier = clickableModifier,
    )
  } else {
    val viewModel =
      hiltViewModel<DicomViewerImageViewModel, DicomViewerImageViewModel.Factory>(
        creationCallback = { factory -> factory.create(imageGatewayUrl, organization, dataServiceId) },
        key = imageGatewayUrl,
      )
    val imageState by viewModel.image.collectAsStateWithLifecycle()
    DicomViewerImageContent(
      modifier = clickableModifier,
      imageState = imageState,
      contentScale = contentScale,
      zoomConfig = zoomConfig,
      onRetry = {
        viewModel.fetchImage()
      },
    )
  }
}

@Composable
private fun DicomViewerImageContent(
  imageState: DicomViewerImageState,
  contentScale: ContentScale,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
  zoomConfig: DicomViewerImageZoomConfig? = null,
) {
  AnimatedContent(
    modifier = modifier,
    targetState = imageState,
    transitionSpec = {
      fadeIn() togetherWith fadeOut()
    },
  ) { state ->
    when (state.contentState) {
      DicomViewerImageContentState.Loading -> {
        DicomViewerImageLoading(modifier = Modifier.fillMaxSize())
      }

      is DicomViewerImageContentState.Loaded -> {
        DicomViewerImageLoaded(
          modifier = Modifier.fillMaxSize(),
          imageState = state.contentState,
          contentScale = contentScale,
          zoomConfig = zoomConfig,
        )
      }

      is DicomViewerImageContentState.Error -> {
        DicomViewerErrorState(
          modifier = Modifier.fillMaxSize(),
          error = state.contentState.toRemoteError(),
          loading = imageState.retry,
          onClickRetry = onRetry,
        )
      }
    }
  }
}

@Composable
private fun DicomViewerImageLoading(modifier: Modifier = Modifier) {
  val background = MaterialTheme.colorScheme.BackgroundsPrimary(!isSystemInDarkTheme()).copy(alpha = 0.08f)
  Box(modifier = modifier.background(background))
}

@Composable
private fun DicomViewerImageLoaded(
  imageState: DicomViewerImageContentState.Loaded,
  contentScale: ContentScale,
  modifier: Modifier = Modifier,
  zoomConfig: DicomViewerImageZoomConfig? = null,
) {
  val context = LocalContext.current
  SubcomposeAsyncImage(
    modifier = modifier,
    model =
      ImageRequest
        .Builder(context)
        .data(imageState.image)
        .crossfade(true)
        .build(),
    contentDescription = null,
    contentScale = contentScale,
  ) {
    val state by painter.state.collectAsState()

    when (state) {
      is AsyncImagePainter.State.Success -> {
        SubcomposeAsyncImageContent(
          modifier =
            Modifier
              .sensitiveContent()
              .background(Color.Black)
              .let {
                if (zoomConfig != null) {
                  it.zoomable(zoomConfig.zoomState, onTap = zoomConfig.onTap?.let { tap -> { _: Offset -> tap() } })
                } else {
                  it
                }
              },
        )
      }

      else -> {
        val background = MaterialTheme.colorScheme.BackgroundsPrimary(!isSystemInDarkTheme()).copy(alpha = 0.08f)
        Box(modifier = modifier.background(background))
      }
    }
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerImageLoadingPreview() {
  MgoTheme {
    DicomViewerImageContent(
      imageState = DicomViewerImageState(retry = false, contentState = DicomViewerImageContentState.Loading),
      contentScale = ContentScale.Fit,
      onRetry = {},
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerImageLoadedPreview() {
  MgoTheme {
    DicomViewerImageContent(
      imageState = DicomViewerImageState(retry = false, contentState = DicomViewerImageContentState.Loaded("".toByteArray())),
      contentScale = ContentScale.Fit,
      onRetry = {},
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerImageErrorPreview() {
  MgoTheme {
    DicomViewerImageContent(
      imageState = DicomViewerImageState(retry = false, contentState = DicomViewerImageContentState.Error.User),
      contentScale = ContentScale.Fit,
      onRetry = {},
    )
  }
}
