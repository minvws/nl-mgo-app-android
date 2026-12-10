package nl.rijksoverheid.mgo.feature.localisation.manual

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class ManualLocalisationScreenSearchTextFieldSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun empty() {
    snapshotTestRule.snapshots {
      ManualLocalisationSearchScreenTextFieldEmptyPreview()
    }
  }

  @Test
  fun loading() {
    snapshotTestRule.snapshots {
      ManualLocalisationSearchScreenTextFieldLoadingPreview()
    }
  }

  @Test
  fun searched() {
    snapshotTestRule.snapshots {
      ManualLocalisationSearchScreenTextFieldSearchedPreview()
    }
  }
}
