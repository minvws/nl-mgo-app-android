package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotDevices
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class DicomViewerErrorStateSnapshotTest {
  @get:Rule
  val defaultSnapshotRuleTest = SnapshotTestRule()

  @Test
  fun user() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.Tablet) {
      DicomViewerErrorUserStatePreview()
    }
  }

  @Test
  fun userLoading() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.All) {
      DicomViewerErrorUserStateLoadingPreview()
    }
  }

  @Test
  fun server() {
    defaultSnapshotRuleTest.snapshots(devices = SnapshotDevices.All) {
      DicomViewerErrorServerStatePreview()
    }
  }
}
