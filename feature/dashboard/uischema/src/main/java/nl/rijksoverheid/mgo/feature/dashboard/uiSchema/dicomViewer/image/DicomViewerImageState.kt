package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image

import nl.rijksoverheid.mgo.component.mgo.error.RemoteError

data class DicomViewerImageState(
  val retry: Boolean,
  val contentState: DicomViewerImageContentState,
)

sealed class DicomViewerImageContentState {
  data object Loading : DicomViewerImageContentState()

  data class Loaded(
    val image: ByteArray,
  ) : DicomViewerImageContentState() {
    override fun equals(other: Any?): Boolean {
      if (this === other) return true
      if (javaClass != other?.javaClass) return false

      other as Loaded

      return image.contentEquals(other.image)
    }

    override fun hashCode(): Int = image.contentHashCode()
  }

  sealed class Error : DicomViewerImageContentState() {
    data object User : Error()

    data object Server : Error()
  }
}

fun DicomViewerImageContentState.Error.toRemoteError() =
  when (this) {
    DicomViewerImageContentState.Error.Server -> RemoteError.SERVER
    DicomViewerImageContentState.Error.User -> RemoteError.USER
  }
