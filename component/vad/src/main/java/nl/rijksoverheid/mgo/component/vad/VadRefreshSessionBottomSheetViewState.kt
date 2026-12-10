package nl.rijksoverheid.mgo.component.vad

import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import kotlin.time.Duration

data class VadRefreshSessionBottomSheetViewState(
  val visible: Boolean = false,
  val refreshLoading: Boolean = false,
  val showError: Boolean = false,
  val expiresAt: Duration? = null,
  val total: Duration = VadSessionStore.ALMOST_EXPIRED_DURATION,
)

internal fun remainingUntil(
  expiresAt: Duration,
  now: Duration,
  total: Duration,
): Duration = (expiresAt - now).coerceIn(Duration.ZERO, total)
