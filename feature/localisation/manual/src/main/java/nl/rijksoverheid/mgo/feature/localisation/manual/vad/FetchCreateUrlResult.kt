package nl.rijksoverheid.mgo.feature.localisation.manual.vad

data class FetchCreateUrlResult(
  val url: String,
  val tokenEndpoint: String,
  val codeVerifier: String,
)
