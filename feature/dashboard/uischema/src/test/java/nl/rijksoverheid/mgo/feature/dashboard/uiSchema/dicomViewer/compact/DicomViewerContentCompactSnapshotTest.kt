package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerContentCompactSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      DicomViewerContentCompactPreview()
    }
  }

  @Test
  fun scrubber() {
    snapshotTestRule.snapshots {
      DicomViewerContentCompactWithScrubberPreview()
    }
  }
}
