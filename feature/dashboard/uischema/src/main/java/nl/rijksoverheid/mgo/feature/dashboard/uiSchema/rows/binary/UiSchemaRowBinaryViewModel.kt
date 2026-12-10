package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.binary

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
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.getDocumentsResourceEndpoint
import nl.rijksoverheid.mgo.component.pdf.MgoPdfStore
import nl.rijksoverheid.mgo.component.uiSchema.UISchemaRow
import nl.rijksoverheid.mgo.data.fhir.FhirRepository
import timber.log.Timber
import javax.inject.Named

@HiltViewModel(assistedFactory = UiSchemaRowBinaryViewModel.Factory::class)
internal class UiSchemaRowBinaryViewModel
  @AssistedInject
  constructor(
    @Assisted private val organization: MgoOrganization,
    @Assisted private val initialRow: UISchemaRow.Binary.NotDownloaded.Idle,
    private val fhirRepository: FhirRepository,
    private val mgoPdfStore: MgoPdfStore,
    @param:Named("dvaApiBaseUrl") private val dvaApiBaseUrl: String,
    @param:Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(
        organization: MgoOrganization,
        initialRow: UISchemaRow.Binary.NotDownloaded.Idle,
      ): UiSchemaRowBinaryViewModel
    }

    private val _row = MutableStateFlow<UISchemaRow.Binary>(initialRow)
    val row = _row.asStateFlow()

    fun download() {
      viewModelScope.launch(ioDispatcher) {
        val endpoint = organization.getDocumentsResourceEndpoint() ?: return@launch

        _row.value = UISchemaRow.Binary.Loading(heading = initialRow.heading, value = initialRow.value)

        fhirRepository
          .fetchBinary(
            resourceEndpoint = endpoint,
            url = "$dvaApiBaseUrl/fhir/${initialRow.binary}",
            fileDir = checkNotNull(mgoPdfStore.get("binary.pdf").parentFile),
            medmijId = organization.medMijId ?: "none",
          )
          .onSuccess { downloadedBinary ->
            _row.value =
              UISchemaRow.Binary.Downloaded(
                heading = initialRow.heading,
                value = initialRow.value,
                binary = downloadedBinary,
              )
          }.onFailure { error ->
            Timber.e(error, "Failed to download binary")
            _row.value =
              UISchemaRow.Binary.NotDownloaded.Error(
                heading = initialRow.heading,
                value = initialRow.value,
                binary = initialRow.binary,
              )
          }
      }
    }
  }
