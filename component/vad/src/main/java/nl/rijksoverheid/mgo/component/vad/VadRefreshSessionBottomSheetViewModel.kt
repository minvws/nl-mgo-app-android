package nl.rijksoverheid.mgo.component.vad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.data.vad.logout.LogoutVadSession
import nl.rijksoverheid.mgo.data.vad.refresh.RefreshVadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionState
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class VadRefreshSessionBottomSheetViewModel
  @Inject
  constructor(
    private val vadSessionStore: VadSessionStore,
    private val refreshVadSession: RefreshVadSession,
    private val logoutVadSession: LogoutVadSession,
    @Named("systemUTC") private val clock: Clock,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    private val _viewState = MutableStateFlow(VadRefreshSessionBottomSheetViewState())
    val viewState = _viewState.asStateFlow()

    private val _loggedOut = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val loggedOut = _loggedOut.asSharedFlow()

    private var loggingOut = false
    private var awaitSheetHide = false

    init {
      viewModelScope.launch {
        vadSessionStore.status.collectLatest { status ->
          when (status?.state) {
            null -> {
              // If no VAD session currently exists, do not show the sheet
              _viewState.update { it.copy(expiresAt = null, visible = false) }
            }

            VadSessionState.VALID -> {
              // If the VAD session is currently valid, do not show the sheet
              loggingOut = false
              Timber.d("VAD Tokens valid for: ${status.session.remaining(clock)}")
              _viewState.update {
                it.copy(
                  expiresAt = status.session.expiresAt,
                  visible = false,
                  refreshLoading = false,
                  showError = false,
                )
              }
            }

            VadSessionState.ALMOST_EXPIRED -> {
              // If the VAD session is almost expired, show the sheet
              Timber.d("VAD Tokens almost expired")
              _viewState.update { it.copy(expiresAt = status.session.expiresAt, visible = true) }
            }

            VadSessionState.EXPIRED -> {
              // If the VAD session is expired, close the sheet and log the user out
              Timber.d("VAD Tokens expired")
              _viewState.update { it.copy(expiresAt = status.session.expiresAt) }
              logOut()
            }
          }
        }
      }
    }

    fun stayLoggedIn() {
      // Ignore a second tap while the session is already refreshing
      if (_viewState.value.refreshLoading) return
      // Show that the vad session is currently refreshing
      _viewState.update { it.copy(refreshLoading = true) }
      viewModelScope.launch(ioDispatcher) {
        // On success the new session becomes valid, which hides the sheet
        refreshVadSession().onFailure { error ->
          // Show error if VAD session refresh failed
          Timber.e(error, "VAD Tokens refresh failed")
          _viewState.update { it.copy(refreshLoading = false, showError = true) }
        }
      }
    }

    fun logOut() {
      if (loggingOut) return
      loggingOut = true
      val sheetWasVisible = _viewState.value.visible
      _viewState.update { it.copy(visible = false, refreshLoading = false, showError = false) }
      if (sheetWasVisible) {
        // The sheet animates closed and then calls onSheetHidden.
        awaitSheetHide = true
      } else {
        finishLogOut()
      }
    }

    fun onSheetHidden() {
      if (!awaitSheetHide) return
      awaitSheetHide = false
      finishLogOut()
    }

    private fun finishLogOut() {
      viewModelScope.launch(ioDispatcher) {
        // Ends the session at the VAD. The local session is always removed, also when this fails.
        logoutVadSession().onFailure { error -> Timber.w(error, "VAD logout failed") }
        _loggedOut.emit(Unit)
      }
    }
  }
