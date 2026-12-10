package nl.rijksoverheid.mgo.component.vad

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.MgoBottomSheet
import nl.rijksoverheid.mgo.component.mgo.MgoButton
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.util.accessibilityAnnounce
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun VadRefreshSessionBottomSheet(viewModel: VadRefreshSessionBottomSheetViewModel = hiltViewModel()) {
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()
  var showSheet by remember { mutableStateOf(false) }
  val sheetState =
    rememberBottomSheetState(
      initialValue = SheetValue.Hidden,
      enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

  LaunchedEffect(viewState.visible) {
    if (viewState.visible) {
      val animateOpen = showSheet
      showSheet = true
      if (animateOpen) {
        sheetState.show()
      }
    } else if (showSheet) {
      if (sheetState.hasExpandedState) {
        sheetState.hide()
      }
      showSheet = false
      viewModel.onSheetHidden()
    }
  }

  val expiresAt = viewState.expiresAt
  if (showSheet && expiresAt != null) {
    val remaining = rememberRemaining(expiresAt = expiresAt, total = viewState.total)
    MgoBottomSheet(
      sheetState = sheetState,
      onDismissRequest = {},
      dragHandle = null,
      wrapContentHeight = true,
      dismissible = false,
    ) {
      VadRefreshSessionBottomSheetContent(
        refreshLoading = viewState.refreshLoading,
        remaining = { remaining.value },
        total = viewState.total,
        onStayLoggedIn = viewModel::stayLoggedIn,
        onLogOut = viewModel::logOut,
        announce = true,
      )
    }
  }

  if (viewState.showError) {
    MgoAlertDialog(
      onDismissRequest = viewModel::logOut,
      positiveButtonText = stringResource(CopyR.string.common_ok),
      onClickPositiveButton = viewModel::logOut,
      positiveButtonTextColor = MaterialTheme.colorScheme.ActionsGhostText(),
      heading = stringResource(CopyR.string.sheet_timeout_alert_heading),
      subHeading = stringResource(CopyR.string.sheet_timeout_alert_subheading),
    )
  }
}

@Composable
private fun VadRefreshSessionBottomSheetContent(
  refreshLoading: Boolean,
  remaining: () -> Duration,
  total: Duration,
  onStayLoggedIn: () -> Unit,
  onLogOut: () -> Unit,
  announce: Boolean = false,
) {
  val minute = stringResource(CopyR.string.common_minute)
  val seconds = stringResource(CopyR.string.common_seconds)
  // The remaining time changes every frame, but the label only changes a few times, so only recompose on those changes
  val durationLabel by remember(remaining, minute, seconds) {
    derivedStateOf { timeoutDurationLabel(remaining(), minute, seconds) }
  }
  val subheading = stringResource(CopyR.string.sheet_timeout_subheading, durationLabel)
  if (announce) {
    AnnounceSubheading(subheading, durationLabel)
  }
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(top = 32.dp, bottom = 16.dp)
        .padding(horizontal = 16.dp),
  ) {
    VadRefreshSessionStopwatchIcon(
      modifier = Modifier.align(Alignment.CenterHorizontally),
      progress = { remaining().remainingFraction(total) },
    )
    Text(
      modifier = Modifier.padding(top = 24.dp),
      text = stringResource(CopyR.string.sheet_timeout_heading),
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.LabelsPrimary(),
    )
    Text(
      modifier = Modifier.padding(top = 8.dp),
      text = subheading,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
    )
    MgoButton(
      modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
      buttonText = stringResource(CopyR.string.sheet_timeout_renew),
      onClick = onStayLoggedIn,
      isLoading = refreshLoading,
    )
    MgoButton(
      modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      buttonText = stringResource(CopyR.string.sheet_timeout_logout),
      onClick = onLogOut,
      buttonTheme = MgoButtonTheme.GHOST,
    )
  }
}

@Composable
private fun AnnounceSubheading(
  subheading: String,
  durationLabel: String,
) {
  val context = LocalContext.current
  LaunchedEffect(durationLabel) {
    delay(300.milliseconds)
    context.accessibilityAnnounce(subheading)
  }
}

@Composable
private fun VadRefreshSessionStopwatchIcon(
  progress: () -> Float,
  modifier: Modifier = Modifier,
) {
  VadRefreshSessionStopwatch(
    progress = progress,
    modifier = modifier.size(width = 96.dp, height = 108.dp),
  )
}

@Composable
private fun rememberRemaining(
  expiresAt: Duration,
  total: Duration,
): State<Duration> {
  val remaining =
    remember(expiresAt, total) {
      mutableStateOf(remainingUntil(expiresAt, System.currentTimeMillis().milliseconds, total))
    }
  LaunchedEffect(expiresAt, total) {
    while (remaining.value > Duration.ZERO) {
      withFrameMillis { }
      remaining.value = remainingUntil(expiresAt, System.currentTimeMillis().milliseconds, total)
    }
  }
  return remaining
}

private fun timeoutDurationLabel(
  remaining: Duration,
  minute: String,
  seconds: String,
): String =
  when {
    remaining > 40.seconds -> "1 $minute"
    remaining > 20.seconds -> "40 $seconds"
    else -> "20 $seconds"
  }

private fun Duration.remainingFraction(total: Duration): Float {
  val totalMillis = total.inWholeMilliseconds.toFloat()
  if (totalMillis == 0f) return 0f
  return (inWholeMilliseconds.toFloat() / totalMillis).coerceIn(0f, 1f)
}

@PreviewLightDark
@Composable
internal fun VadRefreshSessionBottomSheetContentPreview() {
  MgoTheme {
    VadRefreshSessionBottomSheetContent(
      refreshLoading = false,
      remaining = { 18.seconds },
      total = 1.minutes,
      onStayLoggedIn = {},
      onLogOut = {},
    )
  }
}
