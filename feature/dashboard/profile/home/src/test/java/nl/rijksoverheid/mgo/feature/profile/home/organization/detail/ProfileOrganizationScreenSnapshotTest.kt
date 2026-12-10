package nl.rijksoverheid.mgo.feature.profile.home.organization.detail

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class ProfileOrganizationScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun preview() {
    snapshotTestRule.snapshots {
      ProfileOrganizationScreenPreview()
    }
  }

  @Test
  fun withoutAddress() {
    snapshotTestRule.snapshots {
      ProfileOrganizationScreenWithoutAddressPreview()
    }
  }
}
