plugins {
  id("AndroidFeaturePlugin")
}

android {
  namespace = "nl.rijksoverheid.mgo.feature.dashboard.uiSchema"
}

dependencies {
  implementation(projects.data.hcimParser)
  implementation(projects.data.fhir)
  implementation(libs.compose.navigation)
  implementation(projects.component.uiSchema)
  implementation(projects.data.pft)
  implementation(projects.component.organization)
  implementation(projects.component.pdfViewer)
  implementation(projects.component.pdf)
  implementation(projects.component.fhir)
  implementation(projects.data.dicom)
  implementation(projects.data.healthCategories)
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)
  implementation(libs.zoomable)
  implementation(libs.compose.shimmer)
  testImplementation(testFixtures(projects.framework.util))
  testImplementation(testFixtures(projects.data.fhir))
  testImplementation(testFixtures(projects.data.hcimParser))
  testImplementation(testFixtures(projects.data.pft))
  testImplementation(testFixtures(projects.framework.javascript))
}
