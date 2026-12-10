package nl.rijksoverheid.mgo.feature.dashboard.overview.pinned

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class OverviewPinnedCardSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      OverviewPinnedCardPreview()
    }
  }

  @Test
  fun multiline() {
    snapshotTestRule.snapshots {
      OverviewPinnedMultilineCardPreview()
    }
  }

  @Test
  fun loading() {
    snapshotTestRule.snapshots {
      OverviewPinnedCardLoadingPreview()
    }
  }
}
