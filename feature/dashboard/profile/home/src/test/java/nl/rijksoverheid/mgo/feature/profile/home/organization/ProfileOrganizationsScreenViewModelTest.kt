package nl.rijksoverheid.mgo.feature.profile.home.organization

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

internal class ProfileOrganizationsScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val organizationRepository: OrganizationRepository = createOrganizationRepositoryForJvm()

  @Test
  fun testInitialViewStateHasNoOrganizationsYet() {
    // When: Creating the view model
    val viewModel = createViewModel()

    // Then: The organizations are not known before the saved organizations are observed
    assertNull(viewModel.viewState.value.organizations)
  }

  @Test
  fun testViewStateShowsSavedOrganizations() =
    runTest {
      // Given: A saved organization
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: The saved organization is shown
        assertEquals(listOf(TEST_MGO_ORGANIZATION.id), awaitLoadedItem().organizations?.map { it.id })
      }
    }

  @Test
  fun testViewStateFollowsTheSavedOrganizations() =
    runTest {
      // Given: No saved organizations
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: The list is empty
        assertEquals(emptyList<String>(), awaitLoadedItem().organizations?.map { it.id })

        // When: Saving an organization
        organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)

        // Then: The list is updated
        assertEquals(listOf(TEST_MGO_ORGANIZATION.id), awaitItem().organizations?.map { it.id })

        // When: Removing the organization
        organizationRepository.delete(TEST_MGO_ORGANIZATION.id)

        // Then: The list is empty again
        assertEquals(emptyList<String>(), awaitItem().organizations?.map { it.id })
      }
    }

  @Test
  fun testRemoveOrganizationRemovesItFromTheList() =
    runTest {
      // Given: A saved organization
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      val viewModel = createViewModel()

      viewModel.viewState.test {
        assertEquals(listOf(TEST_MGO_ORGANIZATION.id), awaitLoadedItem().organizations?.map { it.id })

        // When: Removing the organization
        viewModel.removeOrganization(TEST_MGO_ORGANIZATION.id)

        // Then: The organization is no longer shown
        assertEquals(emptyList<String>(), awaitItem().organizations?.map { it.id })
      }
    }

  private suspend fun ReceiveTurbine<ProfileOrganizationsScreenViewState>.awaitLoadedItem(): ProfileOrganizationsScreenViewState {
    var item = awaitItem()
    while (item.organizations == null) {
      item = awaitItem()
    }
    return item
  }

  private fun createViewModel() =
    ProfileOrganizationsScreenViewModel(
      organizationRepository = organizationRepository,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )
}
