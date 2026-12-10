package nl.rijksoverheid.mgo.data.healthCategories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryId
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

// Legacy key value kept so existing installs retain their pinned categories.
private const val KEY_PINNED_HEALTH_CARE_CATEGORIES = "KEY_FAVORITE_HEALTH_CARE_CATEGORIES"

@Singleton
class PinnedHealthCategoriesRepository
  @Inject
  constructor(
    @Named("sharedPreferencesMgoKeyValueStorage") private val keyValueStorage: MgoKeyValueStorage,
  ) {
    fun observe(): Flow<List<HealthCategoryId>> =
      keyValueStorage
        .observe<String>(KEY_PINNED_HEALTH_CARE_CATEGORIES)
        .map {
          if (it.isNullOrBlank()) {
            emptyList()
          } else {
            it.split(",")
          }
        }

    fun store(pinned: List<HealthCategoryId>) {
      keyValueStorage.save(key = KEY_PINNED_HEALTH_CARE_CATEGORIES, value = pinned.joinToString(","))
    }
  }
