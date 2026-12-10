package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.fhir.mediaResource.DownloadMediaResource
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.pdf.MgoPdfStore
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import timber.log.Timber
import javax.inject.Named

@HiltViewModel(assistedFactory = UiSchemaRowLinkViewModel.Factory::class)
internal class UiSchemaRowLinkViewModel
  @AssistedInject
  constructor(
    @Assisted private val organization: MgoOrganization,
    @Assisted private val dataServiceId: String,
    @Assisted private val initialRow: UISchemaRow.Link.NotDownloaded.Idle,
    private val downloadMediaResource: DownloadMediaResource,
    private val mgoPdfStore: MgoPdfStore,
    @param:Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(
        organization: MgoOrganization,
        dataServiceId: String,
        initialRow: UISchemaRow.Link.NotDownloaded.Idle,
      ): UiSchemaRowLinkViewModel
    }

    private val _row = MutableStateFlow<UISchemaRow.Link>(initialRow)
    val row = _row.asStateFlow()

    fun download() {
      viewModelScope.launch(ioDispatcher) {
        try {
          _row.value = UISchemaRow.Link.Loading(heading = initialRow.heading, value = initialRow.value)

          val result =
            downloadMediaResource.invoke(
              dataServiceId = dataServiceId,
              medmijId = organization.medMijId ?: "none",
              mediaResourceUrl = initialRow.url,
            )

          result
            .onSuccess { mediaResource ->
              val file = mgoPdfStore.get("ui-schema-link-${initialRow.url.hashCode()}.pdf")
              file.writeBytes(mediaResource.value.bytes())
              _row.value =
                UISchemaRow.Link.Downloaded(
                  heading = initialRow.heading,
                  value = initialRow.value,
                  file = file,
                )
            }.onFailure { error ->
              Timber.e(error, "Failed to download link PDF")
              _row.value =
                UISchemaRow.Link.NotDownloaded.Error(
                  heading = initialRow.heading,
                  value = initialRow.value,
                  url = initialRow.url,
                )
            }
        } catch (exception: Exception) {
          Timber.e(exception, "Failed to download link PDF")
          _row.value =
            UISchemaRow.Link.NotDownloaded.Error(
              heading = initialRow.heading,
              value = initialRow.value,
              url = initialRow.url,
            )
        }
      }
    }
  }
