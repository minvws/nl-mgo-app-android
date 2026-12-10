package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.expanded

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotDevices
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerLoadingExpandedSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots(devices = SnapshotDevices.Tablet) {
      DicomViewerLoadingExpandedPreview()
    }
  }
}
