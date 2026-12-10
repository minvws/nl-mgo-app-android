package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class MedicalRecordScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun noProviders() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenNoProvidersPreview()
    }
  }

  @Test
  fun withProviders() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenWithProvidersPreview()
    }
  }

  @Test
  fun withProvidersAndError() {
    snapshotTestRule.snapshots {
      MedicalRecordScreenWithProvidersAndErrorPreview()
    }
  }
}
