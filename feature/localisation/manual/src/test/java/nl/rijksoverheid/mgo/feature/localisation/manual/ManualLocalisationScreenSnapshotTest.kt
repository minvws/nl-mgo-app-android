package nl.rijksoverheid.mgo.feature.localisation.manual

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class ManualLocalisationScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun testIdle() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenIdlePreview()
    }
  }

  @Test
  fun testErrorServer() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenErrorServerPreview()
    }
  }

  @Test
  fun testErrorClient() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenErrorClientPreview()
    }
  }

  @Test
  fun testNotEmpty() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenPreview()
    }
  }

  @Test
  fun testOrganizationsAdded() {
    snapshotTestRule.snapshots {
      ManualLocalisationScreenSelectedOrganizationsPreview()
    }
  }
}
