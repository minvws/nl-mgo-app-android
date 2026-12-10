package nl.rijksoverheid.mgo.feature.dashboard.overview

import nl.rijksoverheid.mgo.feature.dashboard.overview.pinned.OverviewScreenPinnedPreview
import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class OverviewScreenPinnedSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      OverviewScreenPinnedPreview()
    }
  }
}
