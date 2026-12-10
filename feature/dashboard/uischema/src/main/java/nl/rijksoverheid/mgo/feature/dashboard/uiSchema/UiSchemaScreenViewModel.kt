package nl.rijksoverheid.mgo.feature.dashboard.uiSchema

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.pdfViewer.PdfViewerState
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaSectionMapper
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceReferenceId
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceStore
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.UiSchemaParser
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiSchema
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.pdf.CreatePdfUiSchema
import javax.inject.Named

@HiltViewModel(assistedFactory = UiSchemaScreenViewModel.Factory::class)
internal class UiSchemaScreenViewModel
  @AssistedInject
  constructor(
    @Assisted val organization: MgoOrganization,
    @Assisted private val referenceId: MgoResourceReferenceId,
    @Assisted("isSummary") private val isSummary: Boolean,
    @Assisted("isBottomSheet") private val isBottomSheet: Boolean,
    private val uiSchemaSectionMapper: UISchemaSectionMapper,
    private val uiSchemaParser: UiSchemaParser,
    private val mgoResourceStore: MgoResourceStore,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val createPdfUiSchema: CreatePdfUiSchema,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(
        organization: MgoOrganization,
        referenceId: MgoResourceReferenceId,
        @Assisted("isSummary") isSummary: Boolean,
        @Assisted("isBottomSheet") isBottomSheet: Boolean,
      ): UiSchemaScreenViewModel
    }

    private val _navigateToBottomSheet = MutableSharedFlow<MgoResourceReferenceId>(extraBufferCapacity = 1)
    val navigateToBottomSheet = _navigateToBottomSheet.asSharedFlow()

    private val _navigateToNewScreen = MutableSharedFlow<MgoResourceReferenceId>(extraBufferCapacity = 1)
    val navigateToNewScreen = _navigateToNewScreen.asSharedFlow()

    private val _openPdfViewer = MutableSharedFlow<PdfViewerState>(extraBufferCapacity = 2)
    val openPdfViewer = _openPdfViewer.asSharedFlow()

    private val _viewState =
      MutableStateFlow(UiSchemaScreenViewState(toolbarTitle = "", organization = organization, dataServiceId = "", uiSchema = null, sections = listOf()))
    val viewState = _viewState.asStateFlow()

    init {
      viewModelScope.launch(ioDispatcher) {
        val mgoResource = mgoResourceStore.get(referenceId)
        val relatedMgoResources =
          mgoResource.relatedMgoResources.mapNotNull { referenceId ->
            runCatching { mgoResourceStore.get(referenceId) }.getOrNull()
          }
        val uiSchema =
          if (isSummary) {
            uiSchemaParser.getSummary(
              mgoResourceJson = mgoResource.json,
              relatedMgoResourceJson = relatedMgoResources.map { mgoResource -> mgoResource.json },
              organizationName = organization.name,
            )
          } else {
            uiSchemaParser.getDetails(
              mgoResourceJson = mgoResource.json,
              relatedMgoResourceJson = relatedMgoResources.map { mgoResource -> mgoResource.json },
              organizationName = organization.name,
            )
          }
        val uiSchemaSections = uiSchemaSectionMapper.map(uiSchema)
        _viewState.update { viewState ->
          viewState.copy(
            toolbarTitle = uiSchema.label,
            dataServiceId = mgoResource.dataServiceId,
            uiSchema = uiSchema,
            sections = uiSchemaSections,
          )
        }
      }
    }

    fun onClickReferenceRow(row: UISchemaRow.Reference) {
      viewModelScope.launch {
        val mgoResource = mgoResourceStore.get(row.referenceId)
        // A bottom sheet can not open another bottom sheet, so open the reference as a new screen
        if (isBottomSheet) {
          _navigateToNewScreen.tryEmit(mgoResource.referenceId)
        } else {
          _navigateToBottomSheet.tryEmit(mgoResource.referenceId)
        }
      }
    }

    fun onClickDetailsLink() {
      viewModelScope.launch {
        _navigateToNewScreen.tryEmit(referenceId)
      }
    }

    fun generatePdf(uiSchema: HealthUiSchema) {
      viewModelScope.launch(ioDispatcher) {
        _openPdfViewer.tryEmit(PdfViewerState.Loading)
        val file = createPdfUiSchema(uiSchema)
        _openPdfViewer.tryEmit(PdfViewerState.Loaded(file))
      }
    }
  }
