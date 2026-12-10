package nl.rijksoverheid.mgo.data.fhir

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.mockk.InternalPlatformDsl.toStr
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import nl.rijksoverheid.mgo.framework.fhir.FhirVersion
import nl.rijksoverheid.mgo.framework.storage.bytearray.MemoryMgoByteArrayStorage
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MemoryMgoKeyValueStorage
import nl.rijksoverheid.mgo.framework.test.readResourceFile
import nl.rijksoverheid.mgo.framework.test.rules.TestServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class DefaultFhirRepositoryTest {
  @get:Rule
  val testServerRule = TestServerRule()

  private val clock = Clock.fixed(Instant.parse("2000-01-01T10:01:00.00Z"), ZoneOffset.UTC)
  private val okHttpClient = OkHttpClient.Builder().build()
  private val testServer = testServerRule.testServer
  private val fileStorage = MemoryMgoByteArrayStorage()

  private val interoplabAccessToken: InteroplabAccessToken = InteroplabAccessToken(MemoryMgoKeyValueStorage())
  private lateinit var context: Context
  private lateinit var repository: DefaultFhirRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    repository =
      DefaultFhirRepository(
        okHttpClient = okHttpClient,
        mgoByteArrayStorage = fileStorage,
        dvaApiBaseUrl = testServerRule.testServer.url(),
        interoplabAccessToken = interoplabAccessToken,
        clock = clock,
      )
  }

  @Test
  fun testHeaders() =
    runTest {
      // Given: Request success
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)

      // When: Calling fetch
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationMedmijId = "medmij_1",
          dataServiceId = "1",
          endpointId = "alcoholUse",
          resourceEndpoint = "https://www.google.com",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
          organizationName = "Tandarts Tandje Erbij",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Then: Request has expected headers set
      val request = testServer.getRequest()
      assertEquals("1", request?.headers?.get("X-MGO-DATASERVICE-ID"))
      assertEquals("medmij_1", request?.headers?.get("X-MGO-HEALTHCARE-MEDMIJ-ID"))
      assertEquals("https://www.google.com", request?.headers?.get("X-MGO-DVA-TARGET"))
      assertEquals("application/fhir+json; fhirVersion=3.0", request?.headers?.get("Accept"))
      assertNotNull(request?.headers?.get("X-Correlation-ID"))
      assertNull(request?.headers?.get("X-MGO-ACCESS-TOKEN"))
    }

  @Test
  fun testHeaderInteropLab() =
    runTest {
      // Given: Interoplab access token saved
      interoplabAccessToken.save(accessToken = "123")

      // Given: Request success
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)

      // When: Calling fetch
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationMedmijId = "medmij.ontwikkel.verplicht.interoplab",
          dataServiceId = "1",
          endpointId = "alcoholUse",
          resourceEndpoint = "https://www.google.com",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
          organizationName = "Tandarts Tandje Erbij",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Then: Access token header is set on FHIR fetch
      val request = testServer.getRequest()
      assertEquals("123", request?.headers?.get("X-MGO-ACCESS-TOKEN"))
    }

  @Test
  fun testFetchSuccess() =
    runTest {
      // Given: Request success
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)

      // When: Calling fetch
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "medmij_1",
          dataServiceId = "1",
          endpointId = "alcoholUse",
          resourceEndpoint = "https://www.google.com",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Fhir response is stored
      val expectedStored = fileStorage.get("1/1/alcoholUse.json")
      assertEquals(expectedStored, fileStorage.get("1/1/alcoholUse.json"))

      // Fhir response is emitted in flow and can be observed
      repository.observe(fhirRequest).test {
        val expectedEmit =
          FhirResponse.Success(
            request = fhirRequest,
            cacheKey = "1/1/alcoholUse.json",
            profiles = setOf("http://nictiz.nl/fhir/StructureDefinition/zib-AlcoholUse"),
          )
        assertEquals(expectedEmit, awaitItem())
      }
    }

  @Test
  fun testFetchSuccessCached() =
    runTest {
      // Given: Request success
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)

      // Given: Alcohol use already stored
      fileStorage.save(name = "1/1/alcoholUse.json", content = alcoholUseJson.toByteArray())

      // When: Calling fetch with forceRefresh set to false
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "medmij_1",
          dataServiceId = "1",
          endpointId = "alcoholUse",
          resourceEndpoint = "https://www.google.com",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = false,
      )

      // Fhir response is stored
      val expectedStored = fileStorage.get("1/1/alcoholUse.json")
      assertEquals(expectedStored, fileStorage.get("1/1/alcoholUse.json"))

      // Fhir response is emitted in flow and can be observed
      repository.observe(fhirRequest).test {
        val expectedEmit =
          FhirResponse.Success(
            request = fhirRequest,
            cacheKey = "1/1/alcoholUse.json",
            profiles = setOf("http://nictiz.nl/fhir/StructureDefinition/zib-AlcoholUse"),
          )
        assertEquals(expectedEmit, awaitItem())
      }
    }

  @Test
  fun testFetchEmpty() =
    runTest {
      // Given: Request success with empty bundle
      val emptyBundleJson = readResourceFile("emptyBundle.json")
      testServer.enqueueJson(emptyBundleJson)

      // When: Calling fetch
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "1",
          dataServiceId = "1",
          endpointId = "emptyBundle",
          resourceEndpoint = "",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Fhir response is stored
      val expectedStored = fileStorage.get("1/1/emptyBundle.json")
      assertEquals(expectedStored, fileStorage.get("1/1/emptyBundle.json"))

      // Fhir response is emitted in flow and can be observed
      val request = TEST_FHIR_REQUEST.copy(organizationId = "1", dataServiceId = "1", endpointId = "emptyBundle")
      repository.observe(request).test {
        val expectedEmit =
          FhirResponse.Success(
            request = fhirRequest,
            cacheKey = "1/1/emptyBundle.json",
            profiles = setOf(),
          )
        assertEquals(expectedEmit, awaitItem())
      }
    }

  @Test
  fun testFetchFailure() =
    runTest {
      // Given: Request fails
      testServer.enqueue500()

      // When: Calling fetch
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "1",
          dataServiceId = "1",
          endpointId = "1",
          resourceEndpoint = "",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Fhir response is not stored
      assertNull(fileStorage.get("1/1/1.json"))

      // Fhir response is emitted in flow and can be observed
      repository.observe(fhirRequest).test {
        val emit = awaitItem()
        assertTrue(emit is FhirResponse.Error)
      }
    }

  @Test
  fun testRetry() =
    runTest {
      // Given: Fhir response error exists
      testServer.enqueue500()
      val fhirRequest =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "1",
          dataServiceId = "1",
          endpointId = "1",
          resourceEndpoint = "",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = fhirRequest,
        forceRefresh = true,
      )

      // Given: Request success
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)

      // When: Calling fetch
      val request =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "1",
          dataServiceId = "1",
          endpointId = "1",
          resourceEndpoint = "",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = request,
        forceRefresh = true,
      )

      // Fhir response is emitted in flow and can be observed
      repository.observe(request).test {
        assertTrue(awaitItem() is FhirResponse.Success)
      }
    }

  @Test
  fun testDelete() =
    runTest {
      // Given: Fhir response is fetched
      val alcoholUseJson = readResourceFile("alcoholUse.json")
      testServer.enqueueJson(alcoholUseJson)
      val request =
        FhirRequest(
          organizationId = "1",
          organizationName = "Tandarts Tandje Erbij",
          organizationMedmijId = "1",
          dataServiceId = "1",
          endpointId = "1",
          resourceEndpoint = "",
          fhirVersion = FhirVersion.R3,
          endpointPath = "",
        )
      repository.fetch(
        request = request,
        forceRefresh = true,
      )

      // When: Calling delete for organization
      repository.delete("1")

      // Then: Fhir response is no longer cached
      assertNull(fileStorage.get("1/1/1.json"))
    }

  @Test
  fun testFetchBinarySuccess() =
    runTest {
      // Given: Request returns response
      val responseJson =
        buildJsonObject {
          put("id", "file")
          put("content", "SGVsbG8gV29ybGQ=")
          put("contentType", "application/pdf")
        }
      testServer.enqueueJson(responseJson.toStr())

      // When: calling fetch binary
      val result =
        repository.fetchBinary(
          resourceEndpoint = "",
          url = testServer.url(),
          fileDir = context.cacheDir,
          medmijId = "medmij_1",
        )

      // Then: Success result is returned
      assertTrue(result.isSuccess)
      assertEquals("file.pdf", result.getOrNull()?.file?.name)
      assertEquals("application/pdf", result.getOrNull()?.contentType)
      assertNull(testServer.getRequest()?.headers?.get("X-MGO-ACCESS-TOKEN"))
    }

  @Test
  fun testFetchBinaryInteropLabAccessToken() =
    runTest {
      // Given: Interoplab access token saved
      interoplabAccessToken.save(accessToken = "123")

      // Given: Request returns response
      val responseJson =
        buildJsonObject {
          put("id", "file")
          put("content", "SGVsbG8gV29ybGQ=")
          put("contentType", "application/pdf")
        }
      testServer.enqueueJson(responseJson.toStr())

      // When: calling fetch binary for Interoplab
      repository.fetchBinary(
        resourceEndpoint = "",
        url = testServer.url(),
        fileDir = context.cacheDir,
        medmijId = "medmij.ontwikkel.verplicht.interoplab",
      )

      // Then: Access token header is set
      assertEquals("123", testServer.getRequest()?.headers?.get("X-MGO-ACCESS-TOKEN"))
    }

  @Test
  fun testFetchBinaryFailure() =
    runTest {
      // Given: Request fails
      testServer.enqueue500()

      // When: calling fetch binary
      val result =
        repository.fetchBinary(
          resourceEndpoint = "",
          url = testServer.url(),
          fileDir = context.cacheDir,
          medmijId = "medmij_1",
        )

      // Then: Failure result is returned
      assertTrue(result.isFailure)
    }
}
