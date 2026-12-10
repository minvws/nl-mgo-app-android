package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import nl.rijksoverheid.mgo.component.error.ErrorBannerState
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup

data class MedicalRecordScreenViewState(
  val providers: List<MgoOrganization>,
  val groups: List<HealthCategoryGroup>,
  val banner: ErrorBannerState?,
)
