package nl.rijksoverheid.mgo.robots

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import nl.rijksoverheid.mgo.feature.dashboard.bottombar.BottomBarItem
import nl.rijksoverheid.mgo.feature.dashboard.bottombar.DashboardBottomBarScreenTestTag

class DashboardBottomBarScreenRobot(
  private val composeTestRule: ComposeTestRule,
) {
  fun assertIsDisplayed(): DashboardBottomBarScreenRobot {
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag(DashboardBottomBarScreenTestTag.SCREEN)
      .assertIsDisplayed()
    return this
  }

  fun selectMedicalRecordTab(): DashboardBottomBarScreenRobot {
    composeTestRule
      .onNodeWithTag(BottomBarItem.MEDICAL_RECORD.testTag)
      .performClick()
    return this
  }

  fun selectProfileTab(): DashboardBottomBarScreenRobot {
    composeTestRule
      .onNodeWithTag(BottomBarItem.PROFILE.testTag)
      .performClick()
    return this
  }

  fun gotoMedicalRecordScreen(): MedicalRecordScreenRobot = MedicalRecordScreenRobot(composeTestRule)

  fun gotoProfileScreen(): ProfileScreenRobot = ProfileScreenRobot(composeTestRule)
}
