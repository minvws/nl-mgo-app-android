package nl.rijksoverheid.mgo.vad

import kotlinx.coroutines.sync.Mutex
import nl.rijksoverheid.mgo.data.vad.refresh.RefreshVadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionState
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes

@Singleton
class VadActivityTracker
  @Inject
  constructor(
    @Named("systemUTC") private val clock: Clock,
    private val vadSessionStore: VadSessionStore,
    private val refreshVadSession: RefreshVadSession,
  ) {
    companion object {
      private val REFRESH_AFTER = 1.minutes
    }

    private val refreshMutex = Mutex()

    suspend fun onInteraction() {
      // skip if a refresh is already in progress
      if (!refreshMutex.tryLock()) return
      try {
        val vadSession = vadSessionStore.get() ?: return
        if (vadSession.elapsed(clock) < REFRESH_AFTER || vadSession.state(clock) != VadSessionState.VALID) return

        refreshVadSession()
          .onSuccess { Timber.d("VAD Session automatically refreshed") }
          .onFailure { error -> Timber.e(error, "VAD Session automatic refresh failed") }
      } finally {
        refreshMutex.unlock()
      }
    }
  }
