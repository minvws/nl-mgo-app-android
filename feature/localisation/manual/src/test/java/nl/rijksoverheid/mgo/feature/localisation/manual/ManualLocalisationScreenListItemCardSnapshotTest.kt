package nl.rijksoverheid.mgo.feature.localisation.manual

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class ManualLocalisationScreenListItemCardSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenListItemCardPreview()
    }
  }

  @Test
  fun added() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenListItemCardAddedPreview()
    }
  }

  @Test
  fun notSupported() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenListItemCardNotSupportedPreview()
    }
  }
}
