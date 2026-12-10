package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerImageSnapshotTest {
  @get:Rule
  val defaultSnapshotRuleTest = SnapshotTestRule()

  @Test
  fun loading() {
    defaultSnapshotRuleTest.snapshots {
      DicomViewerImageLoadingPreview()
    }
  }

  @Test
  fun userLoading() {
    defaultSnapshotRuleTest.snapshots {
      DicomViewerImageLoadedPreview()
    }
  }

  @Test
  fun server() {
    defaultSnapshotRuleTest.snapshots {
      DicomViewerImageErrorPreview()
    }
  }
}
