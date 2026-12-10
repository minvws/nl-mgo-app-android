plugins {
  id("AndroidFeaturePlugin")
  alias(libs.plugins.aboutLibraries)
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.profile.about.opensource"
}

dependencies {
  implementation(libs.aboutlibraries.compose)
}
