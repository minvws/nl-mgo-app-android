plugins {
  id("AndroidComponentPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.component.vad"
}

dependencies {
  implementation(projects.data.vad)
  testImplementation(projects.framework.environment)
  testImplementation(testFixtures(projects.framework.storage))
  implementation(projects.component.mgo)
  implementation(projects.component.theme)
  implementation(projects.framework.copy)
}
