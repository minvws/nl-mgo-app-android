package nl.rijksoverheid.mgo.feature.dashboard.bottombar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class DashboardBottomBarScreenViewModel
  @Inject
  constructor(
    private val organizationRepository: OrganizationRepository,
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    // Emits the name of the organization that was removed
    private val _organizationRemoved = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val organizationRemoved = _organizationRemoved.asSharedFlow()

    init {
      viewModelScope.launch(ioDispatcher) {
        var savedOrganizations: List<MgoOrganization>? = null
        organizationRepository.getSaved(ioDispatcher).collectLatest { organizations ->
          val organizationIds = organizations.map { organization -> organization.id }.toSet()
          val removedOrganization = savedOrganizations?.firstOrNull { organization -> organization.id !in organizationIds }
          if (removedOrganization != null) {
            _organizationRemoved.tryEmit(removedOrganization.name)
          }
          savedOrganizations = organizations
        }
      }
    }
  }
