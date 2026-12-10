package nl.rijksoverheid.mgo.robots

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialogTestTag
import nl.rijksoverheid.mgo.feature.profile.home.ProfileScreenTestTag

class ProfileScreenRobot(
  private val composeTestRule: ComposeTestRule,
) {
  fun clickResetAppButton(): ProfileScreenRobot {
    composeTestRule
      .onNodeWithTag(ProfileScreenTestTag.LIST)
      .performScrollToNode(hasTestTag(ProfileScreenTestTag.RESET_APP_BUTTON))
    composeTestRule.onNodeWithTag(ProfileScreenTestTag.RESET_APP_BUTTON).performClick()
    return this
  }

  fun clickResetAppDialogButton(): ProfileScreenRobot {
    composeTestRule.onNodeWithTag(MgoAlertDialogTestTag.CONFIRM_BUTTON).performClick()
    return this
  }

  fun gotoIntroductionScreen(): IntroductionScreenRobot = IntroductionScreenRobot(composeTestRule)
}
