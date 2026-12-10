package nl.rijksoverheid.mgo.feature.dashboard.bottombar

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class DashboardBottomBarScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val organizationRepository = createOrganizationRepositoryForJvm()

  @Before
  fun setup() {
    organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
  }

  @Test
  fun testOrganizationRemoved() =
    runTest {
      val viewModel =
        DashboardBottomBarScreenViewModel(
          organizationRepository = organizationRepository,
          ioDispatcher = mainDispatcherRule.testDispatcher,
        )

      viewModel.organizationRemoved.test {
        organizationRepository.delete(TEST_MGO_ORGANIZATION.id)

        // Then: The name of the removed organization is emitted
        assertEquals(TEST_MGO_ORGANIZATION.name, awaitItem())
      }
    }

  @Test
  fun testOrganizationRemovedEmitsTheNameOfTheRemovedOrganization() =
    runTest {
      // Given: Two saved organizations
      val otherOrganization = TEST_MGO_ORGANIZATION.copy(id = "2", name = "Apotheek Paddepoel")
      organizationRepository.addAndSave(otherOrganization)
      val viewModel =
        DashboardBottomBarScreenViewModel(
          organizationRepository = organizationRepository,
          ioDispatcher = mainDispatcherRule.testDispatcher,
        )

      viewModel.organizationRemoved.test {
        // When: Removing one of them
        organizationRepository.delete(otherOrganization.id)

        // Then: The name of that organization is emitted
        assertEquals("Apotheek Paddepoel", awaitItem())
      }
    }

  @Test
  fun testAddingAnOrganizationDoesNotEmit() =
    runTest {
      val viewModel =
        DashboardBottomBarScreenViewModel(
          organizationRepository = organizationRepository,
          ioDispatcher = mainDispatcherRule.testDispatcher,
        )

      viewModel.organizationRemoved.test {
        // When: Adding an organization
        organizationRepository.addAndSave(TEST_MGO_ORGANIZATION.copy(id = "2", name = "Apotheek Paddepoel"))

        // Then: Nothing is emitted
        expectNoEvents()
      }
    }
}
