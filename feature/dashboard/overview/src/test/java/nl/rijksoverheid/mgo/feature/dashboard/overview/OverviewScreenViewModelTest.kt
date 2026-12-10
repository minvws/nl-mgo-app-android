package nl.rijksoverheid.mgo.feature.dashboard.overview

import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.healthCategories.JvmGetHealthCategoriesFromDisk
import nl.rijksoverheid.mgo.data.healthCategories.PinnedHealthCategoriesRepository
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class OverviewScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val pinnedRepository = PinnedHealthCategoriesRepository(MemoryMgoKeyValueStorage())
  private val getHealthCategoriesFromDisk = JvmGetHealthCategoriesFromDisk()
  private lateinit var organizationRepository: OrganizationRepository

  @Before
  fun setup() =
    runTest {
      organizationRepository = createOrganizationRepositoryForJvm()
    }

  @Test
  fun testCreateViewModel() =
    runTest {
      // Given: First category is marked as pinned
      val firstCategory = getHealthCategoriesFromDisk()[0].categories[0]
      pinnedRepository.store(listOf(firstCategory.id))

      // Given: Viewmodel
      val viewModel = createViewModel()

      // Then: View state contains the pinned category
      viewModel.viewState.test {
        assertEquals(listOf(firstCategory), awaitItem().pinned)
      }
    }

  @Test
  fun testProviders() =
    runTest {
      // Given: No saved organizations
      val viewModel = createViewModel()

      viewModel.viewState.test {
        // Then: View state has no providers
        assertTrue(awaitItem().providers.isEmpty())

        // When: Saving an organization
        organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)

        // Then: View state contains the saved organization
        assertEquals(listOf(TEST_MGO_ORGANIZATION.id), awaitItem().providers.map { provider -> provider.id })
      }
    }

  @Test
  fun testReorderPinned() =
    runTest {
      // Given: Two pinned categories
      val categories = getHealthCategoriesFromDisk()[0].categories.take(2)
      pinnedRepository.store(categories.map { category -> category.id })

      // When: Reordering the pinned categories
      val viewModel = createViewModel()
      viewModel.reorderPinned(categories.reversed())

      // Then: The new order is stored
      assertEquals(categories.reversed().map { category -> category.id }, pinnedRepository.observe().first())
    }

  private fun createViewModel() =
    OverviewScreenViewModel(
      ioDispatcher = mainDispatcherRule.testDispatcher,
      pinnedRepository = pinnedRepository,
      organizationRepository = organizationRepository,
      getHealthCategoriesFromDisk = getHealthCategoriesFromDisk,
    )
}
