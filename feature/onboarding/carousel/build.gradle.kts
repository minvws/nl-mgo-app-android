plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.onboarding.carousel"
}

dependencies {
  testImplementation(libs.compose.ui.test.junit4)
}
