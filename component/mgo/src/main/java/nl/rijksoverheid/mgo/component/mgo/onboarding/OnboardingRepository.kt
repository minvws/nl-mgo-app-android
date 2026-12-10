package nl.rijksoverheid.mgo.component.mgo.onboarding

import androidx.datastore.preferences.core.booleanPreferencesKey
import nl.rijksoverheid.mgo.framework.storage.keyvalue.KeyValueStore
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class OnboardingRepository
  @Inject
  constructor(
    @Named("secureKeyValueStore") private val keyValueStore: KeyValueStore,
  ) {
    companion object {
      val KEY_FINISHED_ONBOARDING = booleanPreferencesKey("KEY_FINISHED_ONBOARDING")
    }

    fun getFinishedOnboarding(): Boolean = keyValueStore.getBoolean(KEY_FINISHED_ONBOARDING)

    suspend fun setFinishedOnboarding(finished: Boolean) {
      keyValueStore.setBoolean(KEY_FINISHED_ONBOARDING, finished)
    }
  }
