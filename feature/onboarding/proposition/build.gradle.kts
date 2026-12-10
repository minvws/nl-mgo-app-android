plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.onboarding.proposition"
}

dependencies {
  implementation(projects.framework.environment)
  testImplementation(testFixtures(projects.framework.environment))
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(projects.framework.storage)
}
