package nl.rijksoverheid.mgo.data.vad.create

import java.net.URI

data class StartCreateResult(
  val requestUri: URI,
  val expiresInSeconds: Long,
)
