package nl.rijksoverheid.mgo.feature.digid

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.nimbusds.oauth2.sdk.token.BearerAccessToken
import com.nimbusds.oauth2.sdk.token.RefreshToken
import com.nimbusds.oauth2.sdk.token.Tokens
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import com.nimbusds.openid.connect.sdk.token.OIDCTokens
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.component.mgo.onboarding.OnboardingRepository
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.organization.createOrganizationRepositoryForJvm
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.login.LoginFetchTokens
import nl.rijksoverheid.mgo.data.vad.login.ParseAuthCallbackUri
import nl.rijksoverheid.mgo.data.vad.login.StartLogin
import nl.rijksoverheid.mgo.data.vad.login.StartLoginResult
import nl.rijksoverheid.mgo.data.vad.login.VadPendingLogin
import nl.rijksoverheid.mgo.feature.digid.vad.FetchConfirmUrl
import nl.rijksoverheid.mgo.feature.digid.vad.FetchConfirmUrlResult
import nl.rijksoverheid.mgo.feature.digid.vad.ParseConfirmCallback
import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.TestEnvironmentRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.URI

internal class DigidLoginScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val savedStateHandle = SavedStateHandle()
  private val fetchDiscovery = mockk<FetchDiscovery>()
  private val startLogin = mockk<StartLogin>()
  private val parseAuthCallbackUri = ParseAuthCallbackUri()
  private val loginFetchTokens = mockk<LoginFetchTokens>()
  private val environmentRepository = TestEnvironmentRepository()
  private val organizationRepository = createOrganizationRepositoryForJvm()
  private val fetchConfirmUrl = mockk<FetchConfirmUrl>()
  private val parseConfirmCallback = mockk<ParseConfirmCallback>()
  private val onboardingRepository = OnboardingRepository(keyValueStore = TestKeyValueStore())

  private val discovery =
    OIDCProviderMetadata.parse(
      """
      {
        "issuer": "https://vad.example",
        "authorization_endpoint": "https://vad.example/authorize",
        "pushed_authorization_request_endpoint": "https://vad.example/par",
        "token_endpoint": "https://vad.example/token",
        "jwks_uri": "https://vad.example/jwks",
        "response_types_supported": ["code"],
        "subject_types_supported": ["public"],
        "id_token_signing_alg_values_supported": ["RS256"]
      }
      """.trimIndent(),
    )
  private val pendingLogin =
    VadPendingLogin(
      state = "state",
      nonce = "nonce",
      codeVerifier = "code-verifier",
      tokenEndpointUrl = "https://vad.example/token",
      issuer = "https://vad.example",
      jwkSetUrl = "https://vad.example/jwks",
    )
  private val authUri = URI("https://vad.example/authorize?request_uri=urn:par")
  private val redirectUri = URI("mgo-tst://app/login")
  private val successCallbackUri = "mgo-tst://app/login?code=auth-code&state=state"
  private val errorCallbackUri = "mgo-tst://app/login?error=access_denied&state=state"
  private val loginTokens = mockk<OIDCTokens>()
  private val confirmUrlResult =
    FetchConfirmUrlResult(
      url = "https://vad.example/authorize?request_uri=urn:confirm",
      tokenEndpoint = "https://vad.example/token",
      codeVerifier = "confirm-code-verifier",
    )
  private val confirmCallbackUri = "mgo-tst://app/login?code=confirm-code&state=confirm-state"

  @Before
  fun setUp() {
    environmentRepository.setEnvironment(Environment.Tst(versionCode = 1, deeplinkHost = "mgo-tst"))
  }

  @Test
  fun testLoginSuccessNavigatesToAuthUri() =
    runTest {
      // Given: Discovery and PAR succeed
      every { fetchDiscovery.invoke() } returns Result.success(discovery)
      every { startLogin.invoke(redirectUri = redirectUri, discovery = discovery) } returns
        Result.success(StartLoginResult(authUri = authUri, pendingLogin = pendingLogin))
      val viewModel = createViewModel()

      viewModel.navigateToUrl.test {
        // When: Starting login
        viewModel.login()

        // Then: Browser is opened with the PAR authorize uri
        assertEquals(authUri.toString(), awaitItem())
      }

      // Then: Pending login is stored for the callback
      val stored = savedStateHandle.get<String>("PENDING_LOGIN_JSON")
      assertEquals(pendingLogin, Json.decodeFromString<VadPendingLogin>(stored!!))
      assertTrue(viewModel.viewState.value.loading)
    }

  @Test
  fun testLoginFailsWhenDiscoveryFails() =
    runTest {
      // Given: Discovery fails
      every { fetchDiscovery.invoke() } returns Result.failure(IOException("Discovery failed"))
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Starting login
        viewModel.login()

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testLoginFailsWhenParFails() =
    runTest {
      // Given: Discovery succeeds but PAR fails
      every { fetchDiscovery.invoke() } returns Result.success(discovery)
      every { startLogin.invoke(redirectUri = redirectUri, discovery = discovery) } returns
        Result.failure(IOException("PAR failed"))
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Starting login
        viewModel.login()

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testHandleCallbackFailsWhenUriIsMissing() =
    runTest {
      // Given: A viewmodel without a callback uri
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling a missing callback
        viewModel.handleCallback(null)

        // Then: Login failed is emitted
        awaitItem()
      }
    }

  @Test
  fun testHandleCallbackFailsWhenAuthError() =
    runTest {
      // Given: The identity provider returned an error
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling an error callback
        viewModel.handleCallback(errorCallbackUri)

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testHandleCallbackFailsWhenPendingLoginIsMissing() =
    runTest {
      // Given: A successful callback without stored pending login
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling a successful callback
        viewModel.handleCallback(successCallbackUri)

        // Then: Login failed is emitted
        awaitItem()
      }
    }

  @Test
  fun testHandleCallbackFailsWhenStateMismatches() =
    runTest {
      // Given: Pending login is stored but the callback state does not match
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling a callback with a different state
        viewModel.handleCallback("mgo-tst://app/login?code=auth-code&state=other")

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testHandleCallbackFailsWhenTokensFail() =
    runTest {
      // Given: Pending login is stored but token exchange fails
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      coEvery { loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = "auth-code") } returns
        Result.failure(IOException("Token call failed"))
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling a successful callback
        viewModel.handleCallback(successCallbackUri)

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testHandleCallbackSuccessFinishesLogin() =
    runTest {
      // Given: Pending login is stored and token exchange succeeds
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      coEvery { loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = "auth-code") } returns
        Result.success(loginTokens)
      val viewModel = createViewModel()

      viewModel.loginFinished.test {
        // When: Handling a successful callback
        viewModel.handleCallback(successCallbackUri)

        // Then: DigiD is marked authenticated and login finishes
        awaitItem()
      }
    }

  @Test
  fun testHandleCallbackStartsConfirmWhenOnboardingIsFinished() =
    runTest {
      // Given: The user has finished onboarding and login succeeds
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      coEvery { loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = "auth-code") } returns
        Result.success(loginTokens)
      every { fetchConfirmUrl.invoke(redirectUri = redirectUri) } returns Result.success(confirmUrlResult)
      val viewModel = createViewModel()

      viewModel.loginFinished.test {
        viewModel.navigateToUrl.test {
          // When: Handling the login callback
          viewModel.handleCallback(successCallbackUri)

          // Then: The browser is opened for the confirm flow
          assertEquals(confirmUrlResult.url, awaitItem())
        }

        // Then: Login is not finished yet
        expectNoEvents()
      }

      // Then: The confirm data is stored for the confirm callback
      assertEquals("https://vad.example/token", savedStateHandle.get<String>("CONFIRM_TOKEN_ENDPOINT_KEY"))
      assertEquals("confirm-code-verifier", savedStateHandle.get<String>("CONFIRM_CODE_VERIFIER_KEY"))

      // Then: Onboarding is not finished before the user confirmed
      assertFalse(onboardingRepository.getFinishedOnboarding())
    }

  @Test
  fun testHandleCallbackSkipsConfirmWhenOnboardingIsNotFinished() =
    runTest {
      // Given: The user has not finished onboarding and login succeeds
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      coEvery { loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = "auth-code") } returns
        Result.success(loginTokens)
      val viewModel = createViewModel()

      viewModel.loginFinished.test {
        // When: Handling the login callback
        viewModel.handleCallback(successCallbackUri)

        // Then: Login finishes without the confirm flow
        awaitItem()
      }
      coVerify(exactly = 0) { fetchConfirmUrl.invoke(any()) }

      // Then: Onboarding is not finished, because the user still has to add organizations
      assertFalse(onboardingRepository.getFinishedOnboarding())
    }

  @Test
  fun testHandleCallbackFailsWhenStartingConfirmFails() =
    runTest {
      // Given: The user has finished onboarding, login succeeds but the confirm flow cannot be started
      organizationRepository.addAndSave(TEST_MGO_ORGANIZATION)
      savedStateHandle["PENDING_LOGIN_JSON"] = Json.encodeToString(pendingLogin)
      coEvery { loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = "auth-code") } returns
        Result.success(loginTokens)
      every { fetchConfirmUrl.invoke(redirectUri = redirectUri) } returns Result.failure(IllegalStateException("Missing WUL"))
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling the login callback
        viewModel.handleCallback(successCallbackUri)

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
    }

  @Test
  fun testConfirmCallbackSuccessFinishesLogin() =
    runTest {
      // Given: A confirm flow was started and the confirm token exchange succeeds
      savedStateHandle["CONFIRM_TOKEN_ENDPOINT_KEY"] = "https://vad.example/token"
      savedStateHandle["CONFIRM_CODE_VERIFIER_KEY"] = "confirm-code-verifier"
      coEvery {
        parseConfirmCallback.invoke(
          callbackString = confirmCallbackUri,
          redirectUri = redirectUri,
          tokenEndpointString = "https://vad.example/token",
          codeVerifierString = "confirm-code-verifier",
        )
      } returns Result.success(Tokens(BearerAccessToken("access-token"), RefreshToken("refresh-token")))
      val viewModel = createViewModel()

      viewModel.loginFinished.test {
        // When: Handling the confirm callback
        viewModel.handleCallback(confirmCallbackUri)

        // Then: Login finishes
        awaitItem()
      }

      // Then: The confirm data is removed and the login callback is not handled
      assertNull(savedStateHandle.get<String>("CONFIRM_TOKEN_ENDPOINT_KEY"))
      assertNull(savedStateHandle.get<String>("CONFIRM_CODE_VERIFIER_KEY"))
      coVerify(exactly = 0) { loginFetchTokens.invoke(any(), any(), any()) }

      // Then: Onboarding is finished
      assertTrue(onboardingRepository.getFinishedOnboarding())
    }

  @Test
  fun testConfirmCallbackFailureFailsLogin() =
    runTest {
      // Given: A confirm flow was started and the confirm token exchange fails
      savedStateHandle["CONFIRM_TOKEN_ENDPOINT_KEY"] = "https://vad.example/token"
      savedStateHandle["CONFIRM_CODE_VERIFIER_KEY"] = "confirm-code-verifier"
      coEvery { parseConfirmCallback.invoke(any(), any(), any(), any()) } returns
        Result.failure(IOException("Token call failed"))
      val viewModel = createViewModel()

      viewModel.loginFailed.test {
        // When: Handling the confirm callback
        viewModel.handleCallback(confirmCallbackUri)

        // Then: Login failed is emitted and loading stops
        awaitItem()
      }
      assertFalse(viewModel.viewState.value.loading)
      assertNull(savedStateHandle.get<String>("CONFIRM_CODE_VERIFIER_KEY"))

      // Then: Onboarding is not finished
      assertFalse(onboardingRepository.getFinishedOnboarding())
    }

  @Test
  fun testLoginRemovesUnfinishedConfirm() =
    runTest {
      // Given: A confirm flow was started but not finished
      savedStateHandle["CONFIRM_TOKEN_ENDPOINT_KEY"] = "https://vad.example/token"
      savedStateHandle["CONFIRM_CODE_VERIFIER_KEY"] = "confirm-code-verifier"
      every { fetchDiscovery.invoke() } returns Result.success(discovery)
      every { startLogin.invoke(redirectUri = redirectUri, discovery = discovery) } returns
        Result.success(StartLoginResult(authUri = authUri, pendingLogin = pendingLogin))
      val viewModel = createViewModel()

      // When: Starting a new login
      viewModel.navigateToUrl.test {
        viewModel.login()
        awaitItem()
      }

      // Then: The next callback is handled as a login callback
      assertNull(savedStateHandle.get<String>("CONFIRM_TOKEN_ENDPOINT_KEY"))
      assertNull(savedStateHandle.get<String>("CONFIRM_CODE_VERIFIER_KEY"))
    }

  @Test
  fun testInitialViewStateIsNotLoading() {
    // Given: A new viewmodel
    val viewModel = createViewModel()

    // Then: Loading is false
    assertFalse(viewModel.viewState.value.loading)
  }

  private fun createViewModel() =
    DigidLoginScreenViewModel(
      savedStateHandle = savedStateHandle,
      ioDispatcher = mainDispatcherRule.testDispatcher,
      fetchDiscovery = fetchDiscovery,
      startLogin = startLogin,
      parseAuthCallbackUri = parseAuthCallbackUri,
      environmentRepository = environmentRepository,
      organizationRepository = organizationRepository,
      loginFetchTokens = loginFetchTokens,
      fetchConfirmUrl = fetchConfirmUrl,
      parseConfirmCallback = parseConfirmCallback,
      onboardingRepository = onboardingRepository,
    )
}
