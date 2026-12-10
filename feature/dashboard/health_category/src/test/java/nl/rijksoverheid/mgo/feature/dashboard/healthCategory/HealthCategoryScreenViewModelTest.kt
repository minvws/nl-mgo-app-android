package nl.rijksoverheid.mgo.feature.dashboard.healthCategory

import app.cash.turbine.test
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.error.GetErrorBanner
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerState
import nl.rijksoverheid.mgo.data.healthCategories.PinnedHealthCategoriesRepository
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_LIFESTYLE
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.pdf.CreatePdfHealthCategory
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.type.GetHealthCategoryScreenType
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class HealthCategoryScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val organizationRepository = mockk<OrganizationRepository>(relaxed = true)
  private val getErrorBanner = mockk<GetErrorBanner>(relaxed = true)
  private val createPdfHealthCategory = mockk<CreatePdfHealthCategory>(relaxed = true)
  private val observeListItemsState = mockk<ObserveListItemsState>(relaxed = true)
  private val retryFailedRequests = mockk<RetryFailedRequests>(relaxed = true)
  private val onClearScreen = mockk<OnClearScreen>(relaxed = true)
  private val keyValueStorage = MemoryMgoKeyValueStorage()
  private val pinnedRepository = PinnedHealthCategoriesRepository(keyValueStorage)

  @Before
  fun setup() {
    // Given: Saved organization
    every { organizationRepository.getSaved(any()) } answers { flowOf(listOf(TEST_MGO_ORGANIZATION)) }
    keyValueStorage.deleteAll()
  }

  @Test
  fun testInit() =
    runTest {
      // Given: List items
      val state = HealthCategoryScreenViewState.ListItemsState.Loaded(listItemsGroup = listOf())
      every { observeListItemsState.invoke(any(), any(), any()) } answers { flowOf(state) }

      // Given: Error banner
      val banner = null
      every { getErrorBanner.invoke(any(), any()) } answers { flowOf(banner) }

      // When: Creating view model
      val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

      // Then: View state is updated
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertEquals(state, viewState.listItemsState)
        assertNull(viewState.banner)
      }
    }

  @Test
  fun testRetry() =
    runTest {
      // Given: Viewmodel
      val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

      // When: Calling retry
      viewModel.retry()

      // Then: RetryFailedRequests is called
      coVerify(exactly = 1) { retryFailedRequests.invoke(category = TEST_HEALTH_CATEGORY_LIFESTYLE, organizations = listOf(TEST_MGO_ORGANIZATION)) }
    }

  @Test
  fun testGeneratePdf() =
    runTest {
      // Given: Viewmodel
      val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

      viewModel.openPdfViewer.test {
        // When: Calling generatePdf
        viewModel.generatePdf()

        // Then: Loading state is emitted
        assertTrue(awaitItem() is PdfViewerState.Loading)

        // Then: Loaded state is emitted
        assertTrue(awaitItem() is PdfViewerState.Loaded)
        expectNoEvents()
      }
    }

  @Test
  fun testGetOrganizations() =
    runTest {
      // Given: Viewmodel
      val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

      // When: Calling getOrganizations
      val organizations = viewModel.getOrganizations()

      // Then: Organization is returned from saved organizations
      assertEquals(listOf(TEST_MGO_ORGANIZATION), organizations)
    }

  @Test
  fun testTogglePinned() =
    runTest {
      // Given: List items and banner
      every { observeListItemsState.invoke(any(), any(), any()) } answers { flowOf(HealthCategoryScreenViewState.ListItemsState.Loading) }
      every { getErrorBanner.invoke(any(), any()) } answers { flowOf(null) }

      // Given: Viewmodel
      val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

      viewModel.viewState.test {
        // Then: Initially not pinned
        assertFalse(awaitItem().isPinned)

        // When: Toggling pinned
        viewModel.togglePinned()

        // Then: Category is pinned
        assertTrue(awaitItem().isPinned)

        // When: Toggling pinned again
        viewModel.togglePinned()

        // Then: Category is unpinned
        assertFalse(awaitItem().isPinned)
      }
    }

  @Test
  fun testClear() {
    // Given: Viewmodel
    val viewModel = createViewModel(category = TEST_HEALTH_CATEGORY_LIFESTYLE)

    // When: Calling clear
    viewModel.clear()

    // Then: OnClearScreen is called
    verify(exactly = 1) { onClearScreen.invoke() }
  }

  fun createViewModel(category: HealthCategoryGroup.HealthCategory) =
    HealthCategoryScreenViewModel(
      category = category,
      organizationRepository = organizationRepository,
      getErrorBanner = getErrorBanner,
      createPdfHealthCategory = createPdfHealthCategory,
      observeListItemsState = observeListItemsState,
      retryFailedRequests = retryFailedRequests,
      onClearScreen = onClearScreen,
      pinnedRepository = pinnedRepository,
      getHealthCategoryScreenType = GetHealthCategoryScreenType(),
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )
}
