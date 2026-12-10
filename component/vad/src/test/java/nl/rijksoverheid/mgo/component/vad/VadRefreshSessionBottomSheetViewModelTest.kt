package nl.rijksoverheid.mgo.component.vad

import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.nimbusds.oauth2.sdk.token.Tokens
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.data.vad.logout.LogoutVadSession
import nl.rijksoverheid.mgo.data.vad.refresh.RefreshVadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.environment.featureToggle.FeatureToggleRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class VadRefreshSessionBottomSheetViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val keyValueStore = TestKeyValueStore()
  private val clock = SettableClock(Instant.parse("2026-01-01T00:01:00Z"))
  private val featureToggleRepository = FeatureToggleRepository(MemoryMgoKeyValueStorage())
  private val store = VadSessionStore(clock = clock, keyValueStore = keyValueStore, featureToggleRepository = featureToggleRepository)
  private val refreshVadSession = mockk<RefreshVadSession>()

  // Like the real logout, always removes the local session
  private val logoutVadSession =
    mockk<LogoutVadSession> {
      coEvery { this@mockk.invoke() } coAnswers {
        store.clear()
        Result.success(Unit)
      }
    }

  @Test
  fun testRemainingUsesTheWarningWindowForFreshTokens() =
    runTest {
      store.store(
        accessTokenExpiresIn = 75.seconds,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
      startInit()

      val viewModel = viewModel()
      val state = viewModel.viewState.value

      assertNotNull(state.expiresAt)
      assertFalse(state.visible)
      assertEquals(1.minutes, state.total)
      assertEquals(1.minutes, remainingUntil(state.expiresAt!!, clock.millis().milliseconds, state.total))
    }

  @Test
  fun testRemainingSubtractsTimeAlreadyElapsed() =
    runTest {
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()

      val viewModel = viewModel()
      val state = viewModel.viewState.value

      assertNotNull(state.expiresAt)
      assertTrue(state.visible)
      assertEquals(45.seconds, remainingUntil(state.expiresAt!!, clock.millis().milliseconds, state.total))

      clock.instant = clock.instant.plusSeconds(15)
      assertEquals(30.seconds, remainingUntil(state.expiresAt, clock.millis().milliseconds, state.total))
    }

  @Test
  fun testRemainingIsZeroAfterExpiry() =
    runTest {
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()

      val viewModel = viewModel()
      val state = viewModel.viewState.value

      clock.instant = clock.instant.plusSeconds(50)
      assertNotNull(state.expiresAt)
      assertEquals(Duration.ZERO, remainingUntil(state.expiresAt!!, clock.millis().milliseconds, state.total))
    }

  @Test
  fun testExpiredTokensLogOutOnce() =
    runTest {
      startInit()
      val viewModel = viewModel()

      viewModel.loggedOut.test {
        storeSession(createdAt = clock.millis().milliseconds - 80.seconds)
        runCurrent()
        awaitItem()
        assertNull(keyValueStore.getString(stringPreferencesKey("KEY_TOKENS")))
        viewModel.logOut()
        expectNoEvents()
      }

      assertFalse(viewModel.viewState.value.visible)
      coVerify(exactly = 1) { logoutVadSession() }
    }

  @Test
  fun testLogOutClearsTheSessionAfterTheSheetCloses() =
    runTest {
      startInit()
      val viewModel = viewModel()
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      runCurrent()
      assertTrue(viewModel.viewState.value.visible)

      viewModel.loggedOut.test {
        viewModel.logOut()
        expectNoEvents()
        assertNotNull(keyValueStore.getString(stringPreferencesKey("KEY_TOKENS")))

        coVerify(exactly = 0) { logoutVadSession() }

        viewModel.onSheetHidden()
        awaitItem()
        assertNull(keyValueStore.getString(stringPreferencesKey("KEY_TOKENS")))
        coVerify(exactly = 1) { logoutVadSession() }

        viewModel.onSheetHidden()
        expectNoEvents()
      }

      assertFalse(viewModel.viewState.value.visible)
    }

  @Test
  fun testStayLoggedInHidesTheSheetWhenTheNewSessionIsStored() =
    runTest {
      // Given: The sheet is visible because the session is almost expired
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()
      val viewModel = viewModel()
      assertTrue(viewModel.viewState.value.visible)
      coEvery { refreshVadSession() } coAnswers {
        store.store(accessTokenExpiresIn = 15.minutes, accessToken = "new-access-token", refreshToken = "new-refresh-token")
        Result.success(mockk())
      }

      // When: Choosing to stay logged in
      viewModel.stayLoggedIn()
      runCurrent()

      // Then: The new session is valid, so the sheet is hidden
      coVerify(exactly = 1) { refreshVadSession() }
      assertFalse(viewModel.viewState.value.visible)
      assertFalse(viewModel.viewState.value.refreshLoading)
      assertFalse(viewModel.viewState.value.showError)
    }

  @Test
  fun testStayLoggedInShowsErrorWhenTheRefreshFails() =
    runTest {
      // Given: The sheet is visible because the session is almost expired
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()
      val viewModel = viewModel()
      coEvery { refreshVadSession() } returns Result.failure(IOException("Token call failed"))

      // When: Choosing to stay logged in
      viewModel.stayLoggedIn()
      runCurrent()

      // Then: An error is shown and the sheet stays visible
      assertTrue(viewModel.viewState.value.visible)
      assertFalse(viewModel.viewState.value.refreshLoading)
      assertTrue(viewModel.viewState.value.showError)
    }

  @Test
  fun testStayLoggedInTwiceOnlyRefreshesOnce() =
    runTest {
      // Given: The sheet is visible and the refresh takes a while
      storeSession(createdAt = clock.millis().milliseconds - 30.seconds)
      startInit()
      val viewModel = viewModel()
      val refreshResult = CompletableDeferred<Result<Tokens>>()
      coEvery { refreshVadSession() } coAnswers { refreshResult.await() }

      // When: Tapping stay logged in twice before the refresh finishes
      viewModel.stayLoggedIn()
      viewModel.stayLoggedIn()
      runCurrent()
      refreshResult.complete(Result.failure(IOException("Token call failed")))
      runCurrent()

      // Then: Only one refresh was started
      coVerify(exactly = 1) { refreshVadSession() }
      assertTrue(viewModel.viewState.value.showError)
    }

  private fun TestScope.startInit() {
    backgroundScope.launch { store.init() }
    runCurrent()
  }

  private fun viewModel() =
    VadRefreshSessionBottomSheetViewModel(
      vadSessionStore = store,
      refreshVadSession = refreshVadSession,
      logoutVadSession = logoutVadSession,
      clock = clock,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )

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
}

private class SettableClock(
  var instant: Instant,
) : Clock() {
  override fun getZone(): ZoneId = ZoneOffset.UTC

  override fun withZone(zone: ZoneId?): Clock = this

  override fun instant(): Instant = instant
}
