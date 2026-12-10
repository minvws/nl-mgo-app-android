package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.listItem

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.fhir.GetRequests
import nl.rijksoverheid.mgo.component.fhir.ObserveFhirResponses
import nl.rijksoverheid.mgo.data.fhir.FhirResponse
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Named

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = MedicalRecordListItemViewModel.Factory::class)
internal class MedicalRecordListItemViewModel
  @AssistedInject
  constructor(
    @Assisted private val category: HealthCategoryGroup.HealthCategory,
    private val getRequests: GetRequests,
    private val organizationRepository: OrganizationRepository,
    private val observeFhirResponses: ObserveFhirResponses,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    @AssistedFactory
    interface Factory {
      fun create(category: HealthCategoryGroup.HealthCategory): MedicalRecordListItemViewModel
    }

    private val _listItemState: MutableStateFlow<MedicalRecordListItemState> =
      MutableStateFlow(
        MedicalRecordListItemState.LOADING,
      )
    val listItemState = _listItemState.stateIn(viewModelScope, SharingStarted.Lazily, MedicalRecordListItemState.LOADING)

    init {
      viewModelScope.launch(ioDispatcher) {
        organizationRepository
          .getSaved(coroutineContext)
          .flatMapLatest { organizations ->

            _listItemState.update { MedicalRecordListItemState.LOADING }

            val endpoints =
              getRequests(
                organizations = organizations,
                categories = listOf(category),
              )

            val fhirResponses =
              observeFhirResponses(
                categories = listOf(category),
                organizations = organizations,
              )

            fhirResponses.map { responses ->
              val isLoading = responses.size != endpoints.size
              val hasError = responses.any { it is FhirResponse.Error }
              val allEmpty =
                responses
                  .filterIsInstance<FhirResponse.Success>()
                  .all { !it.hasAnyProfile(category.profiles) }
              when {
                isLoading -> MedicalRecordListItemState.LOADING
                hasError -> MedicalRecordListItemState.HAS_ERROR
                allEmpty -> MedicalRecordListItemState.NO_DATA
                else -> MedicalRecordListItemState.LOADED
              }
            }
          }.collectLatest { state ->
            _listItemState.update { state }
          }
      }
    }
  }
