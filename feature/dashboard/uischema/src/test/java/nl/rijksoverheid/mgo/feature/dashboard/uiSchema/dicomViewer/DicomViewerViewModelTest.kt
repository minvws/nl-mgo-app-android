package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.fhir.mediaResource.MediaResourceResult
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.data.dicom.DicomViewerMapper
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.IOException
import org.hamcrest.CoreMatchers.instanceOf
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DicomViewerViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val downloadMediaResource = mockk<DownloadMediaResource>()
  private val dicomViewerMapper = mockk<DicomViewerMapper>()

  @Before
  fun setup() {
    stubDicomViewerMapper()
  }

  @Test
  fun testInitSuccess() =
    runTest {
      // Given: Download media resource successful
      stubDownloadMediaResourceSuccess()

      // When: Creating viewmodel
      val viewModel = createViewModel()
      advanceUntilIdle()

      // Then: Observing view state
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertThat(viewState.contentState, instanceOf(DicomViewerContentState.Loaded::class.java))
      }
    }

  @Test
  fun testInitFailedServer() =
    runTest {
      // Given: Download media resource failed
      stubDownloadMediaResourceFailedServer()

      // When: Creating viewmodel
      val viewModel = createViewModel()
      advanceUntilIdle()

      // Then: Observing view state
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertThat(viewState.contentState, instanceOf(DicomViewerContentState.Error.Server::class.java))
      }
    }

  @Test
  fun testInitFailedUser() =
    runTest {
      // Given: Download media resource failed
      stubDownloadMediaResourceFailedUser()

      // When: Creating viewmodel
      val viewModel = createViewModel()
      advanceUntilIdle()

      // Then: Observing view state
      viewModel.viewState.test {
        val viewState = awaitItem()
        assertThat(viewState.contentState, instanceOf(DicomViewerContentState.Error.User::class.java))
      }
    }

  private fun createViewModel() =
    DicomViewerViewModel(
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      dicomMetaDataUrl = "https://example.com",
      downloadMediaResource = downloadMediaResource,
      dicomViewerMapper = dicomViewerMapper,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )

  private fun stubDicomViewerMapper() {
    coEvery { dicomViewerMapper.invoke(any(), any()) } answers { TEST_DICOM_VIEWER_STUDY }
  }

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
