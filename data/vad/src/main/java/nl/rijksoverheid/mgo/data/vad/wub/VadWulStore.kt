package nl.rijksoverheid.mgo.data.vad.wub

import androidx.datastore.preferences.core.stringPreferencesKey
import nl.rijksoverheid.mgo.framework.storage.keyvalue.KeyValueStore
import javax.inject.Inject
import javax.inject.Named

/**
 * Stores the most recent WUL. The WUL is opaque for the app and is sent to the VAD unchanged.
 */
class VadWulStore
  @Inject
  constructor(
    @Named("secureKeyValueStore") private val keyValueStore: KeyValueStore,
  ) {
    private companion object {
      val KEY_WUL = stringPreferencesKey("KEY_WUL")
    }

    suspend fun store(wul: String) = keyValueStore.setString(KEY_WUL, wul)

    fun get(): String? = keyValueStore.getString(KEY_WUL)
  }
