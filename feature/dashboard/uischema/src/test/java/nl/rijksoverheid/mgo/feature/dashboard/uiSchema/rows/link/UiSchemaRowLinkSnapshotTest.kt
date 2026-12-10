package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.rows.link

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class UiSchemaRowLinkSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun idle() {
    snapshotTestRule.snapshots {
      UiSchemaRowLinkIdlePreview()
    }
  }

  @Test
  fun loading() {
    snapshotTestRule.snapshots {
      UiSchemaRowLinkLoadingPreview()
    }
  }

  @Test
  fun downloaded() {
    snapshotTestRule.snapshots {
      UiSchemaRowLinkDownloadedPreview()
    }
  }

  @Test
  fun error() {
    snapshotTestRule.snapshots {
      UiSchemaRowLinkErrorPreview()
    }
  }
}
