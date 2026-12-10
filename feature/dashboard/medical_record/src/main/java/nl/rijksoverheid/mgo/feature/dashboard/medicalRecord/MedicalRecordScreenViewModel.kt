package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nl.rijksoverheid.mgo.component.error.GetErrorBanner
import nl.rijksoverheid.mgo.component.fhir.GetRequests
import nl.rijksoverheid.mgo.data.fhir.FhirRepository
import nl.rijksoverheid.mgo.data.fhir.FhirResponse
import nl.rijksoverheid.mgo.data.healthCategories.GetHealthCategoriesFromDisk
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class MedicalRecordScreenViewModel
  @Inject
  constructor(
    private val fhirRepository: FhirRepository,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val organizationRepository: OrganizationRepository,
    private val getRequests: GetRequests,
    private val getHealthCategoriesFromDisk: GetHealthCategoriesFromDisk,
    getErrorBanner: GetErrorBanner,
  ) : ViewModel() {
    private val groups = getHealthCategoriesFromDisk()
    private val categories = groups.map { group -> group.categories }.flatten()
    private val initialViewState =
      MedicalRecordScreenViewState(
        providers = runBlocking { organizationRepository.getSaved(ioDispatcher).first() },
        groups = groups,
        banner = null,
      )

    private val organizationsFlow = organizationRepository.getSaved(ioDispatcher)
    private val errorBannerFlow =
      organizationsFlow.flatMapLatest { organizations ->
        getErrorBanner(organizations = organizations, categories = categories)
      }

    val viewState =
      combine(organizationsFlow, errorBannerFlow) { providers, banner ->
        MedicalRecordScreenViewState(
          providers = providers,
          groups = groups,
          banner = banner,
        )
      }.stateIn(viewModelScope, SharingStarted.Lazily, initialViewState)

    fun retry() {
      viewModelScope.launch(ioDispatcher) {
        // Get requests
        val organizations = organizationRepository.getSaved(coroutineContext).first()
        val requests = getRequests(organizations = organizations, categories = categories)

        // Get responses that failed
        val failedRequests =
          fhirRepository
            .observe()
            .first()
            .filterIsInstance<FhirResponse.Error>()
            .map { response -> response.request }
            .filter { request -> requests.contains(request) }

        // Retry
        fhirRepository.retry(failedRequests)
      }
    }
  }
