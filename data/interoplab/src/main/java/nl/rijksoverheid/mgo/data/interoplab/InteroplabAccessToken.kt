package nl.rijksoverheid.mgo.data.interoplab

import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import javax.inject.Inject
import javax.inject.Named

private const val KEY_INTEROPLAB_ACCESS_TOKEN = "KEY_INTEROPLAB_ACCESS_TOKEN"

/**
 * Provides access to the Interoplab access token used for development/testing purposes.
 *
 * [Interoplab](https://interoplab.eu/nl/) is used as a provider of test data. Requests to this
 * provider require an access token obtained through their authentication process, which must be
 * included with each request.
 */
class InteroplabAccessToken
  @Inject
  constructor(
    @Named("sharedPreferencesMgoKeyValueStorage") private val keyValueStorage: MgoKeyValueStorage,
  ) {
    fun get(): String =
      requireNotNull(keyValueStorage.get(KEY_INTEROPLAB_ACCESS_TOKEN)) {
        "Interoplab access token is not set"
      }

    fun save(accessToken: String) {
      keyValueStorage.save(KEY_INTEROPLAB_ACCESS_TOKEN, accessToken)
    }
  }
