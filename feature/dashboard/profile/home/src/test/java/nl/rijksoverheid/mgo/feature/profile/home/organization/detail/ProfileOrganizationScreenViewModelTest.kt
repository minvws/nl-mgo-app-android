package nl.rijksoverheid.mgo.feature.profile.home.organization.detail

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ProfileOrganizationScreenViewModelTest {
  private val organizationRepository = createOrganizationRepositoryForJvm()

  @Test
  fun testRemoveOrganization() =
    runTest {
      // Given: A saved organization
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      val viewModel = ProfileOrganizationScreenViewModel(organizationRepository = organizationRepository)

      // When: Removing the organization
      viewModel.removeOrganization(TEST_MGO_ORGANIZATION.id)

      // Then: The organization is no longer saved
      assertEquals(0, organizationRepository.getSaved(coroutineContext).first().size)
    }
}
