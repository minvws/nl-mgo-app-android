package nl.rijksoverheid.mgo.feature.profile.about.opensource

/**
 * Represents an open source library used in the app.
 */
data class OpenSourceLibrary(
  val name: String,
  val license: String?,
  val website: String?,
)
