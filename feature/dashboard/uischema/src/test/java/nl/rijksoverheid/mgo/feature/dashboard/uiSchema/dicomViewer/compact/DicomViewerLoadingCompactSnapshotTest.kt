package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerLoadingCompactSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      DicomViewerLoadingCompactPreview()
    }
  }
}
