package nl.rijksoverheid.mgo.feature.profile.home.organization.detail

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Inject

@HiltViewModel
internal class ProfileOrganizationScreenViewModel
  @Inject
  constructor(
    private val organizationRepository: OrganizationRepository,
  ) : ViewModel() {
    fun removeOrganization(organizationId: String) {
      organizationRepository.delete(organizationId)
    }
  }
