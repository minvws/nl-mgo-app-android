plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.digid"
}

dependencies {
  implementation(libs.lottie.compose)
  implementation(projects.component.organization)
  implementation(projects.data.organization)
  implementation(projects.framework.environment)
  implementation(projects.data.vad)
  testImplementation(testFixtures(projects.data.organization))
  testImplementation(testFixtures(projects.framework.environment))
  testImplementation(testFixtures(projects.framework.storage))
  testImplementation(testFixtures(projects.framework.util))
}
