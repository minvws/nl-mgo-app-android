package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.dicom.DicomViewerMapper
import okio.IOException
import timber.log.Timber
import javax.inject.Named

@HiltViewModel(assistedFactory = DicomViewerViewModel.Factory::class)
internal class DicomViewerViewModel
  @AssistedInject
  constructor(
    @Assisted val organization: MgoOrganization,
    @Assisted("dataServiceId") val dataServiceId: String,
    @Assisted("dicomMetaDataUrl") val dicomMetaDataUrl: String,
    private val downloadMediaResource: DownloadMediaResource,
    private val dicomViewerMapper: DicomViewerMapper,
    @param:Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(
        organization: MgoOrganization,
        @Assisted("dataServiceId") dataServiceId: String,
        @Assisted("dicomMetaDataUrl") dicomMetaDataUrl: String,
      ): DicomViewerViewModel
    }

    private val _viewState: MutableStateFlow<DicomViewerViewState> =
      MutableStateFlow(
        DicomViewerViewState(retry = true, contentState = DicomViewerContentState.Loading),
      )
    val viewState =
      _viewState.stateIn(
        viewModelScope,
        SharingStarted.Lazily,
        DicomViewerViewState(retry = true, contentState = DicomViewerContentState.Loading),
      )

    init {
      fetchStudy()
    }

    fun fetchStudy() {
      viewModelScope.launch(ioDispatcher) {
        try {
          // Set retry state
          _viewState.update { viewState -> viewState.copy(retry = true) }

          // Get dicom meta data
          val mediaResourceResult =
            downloadMediaResource.invoke(
              dataServiceId = dataServiceId,
              medmijId = organization.medMijId ?: "none",
              mediaResourceUrl = dicomMetaDataUrl,
            )

          // If dicom meta data request is successful
          mediaResourceResult.onSuccess { mediaResource ->
            Timber.d("Successfully fetched dicom meta data")
            val study =
              dicomViewerMapper.invoke(
                sourceUrl = dicomMetaDataUrl,
                mediaResourceResult = mediaResource,
              )
            Timber.d("Successfully parsed dicom meta data")
            _viewState.update { viewState ->
              viewState.copy(
                retry = false,
                contentState =
                  DicomViewerContentState.Loaded(
                    study = study,
                    organization = organization,
                    dataServiceId = dataServiceId,
                  ),
              )
            }
          }

          // Dicom meta data request failed on server side
          mediaResourceResult.onFailure { error ->
            Timber.e(error, "Failed to get dicom meta data")
            _viewState.update { viewState -> viewState.copy(retry = false, contentState = DicomViewerContentState.Error.Server) }
          }
        } catch (ioException: IOException) {
          // Dicom meta data request failed on user side
          Timber.e(ioException, "Failed to get dicom meta data")
          _viewState.update { viewState -> viewState.copy(retry = false, contentState = DicomViewerContentState.Error.User) }
        }
      }
    }
  }
