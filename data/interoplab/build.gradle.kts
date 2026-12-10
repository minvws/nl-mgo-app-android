plugins {
  id("AndroidDataPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.data.interoplab"
  testFixtures {
    enable = true
  }
}

dependencies {
  implementation(projects.framework.storage)
  implementation(projects.component.organization)
  implementation(projects.framework.environment)
  testImplementation(testFixtures(projects.framework.environment))
  testFixturesImplementation(projects.component.organization)
}
