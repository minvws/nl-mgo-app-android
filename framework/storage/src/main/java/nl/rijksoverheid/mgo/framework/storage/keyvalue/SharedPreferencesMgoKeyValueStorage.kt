package nl.rijksoverheid.mgo.framework.storage.keyvalue

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject

class SharedPreferencesMgoKeyValueStorage
  @Inject
  constructor(
    private val sharedPreferences: SharedPreferences,
  ) : MgoKeyValueStorage {
    private val observers = CopyOnWriteArrayList<(changedKey: String?) -> Unit>()

    override fun <T : Any> save(
      key: String,
      value: T,
    ) {
      sharedPreferences.edit {
        when (value) {
          is String -> putString(key, value)
          is Int -> putInt(key, value)
          is Boolean -> putBoolean(key, value)
          is Float -> putFloat(key, value)
          is Long -> putLong(key, value)
          else -> throw IllegalArgumentException("Unsupported type: ${value::class}")
        }
      }
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(key: String): T? {
      val allPrefs = sharedPreferences.all
      val value = allPrefs[key] ?: return null
      return value as T
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> observe(key: KeyValueStorageKey): Flow<T?> =
      callbackFlow {
        val observer: (String?) -> Unit = { changedKey ->
          if (changedKey == null || changedKey == key) {
            trySend(get(key))
          }
        }
        observers += observer

        trySend(get(key))

        val listener =
          SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            // clear() reports a null key on API 30+ and does not notify at all on API 29.
            // deleteAll() notifies observers itself, so ignore the platform null-key callback.
            if (changedKey != null) {
              observer(changedKey)
            }
          }

        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)

        awaitClose {
          observers -= observer
          sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener)
        }
      }

    override fun delete(key: String) {
      sharedPreferences.edit { remove(key) }
    }

    override fun deleteAll() {
      sharedPreferences.edit { clear() }
      observers.forEach { observer -> observer(null) }
    }
  }
