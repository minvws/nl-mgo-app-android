plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.localisation.manual"
}

dependencies {
  implementation(projects.component.organization)
  implementation(projects.data.organization)
  implementation(projects.data.healthCategories)
  implementation(projects.data.interoplab)
  implementation(projects.data.vad)
  implementation(projects.framework.environment)
  testImplementation(testFixtures(projects.data.healthCategories))
  testImplementation(testFixtures(projects.data.organization))
  testImplementation(testFixtures(projects.data.interoplab))
  testImplementation(testFixtures(projects.framework.storage))
}
