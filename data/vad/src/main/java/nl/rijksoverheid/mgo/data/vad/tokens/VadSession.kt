package nl.rijksoverheid.mgo.data.vad.tokens

import kotlinx.serialization.Serializable
import java.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The VAD session that is persisted on disk. The [VadSessionState] is not persisted, because it only depends on the
 * current time. Use [state] to calculate it.
 */
@Serializable
data class VadSession(
  val createdAt: Duration,
  val accessTokenExpiresIn: Duration,
  val accessToken: String,
  val refreshToken: String,
) {
  /**
   * The moment the access token expires, as a duration since the epoch.
   */
  val expiresAt: Duration
    get() = createdAt + accessTokenExpiresIn

  /**
   * The time that has passed since this session was created.
   */
  fun elapsed(clock: Clock): Duration = clock.millis().milliseconds - createdAt

  /**
   * The time left until this session expires. Negative when the session is already expired.
   */
  fun remaining(clock: Clock): Duration = expiresAt - clock.millis().milliseconds

  /**
   * The state of this session at the current time.
   */
  fun state(clock: Clock): VadSessionState {
    val remaining = remaining(clock)
    return when {
      remaining <= Duration.ZERO -> VadSessionState.EXPIRED
      remaining <= VadSessionStore.ALMOST_EXPIRED_DURATION -> VadSessionState.ALMOST_EXPIRED
      else -> VadSessionState.VALID
    }
  }
}

/**
 * A [VadSession] together with its [VadSessionState] at the moment it was emitted.
 */
data class VadSessionStatus(
  val session: VadSession,
  val state: VadSessionState,
)
