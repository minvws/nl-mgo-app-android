package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.interoplab.auth.GetInteroplabAuthUrl
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.vad.wub.FetchWub
import nl.rijksoverheid.mgo.feature.localisation.manual.vad.FetchCreateUrl
import nl.rijksoverheid.mgo.feature.localisation.manual.vad.ParseCallback
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import timber.log.Timber
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Named
import kotlin.time.Duration.Companion.milliseconds

private const val TOKEN_ENDPOINT_KEY = "TOKEN_ENDPOINT_KEY"
private const val CODE_VERIFIER_KEY = "CODE_VERIFIER_KEY"

@HiltViewModel
class ManualLocalisationScreenViewModel
  @Inject
  constructor(
    private val savedStateHandle: SavedStateHandle,
    private val organizationRepository: OrganizationRepository,
    private val getInteroplabAuthUrl: GetInteroplabAuthUrl,
    private val fetchCreateUrl: FetchCreateUrl,
    private val parseCallback: ParseCallback,
    private val fetchWub: FetchWub,
    @param:Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    environmentRepository: EnvironmentRepository,
  ) : ViewModel() {
    private val redirectUri = URI.create("${environmentRepository.getEnvironment().deeplinkHost}://app/login")
    private var searchJob: Job? = null
    private val _viewState = MutableStateFlow(ManualLocalisationScreenViewState.initialState)

    private val _navigateToUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val navigateToUrl = _navigateToUrl.asSharedFlow()

    private val _showError = MutableSharedFlow<Throwable>(extraBufferCapacity = 1)
    val showError = _showError.asSharedFlow()

    val viewState = _viewState.asStateFlow()

    private val _onOrganizationsAdded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val onOrganizationsAdded = _onOrganizationsAdded.asSharedFlow()

    init {
      viewModelScope.launch(ioDispatcher) {
        val organizations =
          organizationRepository
            .getSaved(context = ioDispatcher)
            .first()
        _viewState.update { viewState -> viewState.copy(savedOrganizations = organizations) }
      }
    }

    fun search(query: String) {
      searchJob?.cancel()
      _viewState.update { viewState -> viewState.copy(query = query) }
      searchJob =
        viewModelScope.launch(ioDispatcher) {
          // Only start searching if the user types more than two characters
          if (query.length <= 2) {
            _viewState.update { viewState -> viewState.copy(loading = false, searchedOrganizations = null, error = null) }
            return@launch
          }

          // Keep previous results visible so the list can animate to the next query
          _viewState.update { viewState -> viewState.copy(loading = true, error = null) }

          // Delay so that UI does not get updated on every keypress
          delay(100.milliseconds)

          val synced = organizationRepository.organizationsSynced.first { synced -> synced != Result.success(false) }
          val result =
            if (synced.isFailure) {
              organizationRepository.sync()
            } else {
              synced
            }

          // Result success
          if (result.isSuccess) {
            // Search for organizations
            val organizations = organizationRepository.search(query = query, context = ioDispatcher).first()
            _viewState.update { viewState ->
              viewState.copy(
                loading = false,
                error = null,
                searchedOrganizations = organizations,
              )
            }
          }

          // Result error
          result.exceptionOrNull()?.let { error ->
            if (error is IOException) {
              // Client error
              _viewState.update { viewState ->
                viewState.copy(loading = false, searchedOrganizations = null, error = ManualLocalisationScreenViewState.Error.Client)
              }
            } else {
              // Server error
              _viewState.update { viewState ->
                viewState.copy(loading = false, searchedOrganizations = null, error = ManualLocalisationScreenViewState.Error.Server)
              }
            }
          }
        }
    }

    fun onSelectOrganization(
      organization: MgoOrganization,
      selected: Boolean,
    ) {
      viewModelScope.launch {
        _viewState.update { viewState ->
          val updatedOrganizations = viewState.savedOrganizations?.toMutableList() ?: mutableListOf()
          if (selected) {
            updatedOrganizations.add(organization)
          } else {
            updatedOrganizations.remove(organization)
          }
          viewState.copy(savedOrganizations = updatedOrganizations.toList())
        }
      }
    }

    fun onAddOrganizations() {
      viewModelScope.launch(ioDispatcher) {
        val organizations = _viewState.value.savedOrganizations ?: listOf()
        val fetchCreateUrlResult = fetchCreateUrl(redirectUri = redirectUri, organizations = organizations)
        fetchCreateUrlResult.onSuccess { result ->
          // Save data to survive process death. This can happen when we leave the app to open the browser.
          // We need this data later when you come back to the app.
          savedStateHandle[TOKEN_ENDPOINT_KEY] = result.tokenEndpoint
          savedStateHandle[CODE_VERIFIER_KEY] = result.codeVerifier

          // Open browser
          _navigateToUrl.tryEmit(result.url)
        }
        fetchCreateUrlResult.onFailure { error ->
          Timber.e(error, "Something went wrong")

          // Show error
          _showError.tryEmit(error)
        }
      }
    }

    fun handleCallback(callbackString: String?) {
      viewModelScope.launch(ioDispatcher) {
        val tokensResult =
          parseCallback(
            callbackString = callbackString,
            redirectUri = redirectUri,
            tokenEndpointString = savedStateHandle[TOKEN_ENDPOINT_KEY],
            codeVerifierString = savedStateHandle[CODE_VERIFIER_KEY],
          )
        tokensResult.onSuccess { tokens ->
          Timber.d("Received access token from VAD: ${tokens.accessToken.value}")

          // Temporary get WUB here for development purposes
          val wubResult = fetchWub.invoke()
          wubResult.onSuccess {
            Timber.v("VAD Fetched Wub amount: " + it.wubs.size)
          }
          wubResult.onFailure {
            Timber.e(it, "VAD Failed to fetch WUB")
          }

          onAddSavedOrganizations()
        }
        tokensResult.onFailure { error ->
          _showError.tryEmit(error)
        }
      }
    }

    private suspend fun handleInteroplabOrganization(organization: MgoOrganization) {
      val urlResult = getInteroplabAuthUrl.invoke(organization)
      urlResult.onSuccess { url ->
        _navigateToUrl.tryEmit(url)
      }
    }

    private fun onAddSavedOrganizations() {
      val savedOrganizations = _viewState.value.savedOrganizations ?: listOf()
      for (organization in savedOrganizations) {
        organizationRepository.save(organization.id)
      }
      _onOrganizationsAdded.tryEmit(Unit)
    }
  }
