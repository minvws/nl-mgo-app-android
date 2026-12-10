plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.profile.about.accessibility"
}

dependencies {
  implementation(projects.framework.environment)
  testImplementation(testFixtures(projects.framework.environment))
}
