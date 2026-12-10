plugins {
  id("AndroidDataPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.data.dicom"
  testFixtures {
    enable = true
  }
}

dependencies {
  implementation(projects.framework.javascript)
  implementation(projects.component.organization)
  implementation(projects.component.fhir)
  testImplementation(testFixtures(projects.framework.javascript))
}
