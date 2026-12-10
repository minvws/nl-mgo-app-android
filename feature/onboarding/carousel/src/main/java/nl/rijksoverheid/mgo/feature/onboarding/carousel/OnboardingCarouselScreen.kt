package nl.rijksoverheid.mgo.feature.onboarding.carousel

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.mgo.MgoAutoScrollColumn
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButton
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtons
import nl.rijksoverheid.mgo.component.mgo.MgoButton
import nl.rijksoverheid.mgo.component.mgo.MgoButtonTheme
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.theme.BackgroundsTertiary
import nl.rijksoverheid.mgo.component.theme.CategoriesRijkslint
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.util.accessibilityAnnounce
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object OnboardingCarouselScreenTestTag {
  const val SCREEN = "OnboardingCarouselScreen"
  const val SKIP_BUTTON = "OnboardingCarouselScreenSkipButton"
}

private val onboardingCarouselTransitionSpec: AnimationSpec<Float> =
  tween(durationMillis = 100, easing = FastOutSlowInEasing)

/**
 * Onboarding carousel that can be navigated by swiping, or with the next and back buttons.
 *
 * @param onNavigateBack Called when the back button is pressed on the first page.
 * @param onFinished Called when the last next button or skip is pressed.
 */
@Composable
fun OnboardingCarouselScreen(
  onNavigateBack: () -> Unit,
  onFinished: () -> Unit,
) {
  OnboardingCarouselScreenContent(
    onNavigateBack = onNavigateBack,
    onFinished = onFinished,
  )
}

@Composable
internal fun OnboardingCarouselScreenContent(
  onNavigateBack: () -> Unit,
  onFinished: () -> Unit,
  initialPage: Int = 0,
) {
  val pages = onboardingCarouselPages
  val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
  val scrollStates = pages.map { rememberScrollState() }
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val inspectionMode = LocalInspectionMode.current
  val voiceover =
    stringResource(
      CopyR.string.onboarding_carousel_voiceover,
      pagerState.settledPage + 1,
      pages.size,
    )

  LaunchedEffect(pagerState.settledPage) {
    if (!inspectionMode) {
      context.accessibilityAnnounce(voiceover)
    }
  }

  Scaffold(
    modifier = Modifier.testTag(OnboardingCarouselScreenTestTag.SCREEN),
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      MgoTopAppBar(
        title = "",
        onNavigateBack = {
          if (pagerState.currentPage == 0) {
            onNavigateBack()
          } else {
            coroutineScope.launch {
              pagerState.animateScrollToPage(
                pagerState.currentPage - 1,
                animationSpec = onboardingCarouselTransitionSpec,
              )
            }
          }
        },
        actions = {
          if (pagerState.currentPage != pages.lastIndex) {
            MgoButton(
              modifier = Modifier.testTag(OnboardingCarouselScreenTestTag.SKIP_BUTTON),
              buttonText = stringResource(CopyR.string.onboarding_skip),
              onClick = onFinished,
              buttonTheme = MgoButtonTheme.GHOST,
            )
          }
        },
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        OnboardingCarouselProgress(
          pageCount = pages.size,
          currentPage = pagerState.currentPage,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        HorizontalPager(
          modifier = Modifier.weight(1f),
          state = pagerState,
        ) { page ->
          OnboardingCarouselPageContent(
            page = pages[page],
            scrollState = scrollStates[page],
          )
        }

        MgoBottomButtons(
          primaryButton =
            MgoBottomButton(
              text = stringResource(CopyR.string.common_next),
              onClick = {
                if (pagerState.currentPage == pages.lastIndex) {
                  onFinished()
                } else {
                  coroutineScope.launch {
                    pagerState.animateScrollToPage(
                      pagerState.currentPage + 1,
                      animationSpec = onboardingCarouselTransitionSpec,
                    )
                  }
                }
              },
              theme = MgoButtonTheme.SOLID,
            ),
          isElevated = scrollStates[pagerState.currentPage].canScrollForward,
        )
      }
    },
  )
}

@Composable
private fun OnboardingCarouselProgress(
  pageCount: Int,
  currentPage: Int,
  modifier: Modifier = Modifier,
) {
  var trackedPage by remember { mutableIntStateOf(currentPage) }
  var goingBack by remember { mutableStateOf(false) }
  if (trackedPage != currentPage) {
    goingBack = currentPage < trackedPage
    trackedPage = currentPage
  }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(pageCount) { index ->
      OnboardingCarouselProgressStep(
        isCurrent = index <= currentPage,
        fillFromEnd = goingBack,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun OnboardingCarouselProgressStep(
  isCurrent: Boolean,
  fillFromEnd: Boolean,
  modifier: Modifier = Modifier,
) {
  val fill by animateFloatAsState(
    targetValue = if (isCurrent) 1f else 0f,
    animationSpec = onboardingCarouselTransitionSpec,
    label = "onboardingCarouselProgressFill",
  )
  val rijkslint = MaterialTheme.colorScheme.CategoriesRijkslint()
  val tertiary = MaterialTheme.colorScheme.BackgroundsTertiary()

  Box(
    modifier =
      modifier
        .height(6.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (isCurrent) tertiary else rijkslint),
    contentAlignment = if (fillFromEnd) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    val overlayWidth = if (isCurrent) fill else 1f - fill
    if (overlayWidth > 0f) {
      Box(
        modifier =
          Modifier
            .fillMaxHeight()
            .fillMaxWidth(overlayWidth)
            .background(if (isCurrent) rijkslint else tertiary),
      )
    }
  }
}

@Composable
private fun OnboardingCarouselPageContent(
  page: OnboardingCarouselPage,
  scrollState: ScrollState,
) {
  MgoAutoScrollColumn(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    scrollState = scrollState,
  ) {
    Image(
      modifier =
        Modifier
          .padding(top = 32.dp, start = 32.dp, end = 32.dp)
          .width(350.dp),
      painter = painterResource(id = page.illustrationRes),
      contentDescription = null,
    )
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, top = 48.dp, end = 16.dp, bottom = 16.dp),
    ) {
      Text(
        text = stringResource(page.headingRes),
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.LabelsPrimary(),
      )
      Text(
        modifier = Modifier.padding(top = 8.dp),
        text = stringResource(page.subheadingRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsSecondary(),
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun OnboardingCarouselScreenPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      OnboardingCarouselScreenContent(
        onNavigateBack = {},
        onFinished = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun OnboardingCarouselScreenPage2Preview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      OnboardingCarouselScreenContent(
        onNavigateBack = {},
        onFinished = {},
        initialPage = 1,
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun OnboardingCarouselScreenPage3Preview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      OnboardingCarouselScreenContent(
        onNavigateBack = {},
        onFinished = {},
        initialPage = 2,
      )
    }
  }
}
