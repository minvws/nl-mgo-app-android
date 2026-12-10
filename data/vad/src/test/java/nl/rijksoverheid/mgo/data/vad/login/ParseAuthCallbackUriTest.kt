package nl.rijksoverheid.mgo.data.vad.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ParseAuthCallbackUriTest {
  private val parseAuthCallbackUri = ParseAuthCallbackUri()

  @Test
  fun testInvokeSuccess() {
    // Given: A callback with matching state
    val result = parseAuthCallbackUri("mgo://app/login?code=auth-code&state=state", "state")

    // Then: The authorization code is returned
    assertTrue(result.isSuccess)
    assertEquals("auth-code", result.getOrThrow())
  }

  @Test
  fun testInvokeStateMismatch() {
    // Given: A callback whose state does not match the pending login
    val result = parseAuthCallbackUri("mgo://app/login?code=auth-code&state=other", "state")

    // Then: The state check fails
    assertTrue(result.isFailure)
    assertEquals("Authorization state mismatch", result.exceptionOrNull()?.message)
  }

  @Test
  fun testInvokeAuthError() {
    // Given: The identity provider returned an error with matching state
    val result = parseAuthCallbackUri("mgo://app/login?error=access_denied&state=state", "state")

    // Then: The OAuth error is returned
    assertTrue(result.isFailure)
    val error = result.exceptionOrNull()
    assertTrue(error is IOException)
    assertTrue(error!!.message!!.startsWith("Auth callback failed:"))
  }
}
