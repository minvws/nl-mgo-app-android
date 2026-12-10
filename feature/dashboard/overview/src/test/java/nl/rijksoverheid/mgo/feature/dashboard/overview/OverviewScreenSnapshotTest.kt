package nl.rijksoverheid.mgo.feature.dashboard.overview

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class OverviewScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun noProviders() {
    snapshotTestRule.snapshots {
      OverviewScreenNoProvidersPreview()
    }
  }

  @Test
  fun noPinned() {
    snapshotTestRule.snapshots {
      OverviewScreenNoPinnedPreview()
    }
  }

  @Test
  fun withPinned() {
    snapshotTestRule.snapshots {
      OverviewScreenWithPinnedPreview()
    }
  }
}
