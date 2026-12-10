package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.fullscreen

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerFullScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      DicomViewerFullScreenPreview()
    }
  }

  @Test
  fun scrubber() {
    snapshotTestRule.snapshots {
      DicomViewerFullScreenWithScrubberPreview()
    }
  }
}
