package nl.rijksoverheid.mgo.vad

import com.nimbusds.oauth2.sdk.token.Tokens
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.refresh.RefreshVadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class VadActivityTrackerTest {
  private val vadSessionStore = mockk<VadSessionStore>()
  private val refreshVadSession = mockk<RefreshVadSession>()

  @Test
  fun `Given no session, When interacting, Then do not refresh`() =
    runTest {
      // Given
      coEvery { vadSessionStore.get() } returns null

      // When
      vadActivityTracker(now = 2.minutes).onInteraction()

      // Then
      coVerify(exactly = 0) { refreshVadSession() }
    }

  @Test
  fun `Given session younger than one minute, When interacting, Then do not refresh`() =
    runTest {
      // Given
      givenSession()

      // When
      vadActivityTracker(now = 59.seconds).onInteraction()

      // Then
      coVerify(exactly = 0) { refreshVadSession() }
    }

  @Test
  fun `Given valid session older than one minute, When interacting, Then refresh session`() =
    runTest {
      // Given
      givenSession()
      coEvery { refreshVadSession() } returns Result.success(mockk<Tokens>())

      // When
      vadActivityTracker(now = 1.minutes).onInteraction()

      // Then
      coVerify(exactly = 1) { refreshVadSession() }
    }

  @Test
  fun `Given almost expired session, When interacting, Then do not refresh`() =
    runTest {
      // Given
      givenSession()

      // When
      vadActivityTracker(now = 14.minutes + 30.seconds).onInteraction()

      // Then
      coVerify(exactly = 0) { refreshVadSession() }
    }

  @Test
  fun `Given expired session, When interacting, Then do not refresh`() =
    runTest {
      // Given
      givenSession()

      // When
      vadActivityTracker(now = 16.minutes).onInteraction()

      // Then
      coVerify(exactly = 0) { refreshVadSession() }
    }

  @Test
  fun `Given refresh fails, When interacting twice, Then do not throw and retry on next interaction`() =
    runTest {
      // Given
      givenSession()
      coEvery { refreshVadSession() } returns Result.failure(IOException("Token call failed"))

      // When
      val vadActivityTracker = vadActivityTracker(now = 2.minutes)
      vadActivityTracker.onInteraction()
      vadActivityTracker.onInteraction()

      // Then
      coVerify(exactly = 2) { refreshVadSession() }
    }

  @Test
  fun `Given refresh in progress, When interacting again, Then do not start a second refresh`() =
    runTest {
      // Given
      givenSession()
      val refreshResult = CompletableDeferred<Result<Tokens>>()
      coEvery { refreshVadSession() } coAnswers { refreshResult.await() }
      val vadActivityTracker = vadActivityTracker(now = 2.minutes)
      launch { vadActivityTracker.onInteraction() }
      runCurrent()

      // When
      vadActivityTracker.onInteraction()
      refreshResult.complete(Result.success(mockk()))

      // Then
      coVerify(exactly = 1) { refreshVadSession() }
    }

  private fun givenSession() {
    val vadSession =
      VadSession(
        createdAt = Duration.ZERO,
        accessTokenExpiresIn = 15.minutes,
        accessToken = "access-token",
        refreshToken = "refresh-token",
      )
    coEvery { vadSessionStore.get() } returns vadSession
  }

  private fun vadActivityTracker(now: Duration) =
    VadActivityTracker(
      clock = Clock.fixed(Instant.ofEpochMilli(now.inWholeMilliseconds), ZoneOffset.UTC),
      vadSessionStore = vadSessionStore,
      refreshVadSession = refreshVadSession,
    )
}
