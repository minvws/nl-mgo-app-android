package nl.rijksoverheid.mgo.feature.digid.vad

data class FetchConfirmUrlResult(
  val url: String,
  val tokenEndpoint: String,
  val codeVerifier: String,
)
