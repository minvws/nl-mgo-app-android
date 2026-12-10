package nl.rijksoverheid.mgo.feature.dashboard.uiSchema

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class UiSchemaScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun cards() {
    snapshotTestRule.snapshots {
      UiSchemaScreenContentCardsPreview()
    }
  }

  @Test
  fun dicomViewer() {
    snapshotTestRule.snapshots {
      UiSchemaScreenContentDicomViewerPreview()
    }
  }
}
