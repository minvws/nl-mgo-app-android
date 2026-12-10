package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.error.TestGetErrorBanner
import nl.rijksoverheid.mgo.component.fhir.GetRequests
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.fhir.FhirRepositoryRule
import nl.rijksoverheid.mgo.data.fhir.FhirResponseJson
import nl.rijksoverheid.mgo.data.fhir.TEST_FHIR_REQUEST_ALCOHOL_USE
import nl.rijksoverheid.mgo.data.healthCategories.GetEndpointsForHealthCategory
import nl.rijksoverheid.mgo.data.healthCategories.JvmGetDataSetsFromDisk
import nl.rijksoverheid.mgo.data.healthCategories.JvmGetHealthCategoriesFromDisk
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.storage.bytearray.MemoryMgoByteArrayStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class MedicalRecordScreenViewModelTest {
  private val mgoByteArrayStorage = MemoryMgoByteArrayStorage()

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  @get:Rule
  val testServerRule = TestServerRule()

  @get:Rule
  val fhirRepositoryRule = FhirRepositoryRule(mgoByteArrayStorage)

  private lateinit var organizationRepository: OrganizationRepository
  private val getHealthCategoriesFromDisk = JvmGetHealthCategoriesFromDisk()
  private val getRequests = GetRequests(getEndpointsForHealthCategory = GetEndpointsForHealthCategory(getDataSetsFromDisk = JvmGetDataSetsFromDisk()))

  @Before
  fun setup() =
    runTest {
      organizationRepository = createOrganizationRepositoryForJvm()
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
    }

  @Test
  fun testCreateViewModel() =
    runTest {
      // Given: Viewmodel
      val viewModel = createViewModel()

      // Then: View state contains the saved organization and all groups
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertEquals(listOf(TEST_MGO_ORGANIZATION.id), viewState.providers.map { provider -> provider.id })
        assertEquals(4, viewState.groups.size)
      }
    }

  @Test
  fun testRetry() =
    runTest {
      // Given: Fhir response failed
      fhirRepositoryRule.enqueueErrorResponse(request = TEST_FHIR_REQUEST_ALCOHOL_USE)

      // Given Next fhir response is success
      fhirRepositoryRule.enqueueSuccessResponse(
        json = FhirResponseJson.ALCOHOL_USE,
        request = TEST_FHIR_REQUEST_ALCOHOL_USE,
        fetch = false,
      )

      // When: Calling retry
      val viewModel = createViewModel()
      viewModel.retry()

      // Then: Observing fhir response returns success
      fhirRepositoryRule.getRepository().observe().test {
        val fhirResponses = awaitItem()
        assertEquals(1, fhirResponses.size)
      }
    }

  private fun createViewModel(organizationRepository: OrganizationRepository = this@MedicalRecordScreenViewModelTest.organizationRepository) =
    MedicalRecordScreenViewModel(
      organizationRepository = organizationRepository,
      getHealthCategoriesFromDisk = getHealthCategoriesFromDisk,
      ioDispatcher = mainDispatcherRule.testDispatcher,
      getErrorBanner = TestGetErrorBanner(),
      fhirRepository = fhirRepositoryRule.getRepository(),
      getRequests = getRequests,
    )
}
