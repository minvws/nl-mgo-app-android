package nl.rijksoverheid.mgo.data.vad.refresh

import com.nimbusds.oauth2.sdk.token.Tokens
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Refreshes the persisted VAD session. This is the only place that should refresh the session, so that two refreshes
 * never run at the same time and never use the same refresh token twice.
 */
@Singleton
class RefreshVadSession
  @Inject
  constructor(
    private val vadSessionStore: VadSessionStore,
    private val fetchDiscovery: FetchDiscovery,
    private val refreshTokens: RefreshTokens,
  ) {
    private val mutex = Mutex()

    suspend operator fun invoke(): Result<Tokens> =
      mutex.withLock {
        // Read the session inside the lock, so a refresh that waited uses the refresh token of the previous refresh
        val session = vadSessionStore.get() ?: return Result.failure(IllegalStateException("No VAD session to refresh"))
        val discovery = fetchDiscovery.invoke().getOrElse { error -> return Result.failure(error) }
        refreshTokens.invoke(refreshToken = session.refreshToken, tokenEndpoint = discovery.tokenEndpointURI)
      }
  }
