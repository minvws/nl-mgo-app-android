package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.nimbusds.oauth2.sdk.token.BearerAccessToken
import com.nimbusds.oauth2.sdk.token.RefreshToken
import com.nimbusds.oauth2.sdk.token.Tokens
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.interoplab.auth.GetInteroplabAuthUrl
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.organization.TestOrganizationApiClient
import nl.rijksoverheid.mgo.data.organization.api.OrganizationApiClient
import nl.rijksoverheid.mgo.data.organization.api.OrganizationApiResponse
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.data.vad.create.CreateTokens
import nl.rijksoverheid.mgo.data.vad.create.GenerateVadCreate
import nl.rijksoverheid.mgo.data.vad.create.StartCreate
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.data.vad.wub.FetchWub
import nl.rijksoverheid.mgo.data.vad.wub.VadCareProviderIdentifier
import nl.rijksoverheid.mgo.data.vad.wub.VadWub
import nl.rijksoverheid.mgo.data.vad.wub.VadWubs
import nl.rijksoverheid.mgo.data.vad.wub.VadWulStore
import nl.rijksoverheid.mgo.feature.localisation.manual.vad.FetchCreateUrl
import nl.rijksoverheid.mgo.feature.localisation.manual.vad.FetchCreateUrlResult
import nl.rijksoverheid.mgo.feature.localisation.manual.vad.ParseCallback
import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.getResource
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import okio.IOException
import org.hamcrest.CoreMatchers.instanceOf
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.net.URI
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ManualLocalisationScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

  private val apiClient = CountingOrganizationApiClient()
  private val getInteroplabAuthUrl = FakeGetInteroplabAuthUrl()
  private val fetchCreateUrl = FakeFetchCreateUrl()
  private val parseCallback = FakeParseCallback()
  private lateinit var organizationRepository: OrganizationRepository
  private lateinit var viewModel: ManualLocalisationScreenViewModel

  @Before
  fun setup() {
    organizationRepository = createOrganizationRepositoryForJvm(apiClient)
    viewModel = createViewModel()
  }

  @Test
  fun testSearchShortQuery() =
    runTest(mainDispatcherRule.testDispatcher) {
      viewModel.search("a")
      advanceUntilIdle()

      viewModel.viewState.test {
        val viewState = awaitItem()
        assertEquals("a", viewState.query)
        assertFalse(viewState.loading)
        assertNull(viewState.error)
        assertNull(viewState.searchedOrganizations)
      }
    }

  @Test
  fun testSearchWaitsUntilSyncSucceeds() =
    runTest(mainDispatcherRule.testDispatcher) {
      viewModel.search("abc")
      advanceUntilIdle()

      assertTrue(viewModel.viewState.value.loading)
      assertNull(viewModel.viewState.value.searchedOrganizations)
      assertEquals(0, apiClient.organizationRequests)

      organizationRepository.sync()
      advanceUntilIdle()

      val viewState = viewModel.viewState.value
      assertFalse(viewState.loading)
      assertNull(viewState.error)
      assertNotNull(viewState.searchedOrganizations)
      assertEquals(1, apiClient.organizationRequests)
    }

  @Test
  fun testSearchSyncSuccessDoesNotSyncAgain() =
    runTest(mainDispatcherRule.testDispatcher) {
      organizationRepository.sync()
      viewModel.search("abc")
      advanceUntilIdle()

      viewModel.viewState.test {
        val viewState = awaitItem()
        assertFalse(viewState.loading)
        assertNull(viewState.error)
        assertNotNull(viewState.searchedOrganizations)
      }
      assertEquals(1, apiClient.organizationRequests)
    }

  @Test
  fun testSearchRetriesSyncOnceWhenPreviousSyncFailed() =
    runTest(mainDispatcherRule.testDispatcher) {
      apiClient.setFailure(IllegalStateException("Something went wrong"))
      organizationRepository.sync()
      apiClient.setSuccess()

      viewModel.search("abc")
      advanceUntilIdle()

      val viewState = viewModel.viewState.value
      assertFalse(viewState.loading)
      assertNull(viewState.error)
      assertNotNull(viewState.searchedOrganizations)
      assertEquals(2, apiClient.organizationRequests)
    }

  @Test
  fun testSearchSyncFailedServer() =
    runTest(mainDispatcherRule.testDispatcher) {
      apiClient.setFailure(IllegalStateException("Something went wrong"))
      organizationRepository.sync()

      viewModel.search("abc")
      advanceUntilIdle()

      viewModel.viewState.test {
        val viewState = awaitItem()
        assertFalse(viewState.loading)
        assertThat(viewState.error, instanceOf(ManualLocalisationScreenViewState.Error.Server::class.java))
        assertNull(viewState.searchedOrganizations)
      }
      assertEquals(2, apiClient.organizationRequests)
    }

  @Test
  fun testSearchSyncFailedClient() =
    runTest(mainDispatcherRule.testDispatcher) {
      apiClient.setFailure(IOException("No Internet"))
      organizationRepository.sync()

      viewModel.search("abc")
      advanceUntilIdle()

      viewModel.viewState.test {
        val viewState = awaitItem()
        assertFalse(viewState.loading)
        assertThat(viewState.error, instanceOf(ManualLocalisationScreenViewState.Error.Client::class.java))
        assertNull(viewState.searchedOrganizations)
      }
      assertEquals(2, apiClient.organizationRequests)
    }

  @Test
  fun testOnSelectOrganizationAddsToSavedOrganizations() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = searchUntilOrganizations().first()

      viewModel.onSelectOrganization(organization, selected = true)
      advanceUntilIdle()

      val saved = viewModel.viewState.value.savedOrganizations
      assertEquals(listOf(organization.id), saved?.map { it.id })
    }

  @Test
  fun testOnSelectOrganizationDoesNotChangeSearchResults() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organizations = searchUntilOrganizations()
      val first = organizations.first()

      viewModel.onSelectOrganization(first, selected = true)
      advanceUntilIdle()

      assertEquals(organizations, viewModel.viewState.value.searchedOrganizations)
      val saved =
        viewModel.viewState.value.savedOrganizations
          .orEmpty()
      assertEquals(listOf(first.id), saved.map { it.id })
    }

  @Test
  fun testOnSelectOrganizationDeselects() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = searchUntilOrganizations().first()

      viewModel.onSelectOrganization(organization, selected = true)
      advanceUntilIdle()
      viewModel.onSelectOrganization(organization, selected = false)
      advanceUntilIdle()

      val saved =
        viewModel.viewState.value.savedOrganizations
          .orEmpty()
      assertTrue(saved.none { it.id == organization.id })
    }

  @Test
  fun testOnAddOrganizationsOpensCreateUrl() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = searchUntilOrganizations().first()
      viewModel.onSelectOrganization(organization, selected = true)
      advanceUntilIdle()

      viewModel.navigateToUrl.test {
        viewModel.onAddOrganizations()
        advanceUntilIdle()
        assertEquals("https://vad.example/authorize", awaitItem())
      }

      assertEquals(URI.create("mgo-tst://app/login"), fetchCreateUrl.redirectUri)
      assertEquals(listOf(organization.id), fetchCreateUrl.organizations.map { it.id })
      assertTrue(organizationRepository.getSaved(coroutineContext).first().isEmpty())
    }

  @Test
  fun testOnAddOrganizationsPassesAllSelectedOrganizations() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organizations = searchUntilOrganizations("Kwalificatie")
      val first = organizations.first()
      val second = organizations[1]

      viewModel.onSelectOrganization(first, selected = true)
      viewModel.onSelectOrganization(second, selected = true)
      advanceUntilIdle()

      viewModel.onAddOrganizations()
      advanceUntilIdle()

      assertEquals(setOf(first.id, second.id), fetchCreateUrl.organizations.map { it.id }.toSet())
    }

  @Test
  fun testOnAddOrganizationsDoesNotSaveUnselected() =
    runTest(mainDispatcherRule.testDispatcher) {
      searchUntilOrganizations()

      viewModel.onAddOrganizations()
      advanceUntilIdle()

      assertTrue(fetchCreateUrl.organizations.isEmpty())
      assertTrue(organizationRepository.getSaved(coroutineContext).first().isEmpty())
    }

  @Test
  fun testOnAddOrganizationsEmitsErrorWhenCreateUrlFails() =
    runTest(mainDispatcherRule.testDispatcher) {
      fetchCreateUrl.result = Result.failure(IllegalStateException("failed"))

      viewModel.showError.test {
        viewModel.onAddOrganizations()
        advanceUntilIdle()
        assertEquals("failed", awaitItem().message)
      }
    }

  @Test
  fun testSavedOrganizationsLoadedOnInit() =
    runTest(mainDispatcherRule.testDispatcher) {
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      val viewModel = createViewModel()
      advanceUntilIdle()

      val saved = viewModel.viewState.value.savedOrganizations
      assertEquals(listOf(TEST_MGO_ORGANIZATION.id), saved?.map { it.id })
    }

  @Test
  fun testHandleCallbackSavesOrganizations() =
    runTest(mainDispatcherRule.testDispatcher) {
      val organization = searchUntilOrganizations().first()
      viewModel.onSelectOrganization(organization, selected = true)
      advanceUntilIdle()
      viewModel.onAddOrganizations()
      advanceUntilIdle()

      viewModel.onOrganizationsAdded.test {
        viewModel.handleCallback("mgo-tst://app/login?code=auth-code")
        advanceUntilIdle()
        assertEquals(Unit, awaitItem())
      }

      assertEquals("mgo-tst://app/login?code=auth-code", parseCallback.callbackString)
      assertEquals(URI.create("mgo-tst://app/login"), parseCallback.redirectUri)
      assertEquals("https://vad.example/token", parseCallback.tokenEndpointString)
      assertEquals("verifier", parseCallback.codeVerifierString)
      val saved = organizationRepository.getSaved(coroutineContext).first()
      assertEquals(listOf(organization.id), saved.map { it.id })
    }

  @Test
  fun testHandleCallbackSavesOrganizationsWhenWubsAreFetched() =
    runTest(mainDispatcherRule.testDispatcher) {
      // Given: The WUBs can be fetched after the token exchange
      val fetchWub = mockk<FetchWub>()
      coEvery { fetchWub.invoke() } returns
        Result.success(
          VadWubs(
            wulIdentifier = "wul-identifier",
            wubs =
              listOf(
                VadWub(
                  identifier = VadCareProviderIdentifier(system = "http://fhir.nl/fhir/NamingSystem/ura", value = "12345678"),
                  wub = "wub",
                ),
              ),
          ),
        )
      viewModel = createViewModel(fetchWub = fetchWub)
      val organization = searchUntilOrganizations().first()
      viewModel.onSelectOrganization(organization, selected = true)
      advanceUntilIdle()

      viewModel.onOrganizationsAdded.test {
        // When: Handling the callback
        viewModel.handleCallback("mgo-tst://app/login?code=auth-code")
        advanceUntilIdle()

        // Then: The organizations are added
        assertEquals(Unit, awaitItem())
      }

      // Then: The WUBs are fetched
      coVerify(exactly = 1) { fetchWub.invoke() }
    }

  @Test
  fun testHandleCallbackEmitsErrorWhenTokenExchangeFails() =
    runTest(mainDispatcherRule.testDispatcher) {
      parseCallback.result = Result.failure(IllegalStateException("missing code"))

      viewModel.showError.test {
        viewModel.handleCallback(null)
        advanceUntilIdle()
        assertEquals("missing code", awaitItem().message)
      }

      assertTrue(organizationRepository.getSaved(coroutineContext).first().isEmpty())
    }

  private fun createViewModel(
    fetchWub: FetchWub =
      FetchWub(
        vadSessionStore =
          VadSessionStore(
            clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            keyValueStore = TestKeyValueStore(),
            featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
          ),
        vadWulStore = VadWulStore(TestKeyValueStore()),
        fetchDiscovery = FetchDiscovery(vadUrl = "https://vad.example"),
      ),
  ) = ManualLocalisationScreenViewModel(
    savedStateHandle = SavedStateHandle(),
    organizationRepository = organizationRepository,
    getInteroplabAuthUrl = getInteroplabAuthUrl,
    fetchCreateUrl = fetchCreateUrl,
    parseCallback = parseCallback,
    fetchWub = fetchWub,
    ioDispatcher = mainDispatcherRule.testDispatcher,
    environmentRepository = FakeEnvironmentRepository(),
  )

  private suspend fun TestScope.searchUntilOrganizations(query: String = "Mocky"): List<MgoOrganization> {
    organizationRepository.sync()
    viewModel.search(query)
    advanceUntilIdle()
    val organizations = viewModel.viewState.value.searchedOrganizations
    assertNotNull(organizations)
    assertTrue(organizations!!.isNotEmpty())
    return organizations
  }
}

private class FakeEnvironmentRepository : EnvironmentRepository {
  override fun getEnvironment(): Environment = Environment.Tst(versionCode = 1, deeplinkHost = "mgo-tst")
}

private class FakeFetchCreateUrl : FetchCreateUrl(
  fetchDiscovery = FetchDiscovery(vadUrl = "https://vad.example"),
  generateVadCreate = GenerateVadCreate(),
  startCreate = StartCreate(vadClientId = "client-id"),
  vadClientId = "client-id",
) {
  var result: Result<FetchCreateUrlResult> =
    Result.success(
      FetchCreateUrlResult(
        url = "https://vad.example/authorize",
        tokenEndpoint = "https://vad.example/token",
        codeVerifier = "verifier",
      ),
    )
  lateinit var redirectUri: URI
  var organizations: List<MgoOrganization> = emptyList()

  override fun invoke(
    redirectUri: URI,
    organizations: List<MgoOrganization>,
  ): Result<FetchCreateUrlResult> {
    this.redirectUri = redirectUri
    this.organizations = organizations
    return result
  }
}

private class FakeParseCallback : ParseCallback(
  createTokens = testCreateTokens(),
) {
  var result: Result<Tokens> = Result.success(Tokens(BearerAccessToken("access-token"), RefreshToken("refresh-token")))
  var callbackString: String? = null
  lateinit var redirectUri: URI
  var tokenEndpointString: String? = null
  var codeVerifierString: String? = null

  override suspend fun invoke(
    callbackString: String?,
    redirectUri: URI,
    tokenEndpointString: String?,
    codeVerifierString: String?,
  ): Result<Tokens> {
    this.callbackString = callbackString
    this.redirectUri = redirectUri
    this.tokenEndpointString = tokenEndpointString
    this.codeVerifierString = codeVerifierString
    return result
  }
}

private class FakeGetInteroplabAuthUrl : GetInteroplabAuthUrl {
  var result: Result<String> = Result.success("https://www.google.com")

  override suspend fun invoke(organization: MgoOrganization): Result<String> = result
}

private class CountingOrganizationApiClient : OrganizationApiClient {
  private val delegate = TestOrganizationApiClient()
  var organizationRequests = 0

  override fun getOrganizations(): Result<OrganizationApiResponse> {
    organizationRequests++
    return delegate.getOrganizations()
  }

  override fun getEndpoints(): Result<OrganizationApiResponse> = delegate.getEndpoints()

  fun setFailure(error: Exception) {
    delegate.setOrganizationsResult(Result.failure(error))
    delegate.setEndpointsResult(Result.failure(error))
  }

  fun setSuccess() {
    delegate.setOrganizationsResult(
      Result.success(
        OrganizationApiResponse(
          response = getResource("organizations.json"),
          cached = false,
        ),
      ),
    )
    delegate.setEndpointsResult(
      Result.success(
        OrganizationApiResponse(
          response = getResource("endpoints.json"),
          cached = false,
        ),
      ),
    )
  }
}

private fun testCreateTokens() =
  CreateTokens(
    vadClientId = "client-id",
    vadTokenStore =
      VadSessionStore(
        clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
        keyValueStore = TestKeyValueStore(),
        featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage()),
      ),
    vadWulStore = VadWulStore(TestKeyValueStore()),
  )
