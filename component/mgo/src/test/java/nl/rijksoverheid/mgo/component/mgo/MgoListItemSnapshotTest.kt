package nl.rijksoverheid.mgo.component.mgo

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class MgoListItemSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      MgoListItemPreview()
    }
  }

  @Test
  fun disabled() {
    snapshotTestRule.snapshots {
      MgoListItemDisabledPreview()
    }
  }

  @Test
  fun trailing() {
    snapshotTestRule.snapshots {
      MgoListItemTrailingPreview()
    }
  }

  @Test
  fun trailingContent() {
    snapshotTestRule.snapshots {
      MgoListItemTrailingContentPreview()
    }
  }
}
