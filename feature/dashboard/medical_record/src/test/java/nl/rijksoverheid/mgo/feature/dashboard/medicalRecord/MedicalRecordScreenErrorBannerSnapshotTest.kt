package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class MedicalRecordScreenErrorBannerSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun loading() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenErrorBannerLoadingPreview()
    }
  }

  @Test
  fun serverError() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenErrorBannerServerErrorPreview()
    }
  }

  @Test
  fun userError() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenErrorBannerUserErrorPreview()
    }
  }
}
