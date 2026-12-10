package nl.rijksoverheid.mgo.feature.onboarding.carousel

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@RunWith(RobolectricTestRunner::class)
internal class OnboardingCarouselScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule()

  private val context = ApplicationProvider.getApplicationContext<Context>()
  private var navigateBackCount = 0
  private var finishedCount = 0

  @Test
  fun testSwipingNavigatesBetweenPages() {
    // Given: The first page is shown
    setContent()
    assertHeadingDisplayed(CopyR.string.onboarding_heading_1)

    // When: Swiping to the left
    swipeLeft()

    // Then: The second page is shown
    assertHeadingDisplayed(CopyR.string.onboarding_heading_2)

    // When: Swiping to the right
    swipeRight()

    // Then: The first page is shown again
    assertHeadingDisplayed(CopyR.string.onboarding_heading_1)
  }

  @Test
  fun testButtonsNavigateBetweenPages() {
    // Given: The first page is shown
    setContent()

    // When: Pressing the next button
    clickNext()

    // Then: The second page is shown
    assertHeadingDisplayed(CopyR.string.onboarding_heading_2)

    // When: Pressing the back button
    clickBack()

    // Then: The first page is shown again, without leaving the carousel
    assertHeadingDisplayed(CopyR.string.onboarding_heading_1)
    assertEquals(0, navigateBackCount)

    // When: Pressing the back button on the first page
    clickBack()

    // Then: The carousel is left
    assertEquals(1, navigateBackCount)
  }

  @Test
  fun testNextButtonFinishesOnLastPage() {
    // Given: The last page is shown
    setContent(initialPage = onboardingCarouselPages.lastIndex)

    // When: Pressing the next button
    clickNext()

    // Then: The carousel is finished
    assertEquals(1, finishedCount)
  }

  @Test
  fun testSkipButtonIsHiddenOnLastPage() {
    // Given: The second page is shown
    setContent(initialPage = 1)

    // Then: The skip button is shown
    skipButton().assertIsDisplayed()

    // When: Swiping to the last page
    swipeLeft()

    // Then: The skip button is hidden
    assertHeadingDisplayed(CopyR.string.onboarding_heading_3)
    skipButton().assertDoesNotExist()

    // When: Swiping back
    swipeRight()

    // Then: The skip button is shown again
    skipButton().assertIsDisplayed()
  }

  @Test
  fun testSkipButtonFinishes() {
    // Given: The first page is shown
    setContent()

    // When: Pressing the skip button
    skipButton().performClick()

    // Then: The carousel is finished
    assertEquals(1, finishedCount)
  }

  private fun setContent(initialPage: Int = 0) {
    composeTestRule.setContent {
      MgoTheme {
        OnboardingCarouselScreenContent(
          onNavigateBack = { navigateBackCount++ },
          onFinished = { finishedCount++ },
          initialPage = initialPage,
        )
      }
    }
  }

  private fun swipeLeft() {
    screen().performTouchInput { swipeLeft() }
    composeTestRule.waitForIdle()
  }

  private fun swipeRight() {
    screen().performTouchInput { swipeRight() }
    composeTestRule.waitForIdle()
  }

  private fun clickNext() {
    composeTestRule.onNodeWithText(context.getString(CopyR.string.common_next)).performClick()
    composeTestRule.waitForIdle()
  }

  private fun clickBack() {
    composeTestRule.onNodeWithContentDescription(context.getString(CopyR.string.common_previous)).performClick()
    composeTestRule.waitForIdle()
  }

  private fun assertHeadingDisplayed(headingRes: Int) {
    composeTestRule.onNodeWithText(context.getString(headingRes)).assertIsDisplayed()
  }

  private fun screen() = composeTestRule.onNodeWithTag(OnboardingCarouselScreenTestTag.SCREEN)

  private fun skipButton() = composeTestRule.onNodeWithTag(OnboardingCarouselScreenTestTag.SKIP_BUTTON)
}
