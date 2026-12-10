package nl.rijksoverheid.mgo.data.vad.login

data class LoginTokens(
  val idToken: String,
  val accessToken: String,
  val refreshToken: String,
)
