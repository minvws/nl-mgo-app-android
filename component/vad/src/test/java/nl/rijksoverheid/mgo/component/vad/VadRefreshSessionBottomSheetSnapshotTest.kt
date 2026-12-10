package nl.rijksoverheid.mgo.component.vad

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class VadRefreshSessionBottomSheetSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      VadRefreshSessionBottomSheetContentPreview()
    }
  }
}
