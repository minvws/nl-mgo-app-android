package nl.rijksoverheid.mgo.data.vad.confirm

import java.net.URI

data class StartConfirmResult(
  val requestUri: URI,
  val expiresInSeconds: Long,
)
