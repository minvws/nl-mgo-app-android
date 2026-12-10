package nl.rijksoverheid.mgo.feature.digid

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import com.nimbusds.openid.connect.sdk.token.OIDCTokens
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.component.mgo.onboarding.OnboardingRepository
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.login.LoginFetchTokens
import nl.rijksoverheid.mgo.data.vad.login.ParseAuthCallbackUri
import nl.rijksoverheid.mgo.data.vad.login.StartLogin
import nl.rijksoverheid.mgo.data.vad.login.StartLoginResult
import nl.rijksoverheid.mgo.data.vad.login.VadAuthorizationCode
import nl.rijksoverheid.mgo.data.vad.login.VadPendingLogin
import nl.rijksoverheid.mgo.feature.digid.vad.FetchConfirmUrl
import nl.rijksoverheid.mgo.feature.digid.vad.ParseConfirmCallback
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import timber.log.Timber
import java.net.URI
import javax.inject.Inject
import javax.inject.Named

private const val PENDING_LOGIN_JSON_KEY = "PENDING_LOGIN_JSON"
private const val CONFIRM_TOKEN_ENDPOINT_KEY = "CONFIRM_TOKEN_ENDPOINT_KEY"
private const val CONFIRM_CODE_VERIFIER_KEY = "CONFIRM_CODE_VERIFIER_KEY"

@HiltViewModel
internal class DigidLoginScreenViewModel
  @Inject
  constructor(
    private val savedStateHandle: SavedStateHandle,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val fetchDiscovery: FetchDiscovery,
    private val startLogin: StartLogin,
    private val parseAuthCallbackUri: ParseAuthCallbackUri,
    environmentRepository: EnvironmentRepository,
    organizationRepository: OrganizationRepository,
    private val loginFetchTokens: LoginFetchTokens,
    private val fetchConfirmUrl: FetchConfirmUrl,
    private val parseConfirmCallback: ParseConfirmCallback,
    private val onboardingRepository: OnboardingRepository,
  ) : ViewModel() {
    private val json = Json.Default
    private val redirectUri = URI("${environmentRepository.getEnvironment().deeplinkHost}://app/login")

    private val _viewState = MutableStateFlow(DigidLoginScreenViewState(false))
    val viewState = _viewState.asStateFlow()

    private val _navigateToUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val navigateToUrl = _navigateToUrl.asSharedFlow()

    private val _loginFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val loginFailed = _loginFailed.asSharedFlow()

    private val _loginFinished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val loginFinished = _loginFinished.asSharedFlow()

    private val finishedOnboarding = organizationRepository.hasSavedOrganizations()

    fun login() {
      viewModelScope.launch(ioDispatcher) {
        // A new login replaces a confirm flow that was not finished
        savedStateHandle.remove<String>(CONFIRM_TOKEN_ENDPOINT_KEY)
        savedStateHandle.remove<String>(CONFIRM_CODE_VERIFIER_KEY)
        _viewState.update { viewState -> viewState.copy(loading = true) }
        val discoveryResult = fetchDiscovery.invoke()
        val discovery =
          discoveryResult.getOrElse { error ->
            onDiscoveryFailure(error)
            return@launch
          }
        onDiscoverySuccess(discovery)
      }
    }

    private fun onDiscoverySuccess(discovery: OIDCProviderMetadata) {
      val vadParResult = startLogin.invoke(redirectUri = redirectUri, discovery = discovery)
      vadParResult.onSuccess { result ->
        onVadParResultSuccess(result)
      }
      vadParResult.onFailure { error ->
        onVadParResultFailed(error)
      }
    }

    private fun onDiscoveryFailure(error: Throwable) {
      Timber.e(error, "Failed to fetch VAD discovery")
      _viewState.update { viewState -> viewState.copy(loading = false) }
      _loginFailed.tryEmit(Unit)
    }

    private fun onVadParResultSuccess(result: StartLoginResult) {
      // Save our login data to survive process death. This can happen when we leave the app to open the browser.
      // We need this login data later when you come back to the app.
      savedStateHandle[PENDING_LOGIN_JSON_KEY] = json.encodeToString(result.pendingLogin)

      // Open browser
      _navigateToUrl.tryEmit(result.authUri.toString())
    }

    private fun onVadParResultFailed(error: Throwable) {
      Timber.e(error, "Failed to fetch VAD authorize uri")
      _viewState.update { viewState -> viewState.copy(loading = false) }
      _loginFailed.tryEmit(Unit)
    }

    fun handleCallback(callbackUri: String?) {
      viewModelScope.launch(ioDispatcher) {
        // The confirm flow uses the same redirect uri as login. A stored code verifier means this is the confirm callback.
        if (savedStateHandle.contains(CONFIRM_CODE_VERIFIER_KEY)) {
          handleConfirmCallback(callbackUri)
          return@launch
        }

        if (callbackUri == null) {
          Timber.e("Missing callback uri")
          _loginFailed.tryEmit(Unit)
          return@launch
        }

        val pendingLoginJson: String? = savedStateHandle[PENDING_LOGIN_JSON_KEY]
        if (pendingLoginJson == null) {
          Timber.e("Missing pending login")
          _loginFailed.tryEmit(Unit)
          return@launch
        }
        val pendingLogin = json.decodeFromString<VadPendingLogin>(pendingLoginJson)

        val authCodeResult = parseAuthCallbackUri(callbackUri, pendingLogin.state)
        authCodeResult.onSuccess { authCode ->
          onAuthCodeResultSuccess(pendingLogin, authCode)
        }
        authCodeResult.onFailure { error ->
          onAuthCodeResultFailed(error)
        }
      }
    }

    private suspend fun onAuthCodeResultSuccess(
      pendingLogin: VadPendingLogin,
      authCode: VadAuthorizationCode,
    ) {
      val tokensResult = loginFetchTokens.invoke(pendingLogin = pendingLogin, redirectUri = redirectUri, code = authCode)
      tokensResult.onSuccess { tokens ->
        onTokensResultSuccess(tokens)
      }
      tokensResult.onFailure { error ->
        onTokensFailed(error)
      }
    }

    private fun onAuthCodeResultFailed(error: Throwable) {
      Timber.e(error, "Failed to parse auth code")
      _viewState.update { viewState -> viewState.copy(loading = false) }
      _loginFailed.tryEmit(Unit)
    }

    private fun onTokensResultSuccess(tokens: OIDCTokens) {
      if (finishedOnboarding) {
        // Let the user confirm the choices made during onboarding before finishing login
        startConfirm()
      } else {
        _loginFinished.tryEmit(Unit)
      }
    }

    private fun startConfirm() {
      val fetchConfirmUrlResult = fetchConfirmUrl(redirectUri = redirectUri)
      fetchConfirmUrlResult.onSuccess { result ->
        // Save data to survive process death. This can happen when we leave the app to open the browser.
        // We need this data later when you come back to the app.
        savedStateHandle[CONFIRM_TOKEN_ENDPOINT_KEY] = result.tokenEndpoint
        savedStateHandle[CONFIRM_CODE_VERIFIER_KEY] = result.codeVerifier

        // Open browser
        _navigateToUrl.tryEmit(result.url)
      }
      fetchConfirmUrlResult.onFailure { error ->
        onConfirmFailed(error)
      }
    }

    private suspend fun handleConfirmCallback(callbackUri: String?) {
      val tokensResult =
        parseConfirmCallback(
          callbackString = callbackUri,
          redirectUri = redirectUri,
          tokenEndpointString = savedStateHandle[CONFIRM_TOKEN_ENDPOINT_KEY],
          codeVerifierString = savedStateHandle[CONFIRM_CODE_VERIFIER_KEY],
        )
      savedStateHandle.remove<String>(CONFIRM_TOKEN_ENDPOINT_KEY)
      savedStateHandle.remove<String>(CONFIRM_CODE_VERIFIER_KEY)
      tokensResult.onSuccess {
        onboardingRepository.setFinishedOnboarding(true)
        _loginFinished.tryEmit(Unit)
      }
      tokensResult.onFailure { error ->
        onConfirmFailed(error)
      }
    }

    private fun onConfirmFailed(error: Throwable) {
      Timber.e(error, "Failed to confirm VAD choices")
      _viewState.update { viewState -> viewState.copy(loading = false) }
      _loginFailed.tryEmit(Unit)
    }

    private fun onTokensFailed(error: Throwable) {
      Timber.e(error, "Failed to fetch VAD tokens")
      _viewState.update { viewState -> viewState.copy(loading = false) }
      _loginFailed.tryEmit(Unit)
    }
  }
