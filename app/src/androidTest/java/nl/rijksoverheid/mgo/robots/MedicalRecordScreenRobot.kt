package nl.rijksoverheid.mgo.robots

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import nl.rijksoverheid.mgo.component.mgo.MgoBottomButtonsTestTag
import nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.MedicalRecordScreenTestTag

class MedicalRecordScreenRobot(
  private val composeTestRule: ComposeTestRule,
) {
  fun clickAddOrganizationButton(): MedicalRecordScreenRobot {
    composeTestRule
      .onNodeWithTag(MgoBottomButtonsTestTag.PRIMARY_BUTTON)
      .performClick()
    return this
  }

  fun clickCategory(name: String): MedicalRecordScreenRobot {
    composeTestRule.onNodeWithTag(MedicalRecordScreenTestTag.LIST).performScrollToNode(hasText(name))
    composeTestRule
      .onNodeWithText(name)
      .performClick()
    return this
  }

  fun gotoManualLocalisationScreen(): ManualLocalisationScreenRobot = ManualLocalisationScreenRobot(composeTestRule)

  fun gotoHealthCategoryScreen(): HealthCategoryScreenRobot = HealthCategoryScreenRobot(composeTestRule)
}
