package nl.rijksoverheid.mgo

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.launchActivity
import nl.rijksoverheid.mgo.robots.DashboardBottomBarScreenRobot
import nl.rijksoverheid.mgo.rules.SetupAppRule
import org.junit.Rule
import org.junit.Test

/**
 * This test goes through the flow of adding data from a certain gegevensdienst (BGZ, GP, etc.).
 * After adding, it validates that a certain category is filled with data that we expect.
 * For example, when adding data from the vaccination gegevensdienst, we except the vaccination category to hold data.
 */
class AddOrganizationTest {
  @get:Rule
  val setupAppRule =
    SetupAppRule(
      skipOnboarding = true,
      digidAuthenticated = true,
      skipDigidLogin = true,
    )

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun testBgz() {
    launchActivity<MainActivity>().use {
      DashboardBottomBarScreenRobot(composeTestRule)
        .selectMedicalRecordTab()
        .gotoMedicalRecordScreen()
        .clickAddOrganizationButton()
        .gotoManualLocalisationScreen()
        .setSearchInput("testtest")
        .addOrganization("Mocky hospital (all dataservices)")
        .gotoMedicalRecordScreen()
        .clickCategory("Uitslagen")
        .gotoHealthCategoryScreen()
        .assertCardsExists()
    }
  }

  @Test
  fun testGp() {
    launchActivity<MainActivity>().use {
      DashboardBottomBarScreenRobot(composeTestRule)
        .selectMedicalRecordTab()
        .gotoMedicalRecordScreen()
        .clickAddOrganizationButton()
        .gotoManualLocalisationScreen()
        .setSearchInput("testtest")
        .addOrganization("Mocky hospital (all dataservices)")
        .gotoMedicalRecordScreen()
        .clickCategory("Uitslagen")
        .gotoHealthCategoryScreen()
        .assertCardsExists()
    }
  }

  @Test
  fun testDoc() {
    launchActivity<MainActivity>().use {
      DashboardBottomBarScreenRobot(composeTestRule)
        .selectMedicalRecordTab()
        .gotoMedicalRecordScreen()
        .clickAddOrganizationButton()
        .gotoManualLocalisationScreen()
        .setSearchInput("testtest")
        .addOrganization("Mocky hospital (all dataservices)")
        .gotoMedicalRecordScreen()
        .clickCategory("Documenten")
        .gotoHealthCategoryScreen()
        .assertCardsExists()
    }
  }

  @Test
  fun testVaccinations() {
    launchActivity<MainActivity>().use {
      DashboardBottomBarScreenRobot(composeTestRule)
        .selectMedicalRecordTab()
        .gotoMedicalRecordScreen()
        .clickAddOrganizationButton()
        .gotoManualLocalisationScreen()
        .setSearchInput("testtest")
        .addOrganization("Mocky hospital (all dataservices)")
        .gotoMedicalRecordScreen()
        .clickCategory("Vaccinaties")
        .gotoHealthCategoryScreen()
        .assertCardsExists()
    }
  }
}
