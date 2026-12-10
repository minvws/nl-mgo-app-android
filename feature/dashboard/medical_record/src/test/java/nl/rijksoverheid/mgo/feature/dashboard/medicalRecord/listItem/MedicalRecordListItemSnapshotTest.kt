package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.listItem

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class MedicalRecordListItemSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun loading() {
    snapshotTestRule.snapshots {
      MedicalRecordListItemLoadingPreview()
    }
  }

  @Test
  fun noData() {
    snapshotTestRule.snapshots {
      MedicalRecordListItemNoDataPreview()
    }
  }

  @Test
  fun loaded() {
    snapshotTestRule.snapshots {
      MedicalRecordListItemLoadedPreview()
    }
  }

  @Test
  fun hasError() {
    snapshotTestRule.snapshots {
      MedicalRecordListItemHasErrorPreview()
    }
  }
}
