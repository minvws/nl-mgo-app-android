package nl.rijksoverheid.mgo.feature.digid

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.util.Consumer
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import kotlinx.coroutines.flow.collectLatest
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.util.launchBrowser
import nl.rijksoverheid.mgo.component.mgo.R as ComponentR
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun DigidLoginScreen(
  onNavigateBack: (() -> Unit)?,
  onFinishedLogin: () -> Unit,
) {
  val activity = LocalActivity.current as FragmentActivity
  val viewModel: DigidLoginScreenViewModel = hiltViewModel()
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()

  var showLoginFailedDialog by remember { mutableStateOf(false) }
  if (showLoginFailedDialog) {
    MgoAlertDialog(
      heading = stringResource(CopyR.string.login_failed_dialog_heading),
      subHeading = stringResource(CopyR.string.login_failed_dialog_subheading),
      positiveButtonText = stringResource(CopyR.string.common_ok),
      positiveButtonTextColor = MaterialTheme.colorScheme.ActionsGhostText(),
      onClickPositiveButton = {
        showLoginFailedDialog = false
      },
      onDismissRequest = {
        showLoginFailedDialog = false
      },
    )
  }

  DisposableEffect(Unit) {
    val listener =
      Consumer<Intent> { intent ->
        viewModel.handleCallback(intent.dataString)
      }
    activity.addOnNewIntentListener(listener)
    onDispose { activity.removeOnNewIntentListener(listener) }
  }

  LaunchedEffect(Unit) {
    viewModel.navigateToUrl.collectLatest { url ->
      activity.launchBrowser(url)
    }
  }

  LaunchedEffect(Unit) {
    viewModel.loginFailed.collectLatest {
      showLoginFailedDialog = true
    }
  }

  LaunchedEffect(Unit) {
    viewModel.loginFinished.collectLatest {
      onFinishedLogin()
    }
  }

  DigidLoginScreenContent(
    viewState = viewState,
    onNavigateBack = onNavigateBack,
    onLoginClicked = {
      viewModel.login()
    },
  )
}

@Composable
private fun DigidLoginScreenContent(
  viewState: DigidLoginScreenViewState,
  onNavigateBack: (() -> Unit)?,
  onLoginClicked: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(scrollState.canScrollForward, scrollState.canScrollBackward)
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.login_heading),
        onNavigateBack = onNavigateBack,
        scrollBehavior = scrollBehavior,
      )
    },
    contentWindowInsets = WindowInsets.statusBars,
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        MgoAutoScrollColumn(
          modifier =
            Modifier
              .weight(1f),
          scrollState = scrollState,
        ) {
          Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = stringResource(id = CopyR.string.login_subheading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
          )

          Spacer(modifier = Modifier.weight(1f))

          Box(modifier = Modifier.fillMaxSize().padding(top = 16.dp), contentAlignment = Alignment.Center) {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(MgoR.raw.illustration_login))
            val progress by animateLottieCompositionAsState(
              composition = composition,
              iterations = LottieConstants.IterateForever,
            )
            if (composition != null && !LocalInspectionMode.current) {
              LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.width(400.dp),
              )
            } else {
              Image(
                modifier = Modifier.width(400.dp),
                painter = painterResource(id = MgoR.drawable.illustration_login),
                contentDescription = null,
              )
            }
          }
        }

        MgoBottomButtons(
          primaryButton =
            MgoBottomButton(
              text = stringResource(id = CopyR.string.login_digid),
              onClick = onLoginClicked,
              isLoading = viewState.loading,
              icon = ComponentR.drawable.ic_digid,
              // The DigiD logo has its own colors
              tintIcon = false,
              theme = MgoButtonTheme.SOLID,
            ),
          isElevated = scrollState.canScrollForward,
        )
      }
    },
  )
}

@PreviewLightDark
@Composable
internal fun DigidLoginScreenPreview() {
  MgoTheme {
    DigidLoginScreenContent(
      viewState = DigidLoginScreenViewState(false),
      onLoginClicked = {},
      onNavigateBack = {},
    )
  }
}
