package nl.rijksoverheid.mgo.framework.test

import okhttp3.OkHttpClient

val TEST_OKHTTP_CLIENT: OkHttpClient by lazy {
  ForceOkHttpJvmPlatform.install()
  OkHttpClient.Builder().build()
}
