package nl.rijksoverheid.mgo.component.mgo.onboarding

import kotlinx.coroutines.test.runTest
import nl.rijksoverheid.mgo.framework.storage.keyvalue.TestKeyValueStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class OnboardingRepositoryTest {
  private val onboardingRepository = OnboardingRepository(keyValueStore = TestKeyValueStore())

  @Test
  fun testOnboardingIsNotFinishedByDefault() {
    // Then: Onboarding is not finished when nothing is stored
    assertFalse(onboardingRepository.getFinishedOnboarding())
  }

  @Test
  fun testSetFinishedOnboarding() =
    runTest {
      // When: Finishing onboarding
      onboardingRepository.setFinishedOnboarding(true)

      // Then: Onboarding is finished
      assertTrue(onboardingRepository.getFinishedOnboarding())

      // When: Resetting onboarding
      onboardingRepository.setFinishedOnboarding(false)

      // Then: Onboarding is not finished anymore
      assertFalse(onboardingRepository.getFinishedOnboarding())
    }
}
