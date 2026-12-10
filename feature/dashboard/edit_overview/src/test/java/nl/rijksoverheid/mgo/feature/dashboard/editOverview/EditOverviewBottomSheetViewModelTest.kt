package nl.rijksoverheid.mgo.feature.dashboard.editOverview

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.healthCategories.JvmGetHealthCategoriesFromDisk
import nl.rijksoverheid.mgo.data.healthCategories.PinnedHealthCategoriesRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EditOverviewBottomSheetViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val keyValueStorage = MemoryMgoKeyValueStorage()
  private val getHealthCategoriesFromDisk = JvmGetHealthCategoriesFromDisk()
  private val pinnedRepository = PinnedHealthCategoriesRepository(keyValueStorage)
  private val groups = getHealthCategoriesFromDisk()

  @Test
  fun testInitialViewState() =
    runTest {
      // Given: First category is marked as favorite
      val firstCategory = groups.first().categories.first()
      pinnedRepository.store(listOf(firstCategory.id))

      // When: Creating viewmodel
      val viewModel = createViewModel()

      // Then: View state is updated
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertEquals(1, viewState.favorites.size)
        assertEquals(4, viewState.nonFavorites.size)
      }
    }

  @Test
  fun testSave() =
    runTest {
      // Given: Nothing marked as favorite
      pinnedRepository.store(listOf())

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling save
      val firstCategory = groups.first().categories.first()
      viewModel.save(favorites = listOf(firstCategory), nonFavorites = groups)

      // Then: View state is updated
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertEquals(1, viewState.favorites.size)
        assertEquals(4, viewState.nonFavorites.size)
      }
    }

  @Test
  fun testFavoritesUpdateWhenRepositoryChanges() =
    runTest {
      val firstCategory = groups.first().categories[0]
      val secondCategory = groups.first().categories[1]
      pinnedRepository.store(listOf(firstCategory.id, secondCategory.id))

      val viewModel = createViewModel()
      viewModel.viewState.test {
        skipItems(1)

        pinnedRepository.store(listOf(secondCategory.id, firstCategory.id))

        val viewState = awaitItem()
        assertEquals(listOf(secondCategory.id, firstCategory.id), viewState.favorites.map { it.id })
      }
    }

  private fun createViewModel(): EditOverviewBottomSheetViewModel =
    EditOverviewBottomSheetViewModel(
      ioDispatcher = mainDispatcherRule.testDispatcher,
      getHealthCategoriesFromDisk = getHealthCategoriesFromDisk,
      pinnedRepository = pinnedRepository,
    )
}
