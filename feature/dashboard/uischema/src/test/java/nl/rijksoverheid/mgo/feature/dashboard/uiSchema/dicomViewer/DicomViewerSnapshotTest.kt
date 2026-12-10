package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotDevices
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerSnapshotTest {
  @get:Rule
  val defaultSnapshotRuleTest = SnapshotTestRule()

  @Test
  fun loading() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.All) {
      DicomViewerContentLoadingPreview()
    }
  }

  @Test
  fun loaded() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.All) {
      DicomViewerLoadedPreview()
    }
  }

  @Test
  fun error() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.All) {
      DicomViewerErrorPreview()
    }
  }
}
