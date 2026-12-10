plugins {
  id("AndroidDataPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.data.vad"
  testFixtures {
    enable = true
  }
}

dependencies {
  api(libs.oauth2.oidc.sdk)
  implementation(projects.framework.environment)
  implementation(projects.framework.storage)
  testImplementation(testFixtures(projects.framework.storage))
}
