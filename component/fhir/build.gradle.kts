plugins {
  id("AndroidComponentPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.component.fhir"
}

dependencies {
  implementation(projects.data.fhir)
  implementation(projects.data.healthCategories)
  implementation(projects.data.interoplab)
  implementation(projects.component.organization)
  implementation(projects.framework.network)
  testImplementation(testFixtures(projects.data.fhir))
  testImplementation(testFixtures(projects.data.healthCategories))
  testImplementation(testFixtures(projects.framework.storage))
  testImplementation(testFixtures(projects.framework.test))
}
