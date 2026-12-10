package nl.rijksoverheid.mgo.feature.profile.home

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

internal class ProfileScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val environmentRepository = mockk<EnvironmentRepository>()
  private val organizationRepository: OrganizationRepository = createOrganizationRepositoryForJvm()

  @Test
  fun testInitialViewStateHasNoAmountYet() {
    // Given: Environment is set to tst
    every { environmentRepository.getEnvironment() } answers { Environment.Tst(1, "1") }

    // When: Creating the view model
    val viewModel = createViewModel()

    // Then: The amount is not known before the saved organizations are observed
    assertNull(viewModel.viewState.value.amountOfOrganizations)
    assertEquals(true, viewModel.viewState.value.showAdvancedScreen)
  }

  @Test
  fun testViewStateShowsAdvancedScreenOnTst() =
    runTest {
      // Given: Environment is set to tst
      every { environmentRepository.getEnvironment() } answers { Environment.Tst(1, "1") }
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: Show advanced screen is true
        assertEquals(true, awaitLoadedItem().showAdvancedScreen)
      }
    }

  @Test
  fun testViewStateHidesAdvancedScreenOutsideTst() =
    runTest {
      // Given: Environment is set to acc
      every { environmentRepository.getEnvironment() } answers { Environment.Acc(1, "1") }
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: Show advanced screen is false
        assertEquals(false, awaitLoadedItem().showAdvancedScreen)
      }
    }

  @Test
  fun testViewStateFollowsTheAmountOfSavedOrganizations() =
    runTest {
      // Given: No saved organizations
      every { environmentRepository.getEnvironment() } answers { Environment.Tst(1, "1") }
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: The amount is zero
        assertEquals(0, awaitLoadedItem().amountOfOrganizations)

        // When: Saving an organization
        organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)

        // Then: The amount is updated
        assertEquals(1, awaitItem().amountOfOrganizations)
      }
    }

  private suspend fun ReceiveTurbine<ProfileScreenViewState>.awaitLoadedItem(): ProfileScreenViewState {
    var item = awaitItem()
    while (item.amountOfOrganizations == null) {
      item = awaitItem()
    }
    return item
  }

  private fun createViewModel() =
    ProfileScreenViewModel(
      organizationRepository = organizationRepository,
      environmentRepository = environmentRepository,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )
}
