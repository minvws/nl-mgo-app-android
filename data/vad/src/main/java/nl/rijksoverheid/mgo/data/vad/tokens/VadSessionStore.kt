package nl.rijksoverheid.mgo.data.vad.tokens

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.KeyValueStore
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Singleton
class VadSessionStore
  @Inject
  constructor(
    @Named("systemUTC") private val clock: Clock,
    @Named("secureKeyValueStore") private val keyValueStore: KeyValueStore,
    private val featureToggleRepository: FeatureToggleRepository,
  ) {
    companion object {
      private val KEY_SESSION = stringPreferencesKey("KEY_TOKENS")
      val ALMOST_EXPIRED_DURATION = 1.minutes
    }

    private val json = Json.Default

    private val _status = MutableStateFlow<VadSessionStatus?>(null)

    /**
     * The current session and its state, or null if there is no session. Only updated while [init] is running.
     */
    val status: StateFlow<VadSessionStatus?> = _status.asStateFlow()

    private val reevaluate = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * Keeps [status] up to date with the persisted session and the current time.
     */
    suspend fun init() {
      combine(observe(), reevaluate.onStart { emit(Unit) }) { session, _ -> session }
        .collectLatest { session ->
          if (session == null) {
            _status.value = null
            return@collectLatest
          }
          while (true) {
            val state = session.state(clock)
            _status.value = VadSessionStatus(session = session, state = state)
            when (state) {
              // Nothing changes anymore once the session is expired
              VadSessionState.EXPIRED -> break
              // Wait out the remaining time
              VadSessionState.ALMOST_EXPIRED -> delay(session.remaining(clock))
              // Wait until the session is almost expired
              VadSessionState.VALID -> delay(session.remaining(clock) - ALMOST_EXPIRED_DURATION)
            }
          }
        }
    }

    /**
     * Recalculates [status] from the current time. Call this when the app returns to the foreground, because the
     * delays in [init] do not advance while the device is asleep.
     */
    fun reevaluate() {
      reevaluate.tryEmit(Unit)
    }

    /**
     * Persist the session on disk.
     */
    suspend fun store(
      accessTokenExpiresIn: Duration,
      accessToken: String,
      refreshToken: String,
    ) {
      val session =
        VadSession(
          createdAt = clock.millis().milliseconds,
          accessTokenExpiresIn = resolveAccessTokenExpiresIn(accessTokenExpiresIn),
          accessToken = accessToken,
          refreshToken = refreshToken,
        )
      keyValueStore.setString(KEY_SESSION, json.encodeToString(session))
    }

    /**
     * Get the session that is persisted on disk.
     */
    suspend fun get(): VadSession? = observe().first()

    /**
     * Clear the session persisted on disk.
     */
    suspend fun clear() = keyValueStore.removeString(KEY_SESSION)

    private fun observe(): Flow<VadSession?> =
      keyValueStore.observeString(KEY_SESSION).map { jsonString ->
        jsonString?.let(::decode)
      }

    private fun decode(jsonString: String): VadSession? =
      try {
        json.decodeFromString<VadSession>(jsonString)
      } catch (e: IllegalArgumentException) {
        // A session stored by an older version of the app cannot be used anymore
        Timber.e(e, "VAD session could not be decoded")
        null
      }

    /**
     * Returns the access token lifetime from the backend, unless it is overridden in the advanced settings.
     */
    private fun resolveAccessTokenExpiresIn(accessTokenExpiresIn: Duration): Duration {
      val overrideSeconds = featureToggleRepository.get(FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN).value
      return if (overrideSeconds > 0) overrideSeconds.seconds else accessTokenExpiresIn
    }
  }
