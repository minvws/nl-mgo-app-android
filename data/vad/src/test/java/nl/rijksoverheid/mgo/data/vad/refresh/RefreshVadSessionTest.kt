package nl.rijksoverheid.mgo.data.vad.refresh

import com.nimbusds.oauth2.sdk.token.Tokens
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.data.vad.discovery.FetchDiscovery
import nl.rijksoverheid.mgo.data.vad.tokens.VadSession
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.URI
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class RefreshVadSessionTest {
  private val tokenEndpoint = URI("https://vad.example/token")
  private val vadSessionStore = mockk<VadSessionStore>()
  private val fetchDiscovery = mockk<FetchDiscovery>()
  private val refreshTokens = mockk<RefreshTokens>()
  private val refreshVadSession =
    RefreshVadSession(
      vadSessionStore = vadSessionStore,
      fetchDiscovery = fetchDiscovery,
      refreshTokens = refreshTokens,
    )

  @Test
  fun testInvokeRefreshesWithTheStoredRefreshToken() =
    runTest {
      // Given: A stored session and a working discovery
      coEvery { vadSessionStore.get() } returns session(refreshToken = "refresh-token")
      givenDiscoverySucceeds()
      val tokens = mockk<Tokens>()
      coEvery { refreshTokens.invoke(any(), any()) } returns Result.success(tokens)

      // When: Refreshing the session
      val result = refreshVadSession()

      // Then: The stored refresh token is used
      assertEquals(tokens, result.getOrNull())
      coVerify(exactly = 1) { refreshTokens.invoke(refreshToken = "refresh-token", tokenEndpoint = tokenEndpoint) }
    }

  @Test
  fun testInvokeFailsWithoutSession() =
    runTest {
      // Given: No stored session
      coEvery { vadSessionStore.get() } returns null

      // When: Refreshing the session
      val result = refreshVadSession()

      // Then: A failure is returned without calling the backend
      assertTrue(result.exceptionOrNull() is IllegalStateException)
      coVerify(exactly = 0) { refreshTokens.invoke(any(), any()) }
    }

  @Test
  fun testInvokeFailsWhenDiscoveryFails() =
    runTest {
      // Given: Discovery fails
      coEvery { vadSessionStore.get() } returns session(refreshToken = "refresh-token")
      every { fetchDiscovery.invoke() } returns Result.failure(IOException("Discovery failed"))

      // When: Refreshing the session
      val result = refreshVadSession()

      // Then: The discovery error is returned
      assertTrue(result.exceptionOrNull() is IOException)
      coVerify(exactly = 0) { refreshTokens.invoke(any(), any()) }
    }

  @Test
  fun testConcurrentRefreshUsesTheRefreshTokenOfThePreviousRefresh() =
    runTest {
      // Given: The first refresh is still running
      coEvery { vadSessionStore.get() } returns session(refreshToken = "first-refresh-token")
      givenDiscoverySucceeds()
      val firstResult = CompletableDeferred<Result<Tokens>>()
      coEvery { refreshTokens.invoke(refreshToken = "first-refresh-token", any()) } coAnswers { firstResult.await() }
      coEvery { refreshTokens.invoke(refreshToken = "second-refresh-token", any()) } returns Result.success(mockk())
      val first = async { refreshVadSession() }
      runCurrent()

      // When: A second refresh starts and the first one stores a new refresh token
      val second = async { refreshVadSession() }
      runCurrent()
      coEvery { vadSessionStore.get() } returns session(refreshToken = "second-refresh-token")
      firstResult.complete(Result.success(mockk()))
      first.await()
      second.await()

      // Then: The second refresh waited and used the new refresh token
      coVerify(exactly = 1) { refreshTokens.invoke(refreshToken = "first-refresh-token", any()) }
      coVerify(exactly = 1) { refreshTokens.invoke(refreshToken = "second-refresh-token", any()) }
    }

  private fun givenDiscoverySucceeds() {
    val discovery = mockk<OIDCProviderMetadata>()
    every { discovery.tokenEndpointURI } returns tokenEndpoint
    every { fetchDiscovery.invoke() } returns Result.success(discovery)
  }

  private fun session(refreshToken: String) =
    VadSession(
      createdAt = Duration.ZERO,
      accessTokenExpiresIn = 15.minutes,
      accessToken = "access-token",
      refreshToken = refreshToken,
    )
}
