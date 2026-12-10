package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.expanded

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotDevices
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerContentExpandedSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots(devices = SnapshotDevices.Tablet) {
      DicomViewerContentExpandedPreview()
    }
  }

  @Test
  fun scrubber() {
    snapshotTestRule.snapshots(devices = SnapshotDevices.Tablet) {
      DicomViewerContentExpandedWithScrubberPreview()
    }
  }
}
