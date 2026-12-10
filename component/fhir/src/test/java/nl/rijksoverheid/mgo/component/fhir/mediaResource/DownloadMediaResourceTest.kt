package nl.rijksoverheid.mgo.component.fhir.mediaResource

import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

internal class DownloadMediaResourceTest {
  @get:Rule
  val testServerRule = TestServerRule()
  private val testServer = testServerRule.testServer

  private val interoplabAccessToken = InteroplabAccessToken(MemoryMgoKeyValueStorage())

  private val usecase by lazy {
    DownloadMediaResource(
      dvaApiBaseUrl = testServer.url(),
      okHttpClient = OkHttpClient(),
      interoplabAccessToken = interoplabAccessToken,
    )
  }

  @Test
  fun testHeaders() {
    // Given: A successful response
    testServer.enqueueJson("gatewayResponse.json")

    // When: Calling invoke
    usecase.invoke(dataServiceId = "1", medmijId = "2", mediaResourceUrl = "3")

    // Then: Exactly the expected headers are sent
    val request = testServer.getRequest()
    assertEquals(9, request?.headers?.size)
    assertEquals("1", request?.headers?.get("X-MGO-DATASERVICE-ID"))
    assertEquals("2", request?.headers?.get("X-MGO-HEALTHCARE-MEDMIJ-ID"))
    assertEquals("3", request?.headers?.get("X-MGO-MEDIA-RESOURCE-URL"))
    assertNotNull(request?.headers?.get("X-Correlation-ID"))
    assertNull(request?.headers?.get("X-MGO-ACCESS-TOKEN"))
  }

  @Test
  fun testHeaderInteropLab() {
    // Given: Interoplab access token saved
    interoplabAccessToken.save(accessToken = "123")

    // Given: A successful response
    testServer.enqueueJson("gatewayResponse.json")

    // When: Calling invoke with interoplab medmij id
    usecase.invoke(
      dataServiceId = "1",
      medmijId = "medmij.ontwikkel.verplicht.interoplab",
      mediaResourceUrl = "3",
    )

    // Then: Access token header is sent
    val request = testServer.getRequest()
    assertEquals(10, request?.headers?.size)
    assertEquals("123", request?.headers?.get("X-MGO-ACCESS-TOKEN"))
    assertNotNull(request?.headers?.get("X-Correlation-ID"))
  }

  @Test
  fun testResponseSuccess() {
    // Given: A successful response
    testServer.enqueueJson("gatewayResponse.json")

    // When: Calling invoke
    val response = usecase.invoke(dataServiceId = "1", medmijId = "2", mediaResourceUrl = "3")

    // Then: Response is success
    assertTrue(response.isSuccess)
  }

  @Test
  fun testResponseFailure() {
    // Given: A failed response
    testServer.enqueue500()

    // When: Calling invoke
    val response = usecase.invoke(dataServiceId = "1", medmijId = "2", mediaResourceUrl = "3")

    // Then: Response is failure
    assertTrue(response.isFailure)
  }
}
