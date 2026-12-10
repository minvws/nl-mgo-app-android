package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.link

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicator
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicatorType
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.StatesCritical
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.R
import java.io.File
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
internal fun UiSchemaRowLink(
  row: UISchemaRow.Link,
  organization: MgoOrganization,
  dataServiceId: String,
  onShowPdf: (file: File) -> Unit,
  modifier: Modifier = Modifier,
) {
  when (row) {
    is UISchemaRow.Link.NotDownloaded.Idle -> {
      if (LocalInspectionMode.current) {
        UiSchemaRowLinkContent(
          row = row,
          onDownload = {},
          onShowPdf = onShowPdf,
          modifier = modifier,
        )
      } else {
        val viewModel =
          hiltViewModel<UiSchemaRowLinkViewModel, UiSchemaRowLinkViewModel.Factory>(
            creationCallback = { factory ->
              factory.create(
                organization = organization,
                dataServiceId = dataServiceId,
                initialRow = row,
              )
            },
            key = row.url,
          )
        val rowState by viewModel.row.collectAsStateWithLifecycle()
        UiSchemaRowLinkContent(
          row = rowState,
          onDownload = { viewModel.download() },
          onShowPdf = onShowPdf,
          modifier = modifier,
        )
      }
    }

    else -> {
      UiSchemaRowLinkContent(
        row = row,
        onDownload = {},
        onShowPdf = onShowPdf,
        modifier = modifier,
      )
    }
  }
}

@Composable
internal fun UiSchemaRowLinkContent(
  row: UISchemaRow.Link,
  onDownload: () -> Unit,
  onShowPdf: (file: File) -> Unit,
  modifier: Modifier = Modifier,
) {
  LaunchedEffect(row) {
    if (row is UISchemaRow.Link.Downloaded) {
      onShowPdf(row.file)
    }
  }

  AnimatedContent(
    targetState = row,
    transitionSpec = {
      fadeIn() togetherWith fadeOut()
    },
    label = "UiSchemaRowLink",
    modifier = modifier,
  ) { animatedRow ->
    when (animatedRow) {
      is UISchemaRow.Link.NotDownloaded.Idle -> {
        UiSchemaRowLink(row = animatedRow, loading = false, modifier = Modifier.clickable { onDownload() })
      }

      is UISchemaRow.Link.Loading -> {
        UiSchemaRowLink(row = animatedRow, loading = true)
      }

      is UISchemaRow.Link.Downloaded -> {
        UiSchemaRowLink(
          row = animatedRow,
          loading = false,
          modifier =
            Modifier.clickable {
              onShowPdf(animatedRow.file)
            },
        )
      }

      is UISchemaRow.Link.NotDownloaded.Error -> {
        UiSchemaRowLinkError(
          icon = R.drawable.ic_error,
          iconTint = MaterialTheme.colorScheme.StatesCritical(),
          heading = CopyR.string.hc_documents_error,
          onTryAgain = onDownload,
        )
      }
    }
  }
}

@Composable
private fun UiSchemaRowLink(
  row: UISchemaRow.Link,
  loading: Boolean,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      modifier =
        Modifier
          .weight(1f)
          .padding(end = 8.dp),
      color = MaterialTheme.colorScheme.ActionsGhostText(),
      text = row.value,
      style = MaterialTheme.typography.bodyMedium,
    )

    if (loading) {
      MgoProgressIndicator(type = MgoProgressIndicatorType.SMALL)
    } else {
      Icon(
        painter = painterResource(R.drawable.ic_attachment),
        tint = MaterialTheme.colorScheme.ActionsGhostText(),
        contentDescription = null,
      )
    }
  }
}

@Composable
private fun UiSchemaRowLinkError(
  @DrawableRes icon: Int,
  iconTint: Color,
  @StringRes heading: Int,
  onTryAgain: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(painter = painterResource(icon), tint = iconTint, contentDescription = null)
    Text(
      modifier = Modifier.padding(top = 8.dp),
      text = stringResource(heading),
      textAlign = TextAlign.Center,
      style = MaterialTheme.typography.bodyMedium,
    )
    if (onTryAgain != null) {
      TextButton(onClick = onTryAgain) {
        Text(
          text = stringResource(CopyR.string.common_try_again),
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.ActionsGhostText(),
        )
      }
    }
  }
}

@PreviewLightDark
@Composable
internal fun UiSchemaRowLinkIdlePreview() {
  MgoTheme {
    UiSchemaRowLink(
      row = UISchemaRow.Link.NotDownloaded.Idle(heading = "Heading", value = "Value", url = "https://www.google.com"),
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "51",
      onShowPdf = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun UiSchemaRowLinkLoadingPreview() {
  MgoTheme {
    UiSchemaRowLink(
      row = UISchemaRow.Link.Loading(heading = "Heading", value = "Value"),
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "51",
      onShowPdf = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun UiSchemaRowLinkDownloadedPreview() {
  MgoTheme {
    UiSchemaRowLink(
      row = UISchemaRow.Link.Downloaded(heading = "Heading", value = "Value", file = File("")),
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "51",
      onShowPdf = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun UiSchemaRowLinkErrorPreview() {
  MgoTheme {
    UiSchemaRowLink(
      row = UISchemaRow.Link.NotDownloaded.Error(heading = "Heading", value = "Value", url = "https://www.google.com"),
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "51",
      onShowPdf = {},
    )
  }
}
