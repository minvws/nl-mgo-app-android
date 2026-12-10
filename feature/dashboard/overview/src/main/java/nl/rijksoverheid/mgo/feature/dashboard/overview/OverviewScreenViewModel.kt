package nl.rijksoverheid.mgo.feature.dashboard.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nl.rijksoverheid.mgo.data.healthCategories.GetHealthCategoriesFromDisk
import nl.rijksoverheid.mgo.data.healthCategories.PinnedHealthCategoriesRepository
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryId
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class OverviewScreenViewModel
  @Inject
  constructor(
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val pinnedRepository: PinnedHealthCategoriesRepository,
    organizationRepository: OrganizationRepository,
    getHealthCategoriesFromDisk: GetHealthCategoriesFromDisk,
  ) : ViewModel() {
    private val categories = getHealthCategoriesFromDisk().map { group -> group.categories }.flatten()
    private val initialPinned = runBlocking(ioDispatcher) { pinnedRepository.observe().firstOrNull() ?: listOf() }
    private val initialViewState =
      OverviewScreenViewState(
        providers = runBlocking { organizationRepository.getSaved(ioDispatcher).first() },
        pinned = categories.getPinned(initialPinned),
      )

    val viewState =
      combine(
        organizationRepository.getSaved(ioDispatcher),
        pinnedRepository.observe(),
      ) { providers, pinned ->
        OverviewScreenViewState(providers = providers, pinned = categories.getPinned(pinned))
      }.stateIn(viewModelScope, SharingStarted.Lazily, initialViewState)

    private fun List<HealthCategoryGroup.HealthCategory>.getPinned(pinned: List<HealthCategoryId>): List<HealthCategoryGroup.HealthCategory> =
      pinned.mapNotNull { categoryId -> this.firstOrNull { category -> category.id == categoryId } }

    fun reorderPinned(pinned: List<HealthCategoryGroup.HealthCategory>) {
      viewModelScope.launch(ioDispatcher) {
        pinnedRepository.store(pinned.map { category -> category.id })
      }
    }
  }
