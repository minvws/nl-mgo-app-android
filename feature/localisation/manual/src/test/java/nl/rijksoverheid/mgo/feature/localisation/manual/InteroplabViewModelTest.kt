package nl.rijksoverheid.mgo.feature.localisation.manual

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import nl.rijksoverheid.mgo.data.interoplab.auth.GetInteroplabAuthUrl
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.TestOrganizationApiClient
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.coroutines.coroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class InteroplabViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

  private val getInteroplabAuthUrl = RecordingGetInteroplabAuthUrl()
  private val interoplabAccessToken = InteroplabAccessToken(MemoryMgoKeyValueStorage())
  private lateinit var organizationRepository: OrganizationRepository
  private lateinit var viewModel: InteroplabViewModel

  @Before
  fun setup() {
    organizationRepository = createOrganizationRepositoryForJvm(TestOrganizationApiClient())
    viewModel =
      InteroplabViewModel(
        organizationRepository = organizationRepository,
        getInteroplabAuthUrl = getInteroplabAuthUrl,
        interoplabAccessToken = interoplabAccessToken,
        ioDispatcher = mainDispatcherRule.testDispatcher,
      )
  }

  @Test
  fun testOnClickOrganizationOpensAuthUrl() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = syncedOrganization()

      viewModel.navigateToUrl.test {
        viewModel.onClickOrganization(organization)
        advanceUntilIdle()
        assertEquals("https://www.google.com", awaitItem())
      }
    }

  @Test
  fun testOnClickOrganizationDoesNotOpenAuthUrlWhenRequestFails() =
    runTest(mainDispatcherRule.testDispatcher) {
      getInteroplabAuthUrl.result = Result.failure(IllegalStateException("failed"))
      val organization = syncedOrganization()

      viewModel.navigateToUrl.test {
        viewModel.onClickOrganization(organization)
        advanceUntilIdle()
        expectNoEvents()
      }
    }

  @Test
  fun testHandleDeeplinkSavesAccessTokenAndOrganization() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = syncedOrganization()
      viewModel.onClickOrganization(organization)
      advanceUntilIdle()

      viewModel.navigateToDashboard.test {
        viewModel.handleDeeplink("mgo-tst://app/interoplab?access_code=token-1")
        assertEquals(Unit, awaitItem())
      }

      assertEquals("token-1", interoplabAccessToken.get())
      val saved = organizationRepository.getSaved(coroutineContext).first()
      assertEquals(listOf(organization.id), saved.map { it.id })
    }

  private suspend fun syncedOrganization(): MgoOrganization {
    organizationRepository.sync()
    val organization =
      organizationRepository
        .search(query = "Mocky", context = coroutineContext)
        .first()
        .first()
    assertTrue(organization.id.isNotEmpty())
    return organization.copy(medMijId = INTEROPLAB_MEDMIJ_ID)
  }
}

private const val INTEROPLAB_MEDMIJ_ID = "medmij.ontwikkel.verplicht.interoplab"

private class RecordingGetInteroplabAuthUrl : GetInteroplabAuthUrl {
  var result: Result<String> = Result.success("https://www.google.com")

  override suspend fun invoke(organization: MgoOrganization): Result<String> = result
}
