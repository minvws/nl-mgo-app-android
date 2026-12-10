package nl.rijksoverheid.mgo.feature.dashboard.overview

import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup

data class OverviewScreenViewState(
  val providers: List<MgoOrganization>,
  val pinned: List<HealthCategoryGroup.HealthCategory>,
)
