package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.mgo.MgoButton
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.error.RemoteError
import nl.rijksoverheid.mgo.component.mgo.error.getImage
import nl.rijksoverheid.mgo.component.mgo.error.getSubheading
import nl.rijksoverheid.mgo.component.mgo.window.LocalWindowSizeClass
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
internal fun DicomViewerErrorState(
  error: RemoteError,
  loading: Boolean,
  onClickRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier) {
    Column(modifier = modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
      val imageSize = if (LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Compact) 150.dp else 200.dp
      Image(modifier = Modifier.size(imageSize), painter = painterResource(error.getImage()), contentDescription = null)
      Text(
        modifier = Modifier.padding(top = 24.dp),
        text = stringResource(CopyR.string.dicom_viewer_error_heading),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.LabelsPrimary(),
        textAlign = TextAlign.Center,
      )
      Text(
        modifier = Modifier.padding(top = 8.dp),
        text = stringResource(error.getSubheading()),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsSecondary(),
        textAlign = TextAlign.Center,
      )

      MgoButton(
        modifier = Modifier.padding(top = 24.dp),
        buttonText = stringResource(CopyR.string.common_try_again),
        buttonTheme = if (loading) MgoButtonTheme.DISABLED else MgoButtonTheme.SOLID,
        icon = MgoR.drawable.ic_refresh,
        isLoading = loading,
        onClick = onClickRetry,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun DicomViewerErrorUserStatePreview() {
  MgoTheme {
    DicomViewerErrorState(modifier = Modifier.padding(16.dp), error = RemoteError.USER, loading = false, onClickRetry = {})
  }
}

@PreviewLightDark
@Composable
internal fun DicomViewerErrorUserStateLoadingPreview() {
  MgoTheme {
    DicomViewerErrorState(modifier = Modifier.padding(16.dp), error = RemoteError.USER, loading = true, onClickRetry = {})
  }
}

@PreviewLightDark
@Composable
internal fun DicomViewerErrorServerStatePreview() {
  MgoTheme {
    DicomViewerErrorState(modifier = Modifier.padding(16.dp), error = RemoteError.SERVER, loading = false, onClickRetry = {})
  }
}
