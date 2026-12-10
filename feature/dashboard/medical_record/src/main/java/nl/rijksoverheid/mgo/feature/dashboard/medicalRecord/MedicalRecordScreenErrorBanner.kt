package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.error.ErrorBanner
import nl.rijksoverheid.mgo.component.error.ErrorBannerLoading
import nl.rijksoverheid.mgo.component.error.ErrorBannerState
import nl.rijksoverheid.mgo.component.theme.MgoTheme

@Composable
fun MedicalRecordScreenErrorBanner(
  banner: ErrorBannerState?,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  when (banner) {
    null -> {}

    ErrorBannerState.Loading -> {
      ErrorBannerLoading(
        modifier = modifier,
      )
    }

    is ErrorBannerState.Error.ServerError -> {
      ErrorBanner(
        modifier = modifier,
        state =
          ErrorBannerState.Error
            .ServerError(banner.partial),
        onClickRetry = onRetry,
      )
    }

    is ErrorBannerState.Error.UserError -> {
      ErrorBanner(
        modifier = modifier,
        state =
          ErrorBannerState.Error
            .UserError(banner.partial),
        onClickRetry = onRetry,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenErrorBannerLoadingPreview() {
  MgoTheme {
    MedicalRecordScreenErrorBanner(modifier = Modifier.padding(16.dp), banner = ErrorBannerState.Loading, onRetry = {})
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenErrorBannerServerErrorPreview() {
  MgoTheme {
    MedicalRecordScreenErrorBanner(modifier = Modifier.padding(16.dp), banner = ErrorBannerState.Error.ServerError(false), onRetry = {})
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenErrorBannerUserErrorPreview() {
  MgoTheme {
    MedicalRecordScreenErrorBanner(modifier = Modifier.padding(16.dp), banner = ErrorBannerState.Error.UserError(false), onRetry = {})
  }
}
