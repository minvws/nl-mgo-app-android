package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import timber.log.Timber
import javax.inject.Named

@HiltViewModel(assistedFactory = DicomViewerImageViewModel.Factory::class)
internal class DicomViewerImageViewModel
  @AssistedInject
  constructor(
    @Assisted("imageGatewayUrl") val imageGatewayUrl: String,
    @Assisted val organization: MgoOrganization,
    @Assisted("dataServiceId") val dataServiceId: String,
    private val downloadMediaResource: DownloadMediaResource,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(
        @Assisted("imageGatewayUrl") imageGatewayUrl: String,
        organization: MgoOrganization,
        @Assisted("dataServiceId") dataServiceId: String,
      ): DicomViewerImageViewModel
    }

    private val _image: MutableStateFlow<DicomViewerImageState> =
      MutableStateFlow(DicomViewerImageState(retry = false, contentState = DicomViewerImageContentState.Loading))
    val image = _image.asStateFlow()

    init {
      fetchImage()
    }

    fun fetchImage() {
      viewModelScope.launch(ioDispatcher) {
        try {
          // Set retry state
          _image.update { imageState -> imageState.copy(retry = true) }

          // Get the real image url via the gateway
          val mediaResourceResult =
            downloadMediaResource.invoke(
              dataServiceId = dataServiceId,
              medmijId = organization.medMijId ?: "none",
              mediaResourceUrl = imageGatewayUrl,
            )

          // If media resource request is successful
          mediaResourceResult.onSuccess { mediaResource ->
            Timber.d("Successfully fetched media resource")
            _image.update { imageState ->
              imageState.copy(retry = false, contentState = DicomViewerImageContentState.Loaded(mediaResource.value.bytes()))
            }
          }

          // If media resource request failed on server
          mediaResourceResult.onFailure { error ->
            Timber.e(error, "Failed to get media resource")
            _image.update { imageState ->
              imageState.copy(retry = false, contentState = DicomViewerImageContentState.Error.Server)
            }
          }
        } catch (ioException: Exception) {
          // If media resource request failed on client
          Timber.e(ioException, "Failed to get media resource")
          _image.update { imageState ->
            imageState.copy(retry = false, contentState = DicomViewerImageContentState.Error.User)
          }
        }
      }
    }
  }
