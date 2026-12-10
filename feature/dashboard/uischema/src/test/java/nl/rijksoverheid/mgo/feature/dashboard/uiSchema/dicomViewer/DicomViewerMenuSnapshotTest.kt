package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotDevices
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerMenuSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun previewPhone() {
    snapshotTestRule.snapshots {
      DicomViewerMenuPreview()
    }
  }

  @Test
  fun previewTablet() {
    snapshotTestRule.snapshots(devices = SnapshotDevices.Tablet) {
      DicomViewerMenuPreview()
    }
  }
}
