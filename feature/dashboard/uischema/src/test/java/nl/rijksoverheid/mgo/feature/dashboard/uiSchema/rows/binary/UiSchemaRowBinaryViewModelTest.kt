package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.binary

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.TEST_DOCUMENTS_DATA_SERVICE
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.pdf.MgoPdfStore
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.data.fhir.FhirBinary
import nl.rijksoverheid.mgo.data.fhir.TestFhirRepository
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class UiSchemaRowBinaryViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val fhirRepository = TestFhirRepository()
  private val mgoPdfStore = MgoPdfStore(context)

  @Test
  fun testDownloadSuccess() =
    runTest {
      // Given: Fhir binary download is success
      fhirRepository.setFetchBinaryResult(Result.success(FhirBinary(file = File(""), contentType = "application/pdf")))

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling download
      viewModel.download()

      // Then: Row state is updated to Downloaded
      viewModel.row.test {
        assertTrue(awaitItem() is UISchemaRow.Binary.Downloaded)
      }
    }

  @Test
  fun testDownloadFailure() =
    runTest {
      // Given: Fhir binary download failed
      fhirRepository.setFetchBinaryResult(Result.failure(IllegalStateException("Something went wrong")))

      // Given: viewmodel
      val viewModel = createViewModel()

      // When: Calling download
      viewModel.download()

      // Then: Row state is updated to Error
      viewModel.row.test {
        assertTrue(awaitItem() is UISchemaRow.Binary.NotDownloaded.Error)
      }
    }

  private fun createViewModel() =
    UiSchemaRowBinaryViewModel(
      organization =
        TEST_MGO_ORGANIZATION.copy(
          dataServices =
            listOf(
              TEST_DOCUMENTS_DATA_SERVICE,
            ),
        ),
      initialRow =
        UISchemaRow.Binary.NotDownloaded.Idle(
          heading = "Heading",
          value = "Value",
          binary = "Binary/1",
        ),
      fhirRepository = fhirRepository,
      mgoPdfStore = mgoPdfStore,
      dvaApiBaseUrl = "",
      ioDispatcher = mainDispatcherRule.testDispatcher,
    )
}
