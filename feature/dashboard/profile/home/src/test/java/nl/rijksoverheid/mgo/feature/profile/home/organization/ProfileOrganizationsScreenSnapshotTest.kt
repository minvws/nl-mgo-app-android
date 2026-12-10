package nl.rijksoverheid.mgo.feature.profile.home.organization

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class ProfileOrganizationsScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      ProfileOrganizationsScreenPreview()
    }
  }

  @Test
  fun empty() {
    snapshotTestRule.snapshots {
      ProfileOrganizationsScreenEmptyPreview()
    }
  }
}
