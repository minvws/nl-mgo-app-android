package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import nl.rijksoverheid.mgo.component.mgo.error.RemoteError
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy

data class DicomViewerViewState(
  val retry: Boolean,
  val contentState: DicomViewerContentState,
)

sealed class DicomViewerContentState {
  data object Loading : DicomViewerContentState()

  data class Loaded(
    val study: DicomViewerStudy,
    val organization: MgoOrganization,
    val dataServiceId: String,
  ) : DicomViewerContentState()

  sealed class Error : DicomViewerContentState() {
    data object User : Error()

    data object Server : Error()
  }
}

fun DicomViewerContentState.Error.toRemoteError() =
  when (this) {
    DicomViewerContentState.Error.Server -> RemoteError.SERVER
    DicomViewerContentState.Error.User -> RemoteError.USER
  }
