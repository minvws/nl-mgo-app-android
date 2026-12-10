package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.link

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.fhir.mediaResource.MediaResourceResult
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.pdf.MgoPdfStore
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.IOException
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class UiSchemaRowLinkViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val downloadMediaResource = mockk<DownloadMediaResource>()
  private val mgoPdfStore = MgoPdfStore(context)

  @Test
  fun testDownloadSuccess() =
    runTest {
      // Given: Download is successful
      every { downloadMediaResource.invoke(any(), any(), any()) } answers
        { Result.success(MediaResourceResult("%PDF".toResponseBody("application/pdf".toMediaType()))) }

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling download
      viewModel.download()

      // Then: Row state is updated to Downloaded
      viewModel.row.test {
        val row = awaitItem()
        assertTrue(row is UISchemaRow.Link.Downloaded)
        assertTrue((row as UISchemaRow.Link.Downloaded).file.exists())
        assertTrue(row.file.parentFile == mgoPdfStore.get("ui-schema-link.pdf").parentFile)
      }
    }

  @Test
  fun testDownloadFailureServer() =
    runTest {
      // Given: Download failed on server
      every { downloadMediaResource.invoke(any(), any(), any()) } answers
        { Result.failure(IllegalStateException("Something went wrong")) }

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling download
      viewModel.download()

      // Then: Row state is updated to Error
      viewModel.row.test {
        assertTrue(awaitItem() is UISchemaRow.Link.NotDownloaded.Error)
      }
    }

  @Test
  fun testDownloadFailureUser() =
    runTest {
      // Given: Download failed on client
      every { downloadMediaResource.invoke(any(), any(), any()) } throws IOException("No internet connection")

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling download
      viewModel.download()

      // Then: Row state is updated to Error
      viewModel.row.test {
        assertTrue(awaitItem() is UISchemaRow.Link.NotDownloaded.Error)
      }
    }

  private fun createViewModel() =
    UiSchemaRowLinkViewModel(
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "51",
      initialRow =
        UISchemaRow.Link.NotDownloaded.Idle(
          heading = "Heading",
          value = "Value",
          url = "https://example.com/document.pdf",
        ),
      downloadMediaResource = downloadMediaResource,
      mgoPdfStore = mgoPdfStore,
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )
}
