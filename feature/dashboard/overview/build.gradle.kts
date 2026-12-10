plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.dashboard.overview"
}

dependencies {
  implementation(projects.framework.storage)
  implementation(projects.data.healthCategories)
  implementation(projects.data.fhir)
  implementation(projects.component.healthCategories)
  implementation(projects.component.organization)
  implementation(projects.component.fhir)
  implementation(projects.data.organization)
  implementation(libs.reoderable)
  testImplementation(testFixtures(projects.framework.storage))
  testImplementation(testFixtures(projects.data.healthCategories))
  testImplementation(testFixtures(projects.data.fhir))
  testImplementation(testFixtures(projects.data.organization))
}
