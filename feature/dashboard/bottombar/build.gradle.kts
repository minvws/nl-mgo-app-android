plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.bottombar"
}

dependencies {
  implementation(libs.kotlin.reflect)
  implementation(projects.data.organization)
  implementation(projects.component.organization)
  testImplementation(testFixtures(projects.data.organization))
}
