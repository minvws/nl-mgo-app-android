package nl.rijksoverheid.mgo.feature.onboarding.introduction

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object IntroductionScreenTestTag {
  const val SCREEN = "IntroductionScreen"
  const val ADVANCED_SETTINGS_BUTTON = "IntroductionScreenAdvancedSettingsButton"
}

/**
 * Composable that shows a screen that introduces the app.
 *
 * @param onNavigateToProposition Called when requested to navigate to the proposition screen.
 * @param onNavigateToAdvancedSettings Called when requested to navigate to the advanced settings screen.
 */
@Composable
fun IntroductionScreen(
  onNavigateToProposition: () -> Unit,
  onNavigateToAdvancedSettings: () -> Unit,
) {
  val scrollState = rememberScrollState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(scrollState.canScrollForward, scrollState.canScrollBackward)
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).testTag(IntroductionScreenTestTag.SCREEN),
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.introduction_heading),
        scrollBehavior = scrollBehavior,
        actions = {
          IconButton(
            modifier = Modifier.testTag(IntroductionScreenTestTag.ADVANCED_SETTINGS_BUTTON),
            onClick = onNavigateToAdvancedSettings,
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = stringResource(CopyR.string.settings_advanced_heading),
              tint = MaterialTheme.colorScheme.LabelsPrimary(),
            )
          }
        },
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
            modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp),
            text = stringResource(id = CopyR.string.introduction_subheading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
          )

          Spacer(modifier = Modifier.weight(1f))

          Box(modifier = Modifier.fillMaxSize().padding(top = 16.dp), contentAlignment = Alignment.Center) {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(MgoR.raw.illustration_introduction))
            val progress by animateLottieCompositionAsState(
              composition = composition,
              iterations = LottieConstants.IterateForever,
            )
            if (composition != null) {
              LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.width(400.dp),
              )
            } else {
              Image(
                modifier = Modifier.width(400.dp),
                painter = painterResource(id = MgoR.drawable.illustration_introduction),
                contentDescription = null,
              )
            }
          }
        }

        MgoBottomButtons(
          primaryButton =
            MgoBottomButton(
              text = stringResource(id = CopyR.string.common_next),
              onClick = onNavigateToProposition,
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
internal fun IntroductionScreenPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      IntroductionScreen(
        onNavigateToProposition = {},
        onNavigateToAdvancedSettings = {},
      )
    }
  }
}
