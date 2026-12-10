package nl.rijksoverheid.mgo.component.mgo

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class MgoListItemCardSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun single() {
    snapshotTestRule.snapshots {
      MgoListItemCardSinglePreview()
    }
  }

  @Test
  fun cards() {
    snapshotTestRule.snapshots {
      MgoListItemCardsPreview()
    }
  }
}
