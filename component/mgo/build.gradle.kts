plugins {
  id("AndroidComponentPlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.component.mgo"
}
dependencies {
  implementation(projects.framework.copy)
  implementation(projects.component.theme)
  implementation(libs.compose.material3)
  implementation(libs.compose.navigation)
  implementation(projects.framework.environment)
  implementation(projects.framework.util)
  implementation(projects.component.organization)
  implementation(projects.data.organization)
  implementation(projects.framework.storage)
  api(libs.androidx.material3.window.size.class1)
  testImplementation(libs.androidx.ui.test.junit4.android)
  testImplementation(testFixtures(projects.framework.environment))
  testImplementation(testFixtures(projects.data.organization))
  testImplementation(testFixtures(projects.framework.storage))
}
