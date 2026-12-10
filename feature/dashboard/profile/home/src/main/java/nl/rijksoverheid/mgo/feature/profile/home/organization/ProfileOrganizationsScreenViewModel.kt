package nl.rijksoverheid.mgo.feature.profile.home.organization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class ProfileOrganizationsScreenViewModel
  @Inject
  constructor(
    private val organizationRepository: OrganizationRepository,
    @param:Named("ioDispatcher") ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    // Follow the saved organizations, so the list is updated when organizations are added or removed
    val viewState: StateFlow<ProfileOrganizationsScreenViewState> =
      organizationRepository
        .getSaved(ioDispatcher)
        .map { organizations -> ProfileOrganizationsScreenViewState(organizations = organizations) }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(5_000),
          initialValue = ProfileOrganizationsScreenViewState(organizations = null),
        )

    fun removeOrganization(organizationId: String) {
      organizationRepository.delete(organizationId)
    }
  }
