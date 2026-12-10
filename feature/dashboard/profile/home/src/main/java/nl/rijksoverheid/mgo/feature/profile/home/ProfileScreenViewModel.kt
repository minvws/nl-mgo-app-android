package nl.rijksoverheid.mgo.feature.profile.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class ProfileScreenViewModel
  @Inject
  constructor(
    organizationRepository: OrganizationRepository,
    environmentRepository: EnvironmentRepository,
    @param:Named("ioDispatcher") ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    private val showAdvancedScreen = environmentRepository.getEnvironment() is Environment.Tst

    // Follow the saved organizations, so the amount is updated when organizations are added or removed
    val viewState: StateFlow<ProfileScreenViewState> =
      organizationRepository
        .getSaved(ioDispatcher)
        .map { organizations ->
          ProfileScreenViewState(
            amountOfOrganizations = organizations.size,
            showAdvancedScreen = showAdvancedScreen,
          )
        }.stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(5_000),
          initialValue = ProfileScreenViewState(amountOfOrganizations = null, showAdvancedScreen = showAdvancedScreen),
        )
  }
