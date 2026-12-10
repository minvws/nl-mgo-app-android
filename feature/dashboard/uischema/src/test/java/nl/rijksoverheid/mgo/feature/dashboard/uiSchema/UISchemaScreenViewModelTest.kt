package nl.rijksoverheid.mgo.feature.dashboard.uiSchema

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerState
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaSectionMapper
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceParser
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceReferenceId
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceStore
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.UiSchemaParser
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSchema
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.pdf.TestCreatePdfUiSchema
import nl.rijksoverheid.mgo.framework.fhir.FhirVersion
import nl.rijksoverheid.mgo.framework.javascript.ExecuteJavascriptRule
import nl.rijksoverheid.mgo.framework.test.readResourceFile
import nl.rijksoverheid.mgo.framework.test.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class UISchemaScreenViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val mgoResourceStore = MgoResourceStore()
  private val uiSchemaSectionMapper = UISchemaSectionMapper(mgoResourceStore)

  @get:Rule
  val executeJavascriptRule =
    ExecuteJavascriptRule(
      javascriptFiles = listOf("mgo-hcim-api.iife.js"),
      dispatcher = mainDispatcherRule.testDispatcher,
    )

  private val mgoResourceParser = MgoResourceParser(executeJavascriptRule.get())

  private val uiSchemaParser = UiSchemaParser(executeJavascriptRule.get())

  @Test
  fun testInitSummary() =
    runTest {
      // Given alcohol use mgo resource is stored
      val referenceId = setAlcoholUseMgoResource()

      // Given: summary viewmodel
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = true,
        )

      // Then: view state is updated
      viewModel.viewState.test {
        assertEquals(4, awaitItem().sections.size)
      }
    }

  @Test
  fun testInitDetails() =
    runTest {
      // Given alcohol use mgo resource is stored
      val referenceId = setAlcoholUseMgoResource()

      // Given: summary viewmodel
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = false,
        )

      // Then: view state is updated
      viewModel.viewState.test {
        assertEquals(1, awaitItem().sections.size)
      }
    }

  @Test
  fun testOnClickReferenceRowOpensBottomSheet() =
    runTest {
      // Given alcohol use mgo resource is stored
      val referenceId = setAlcoholUseMgoResource()

      // Given: viewmodel
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = false,
        )

      viewModel.navigateToBottomSheet.test {
        // When: Calling onClickReferenceRow
        viewModel.onClickReferenceRow(row = UISchemaRow.Reference(heading = null, value = "Value", icon = null, referenceId = referenceId))

        // Then: The reference is opened in a bottom sheet
        assertEquals(referenceId, awaitItem())
      }
    }

  @Test
  fun testOnClickReferenceRowInBottomSheetOpensNewScreen() =
    runTest {
      // Given: Two stored mgo resources, one shown in a bottom sheet
      val referenceId = setAlcoholUseMgoResource()
      val clickedReferenceId = setAlcoholUseMgoResource(organizationId = "2")
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = false,
          isBottomSheet = true,
        )

      viewModel.navigateToNewScreen.test {
        // When: Clicking a reference to the other resource
        viewModel.onClickReferenceRow(row = UISchemaRow.Reference(heading = null, value = "Value", icon = null, referenceId = clickedReferenceId))

        // Then: The clicked reference is opened as a new screen
        assertEquals(clickedReferenceId, awaitItem())
      }
    }

  @Test
  fun testOnClickDetailsLinkOpensNewScreen() =
    runTest {
      // Given: A summary of a stored mgo resource
      val referenceId = setAlcoholUseMgoResource()
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = true,
        )

      viewModel.navigateToNewScreen.test {
        // When: Clicking the details link
        viewModel.onClickDetailsLink()

        // Then: The details of this resource are opened as a new screen
        assertEquals(referenceId, awaitItem())
      }
    }

  @Test
  fun testGeneratePdf() =
    runTest {
      // Given alcohol use mgo resource is stored
      val referenceId = setAlcoholUseMgoResource()

      // Given: summary viewmodel
      val viewModel =
        createViewModel(
          organization = TEST_MGO_ORGANIZATION,
          referenceId = referenceId,
          isSummary = true,
        )

      viewModel.openPdfViewer.test {
        // When: Calling generatePdf
        viewModel.generatePdf(HealthUiSchema(children = listOf(), label = ""))

        // Then: Loading state is emitted
        assertTrue(awaitItem() is PdfViewerState.Loading)

        // Then: Loaded state is emitted
        assertTrue(awaitItem() is PdfViewerState.Loaded)
        expectNoEvents()
      }
    }

  private suspend fun setAlcoholUseMgoResource(organizationId: String = "1"): MgoResourceReferenceId {
    val mgoResource =
      mgoResourceParser
        .invoke(
          fhirResponse = readResourceFile("alcoholUse.json"),
          fhirVersion = FhirVersion.R3,
          organizationId = organizationId,
          organizationName = "Tandarts Tandje ERbij",
          dataServiceId = "48",
        ).first()
    mgoResourceStore.store(mgoResource)
    return mgoResource.referenceId
  }

  private fun createViewModel(
    organization: MgoOrganization,
    referenceId: MgoResourceReferenceId,
    isSummary: Boolean,
    isBottomSheet: Boolean = false,
  ): UiSchemaScreenViewModel =
    UiSchemaScreenViewModel(
      organization = organization,
      referenceId = referenceId,
      isSummary = isSummary,
      isBottomSheet = isBottomSheet,
      uiSchemaSectionMapper = uiSchemaSectionMapper,
      uiSchemaParser = uiSchemaParser,
      mgoResourceStore = mgoResourceStore,
      ioDispatcher = mainDispatcherRule.testDispatcher,
      createPdfUiSchema = TestCreatePdfUiSchema(),
    )
}
