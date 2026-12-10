package nl.rijksoverheid.mgo.feature.onboarding.carousel

import nl.rijksoverheid.mgo.framework.snapshots.SnapshotTestRule
import org.junit.Rule
import org.junit.Test

internal class OnboardingCarouselScreenSnapshotTest {
  @get:Rule
  val snapshotTestRule = SnapshotTestRule()

  @Test
  fun page1() {
    snapshotTestRule.snapshots {
      OnboardingCarouselScreenPreview()
    }
  }

  @Test
  fun page2() {
    snapshotTestRule.snapshots {
      OnboardingCarouselScreenPage2Preview()
    }
  }

  @Test
  fun page3() {
    snapshotTestRule.snapshots {
      OnboardingCarouselScreenPage3Preview()
    }
  }
}
