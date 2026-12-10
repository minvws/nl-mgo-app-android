package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.fhir.mediaResource.MediaResourceResult
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.IOException
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DicomViewerImageViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val downloadMediaResource = mockk<DownloadMediaResource>()

  @Test
  fun testInitSuccess() =
    runTest {
      // Given: Download media resource successful
      stubDownloadMediaResourceSuccess()

      // When: Creating viewmodel
      val viewModel = createViewModel()

      // Then: Observing view state
      viewModel.image.test {
        val imageState = awaitItem()
        assertTrue(imageState.contentState is DicomViewerImageContentState.Loaded)
      }
    }

  @Test
  fun testInitFailedServer() =
    runTest {
      // Given: Download media resource failed
      stubDownloadMediaResourceFailedServer()

      // When: Creating viewmodel
      val viewModel = createViewModel()

      // Then: Observing view state
      viewModel.image.test {
        val imageState = awaitItem()
        assertTrue(imageState.contentState is DicomViewerImageContentState.Error.Server)
      }
    }

  @Test
  fun testInitFailedUser() =
    runTest {
      // Given: Download media resource failed
      stubDownloadMediaResourceFailedUser()

      // When: Creating viewmodel
      val viewModel = createViewModel()

      // Then: Observing view state
      viewModel.image.test {
        val imageState = awaitItem()
        assertTrue(imageState.contentState is DicomViewerImageContentState.Error.User)
      }
    }

  private fun createViewModel() =
    DicomViewerImageViewModel(
      imageGatewayUrl = "https://example.com",
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      downloadMediaResource = downloadMediaResource,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )

  private fun stubDownloadMediaResourceSuccess() {
    every { downloadMediaResource.invoke(any(), any(), any()) } answers
      { Result.success(MediaResourceResult("".toResponseBody("application/json".toMediaType()))) }
  }

  private fun stubDownloadMediaResourceFailedServer() {
    every { downloadMediaResource.invoke(any(), any(), any()) } answers
      { Result.failure(IllegalStateException("Something went wrong")) }
  }

  private fun stubDownloadMediaResourceFailedUser() {
    every { downloadMediaResource.invoke(any(), any(), any()) } throws IOException("No internet connection")
  }
}
