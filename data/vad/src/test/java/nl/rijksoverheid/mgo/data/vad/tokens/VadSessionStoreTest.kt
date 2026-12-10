package nl.rijksoverheid.mgo.data.vad.tokens

import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.environment.featureToggle.VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class VadSessionStoreTest {
  private val keyValueStore = TestKeyValueStore()
  private val clock = SettableClock(Instant.parse("2026-01-01T00:00:00Z"))
  private val featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage())
  private val store = VadSessionStore(clock = clock, keyValueStore = keyValueStore, featureToggleRepository = featureToggleRepository)

  @Test
  fun testGetReturnsNullWhenNothingIsStored() =
    runTest {
      assertNull(store.get())
    }

  @Test
  fun testStoreAndGetSession() =
    runTest {
      // When: Storing a session
      store.store(
        accessTokenExpiresIn = 30.seconds,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )

      // Then: The session is persisted
      assertEquals(storedSession(accessTokenExpiresIn = 30.seconds), store.get())
    }

  @Test
  fun testStoreUsesOverriddenAccessTokenLifetime() =
    runTest {
      // Given: The access token lifetime is overridden in the advanced settings
      featureToggleRepository.set(FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN, 90)

      // When: Storing tokens with the backend lifetime
      store.store(
        accessTokenExpiresIn = 15.minutes,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )

      // Then: The overridden lifetime is stored
      assertEquals(storedSession(accessTokenExpiresIn = 90.seconds), store.get())
    }

  @Test
  fun testStoreUsesBackendAccessTokenLifetimeWhenNotOverridden() =
    runTest {
      // Given: The backend lifetime is selected in the advanced settings
      featureToggleRepository.set(FEATURE_TOGGLE_VAD_ACCESS_TOKEN_EXPIRES_IN, VAD_ACCESS_TOKEN_EXPIRES_IN_BACKEND)

      // When: Storing tokens with the backend lifetime
      store.store(
        accessTokenExpiresIn = 15.minutes,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )

      // Then: The backend lifetime is stored
      assertEquals(storedSession(accessTokenExpiresIn = 15.minutes), store.get())
    }

  @Test
  fun testClearRemovesSession() =
    runTest {
      store.store(
        accessTokenExpiresIn = 30.seconds,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )

      store.clear()

      assertNull(store.get())
    }

  @Test
  fun testGetReturnsNullForSessionThatCannotBeDecoded() =
    runTest {
      // Given: A session stored by an older version of the app, which still persisted the state
      keyValueStore.setString(
        stringPreferencesKey("KEY_TOKENS"),
        """{"createdAt":"PT0S","accessTokenExpiresIn":"PT75S","accessToken":"a","refreshToken":"r","state":"VALID"}""",
      )

      // Then: The session is ignored instead of crashing
      assertNull(store.get())
    }

  @Test
  fun testStateIsNotPersisted() =
    runTest {
      // Given: A session that is almost expired
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()
      assertEquals(VadSessionState.ALMOST_EXPIRED, store.status.value?.state)

      // Then: Only the session itself is persisted, so the timer is the only one that knows the state
      val json = keyValueStore.getString(stringPreferencesKey("KEY_TOKENS"))!!
      assertFalse(json.contains("state"))
    }

  @Test
  fun testStatusIsNullWithoutSession() =
    runTest {
      startInit()

      assertNull(store.status.value)
    }

  @Test
  fun testInitMarksSessionThatIsAlreadyExpired() =
    runTest {
      storeSession(createdAt = 0.milliseconds)

      startInit()

      assertEquals(VadSessionState.EXPIRED, store.status.value?.state)
    }

  @Test
  fun testInitMarksSessionThatIsAlmostExpired() =
    runTest {
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)

      startInit()

      assertEquals(VadSessionState.ALMOST_EXPIRED, store.status.value?.state)
    }

  @Test
  fun testInitExpiresSessionThatIsAlreadyInTheWarningWindow() =
    runTest {
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()

      store.status.test {
        assertEquals(VadSessionState.ALMOST_EXPIRED, awaitItem()?.state)

        clock.instant = clock.instant.plusSeconds(45)
        this@runTest.advanceTimeBy(45.seconds)
        assertEquals(VadSessionState.EXPIRED, awaitItem()?.state)
      }
    }

  @Test
  fun testInitExpiresImmediatelyWhenTheClockPassesExpiryDuringTheLongWait() =
    runTest {
      store.store(
        accessTokenExpiresIn = 75.seconds,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
      startInit()

      store.status.test {
        assertEquals(VadSessionState.VALID, awaitItem()?.state)

        clock.instant = clock.instant.plusSeconds(80)
        this@runTest.advanceTimeBy(15.seconds)
        assertEquals(VadSessionState.EXPIRED, awaitItem()?.state)
      }
    }

  @Test
  fun testInitExpiresValidSessionAfterTheWarningWindow() =
    runTest {
      store.store(
        accessTokenExpiresIn = 75.seconds,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
      startInit()

      store.status.test {
        assertEquals(VadSessionState.VALID, awaitItem()?.state)

        clock.instant = clock.instant.plusSeconds(15)
        this@runTest.advanceTimeBy(15.seconds)
        assertEquals(VadSessionState.ALMOST_EXPIRED, awaitItem()?.state)

        clock.instant = clock.instant.plusSeconds(60)
        this@runTest.advanceTimeBy(1.minutes)
        assertEquals(VadSessionState.EXPIRED, awaitItem()?.state)
      }
    }

  @Test
  fun testReevaluateUpdatesStateWhenTheDelayFellBehind() =
    runTest {
      // Given: A valid session that waits 14 minutes before it is almost expired
      store.store(
        accessTokenExpiresIn = 15.minutes,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
      startInit()
      assertEquals(VadSessionState.VALID, store.status.value?.state)

      // When: The device slept for 20 minutes, so the delay did not advance
      clock.instant = clock.instant.plusSeconds(20 * 60)
      store.reevaluate()
      runCurrent()

      // Then: The session is expired right away
      assertEquals(VadSessionState.EXPIRED, store.status.value?.state)
    }

  @Test
  fun testStoreRestartsTheTimerWithTheNewSession() =
    runTest {
      // Given: A session that is almost expired
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()
      assertEquals(VadSessionState.ALMOST_EXPIRED, store.status.value?.state)

      // When: The session is refreshed
      store.store(
        accessTokenExpiresIn = 15.minutes,
        accessToken = "new-access-token",
        refreshToken = "new-refresh-token",
      )
      runCurrent()

      // Then: The new session is valid
      assertEquals(VadSessionState.VALID, store.status.value?.state)
      assertEquals("new-refresh-token", store.status.value?.session?.refreshToken)
    }

  @Test
  fun testClearRemovesStatus() =
    runTest {
      store.store(
        accessTokenExpiresIn = 15.minutes,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
      startInit()

      store.clear()
      runCurrent()

      assertNull(store.status.value)
    }

  private fun TestScope.startInit() {
    backgroundScope.launch { store.init() }
    runCurrent()
  }

  private suspend fun storeSession(createdAt: Duration) {
    keyValueStore.setString(
      stringPreferencesKey("KEY_TOKENS"),
      Json.encodeToString(
        VadSession(
          createdAt = createdAt,
          accessTokenExpiresIn = 75.seconds,
          accessToken = "access-token",
          refreshToken = "refresh-token",
        ),
      ),
    )
  }

  private fun storedSession(
    accessTokenExpiresIn: Duration = 75.seconds,
    accessToken: String = "access-token",
    refreshToken: String = "refresh-token",
  ) = VadSession(
    createdAt = clock.millis().milliseconds,
    accessTokenExpiresIn = accessTokenExpiresIn,
    accessToken = accessToken,
    refreshToken = refreshToken,
  )
}

private class SettableClock(
  var instant: Instant,
) : Clock() {
  override fun getZone(): ZoneId = ZoneOffset.UTC

  override fun withZone(zone: ZoneId?): Clock = this

  override fun instant(): Instant = instant
}
