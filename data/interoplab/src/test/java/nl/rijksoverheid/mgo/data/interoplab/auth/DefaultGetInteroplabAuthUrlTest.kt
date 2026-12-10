package nl.rijksoverheid.mgo.data.interoplab.auth

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.framework.environment.TestEnvironmentRepository
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal class DefaultGetInteroplabAuthUrlTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val json = Json.Default

  private val usecase by lazy {
    DefaultGetInteroplabAuthUrl(
      okHttpClient = OkHttpClient(),
      dvaApiBaseUrl = testServer.url(),
      environmentRepository = TestEnvironmentRepository(),
    )
  }

  @Test
  fun testSuccess() =
    runTest {
      // Given: Server returns response with url
      val responseBody = GetStateResponseBody("https://www.google.com")
      val responseBodyString = json.encodeToString(responseBody)
      testServer.enqueueJson(responseBodyString)

      // When: Calling invoke
      val result = usecase.invoke(organization = TEST_MGO_ORGANIZATION)

      // Then: Url is returned
      assertEquals(result.getOrNull(), "https://www.google.com")
    }
}
