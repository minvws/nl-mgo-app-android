package nl.rijksoverheid.mgo.feature.onboarding.proposition

import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.TestEnvironmentRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class PropositionScreenViewModelTest {
  private fun createViewModel(
    environment: Environment,
    webUrl: String,
  ): PropositionScreenViewModel {
    val environmentRepository = TestEnvironmentRepository()
    environmentRepository.setEnvironment(environment)
    return PropositionScreenViewModel(
      webUrl = webUrl,
    )
  }

  @Test
  fun testGetPrivacyUrlForTst() {
    // Given: Tst environment
    val viewModel =
      createViewModel(
        environment = Environment.Tst(1, "mgo"),
        webUrl = "web.test.mgo.irealisatie.nl",
      )

    // When: Calling get privacy url
    val privacyUrl = viewModel.url

    // Then: Url is expected
    assertEquals("https://web.test.mgo.irealisatie.nl/privacy/toestemming", privacyUrl)
  }

  @Test
  fun testGetPrivacyUrlForAcc() {
    // Given: Acc environment
    val viewModel =
      createViewModel(
        environment = Environment.Acc(1, "mgo"),
        webUrl = "web.acc.mgo.irealisatie.nl",
      )

    // When: Calling get privacy url
    val privacyUrl = viewModel.url

    // Then: Url is expected
    assertEquals("https://web.acc.mgo.irealisatie.nl/privacy/toestemming", privacyUrl)
  }

  @Test
  fun testGetPrivacyUrlForProd() {
    // Given: Prod environment
    val viewModel =
      createViewModel(
        environment = Environment.Prod(1, "mgo"),
        webUrl = "web.acc.mgo.irealisatie.nl",
      )

    // When: Calling get privacy url
    val privacyUrl = viewModel.url

    // Then: Url is expected
    assertEquals("https://web.acc.mgo.irealisatie.nl/privacy/toestemming", privacyUrl)
  }

  @Test
  fun testGetPrivacyUrlForCustom() {
    // Given: Demo environment
    val viewModel =
      createViewModel(
        environment = Environment.Custom(1, "mgo", "https://google.nl"),
        webUrl = "google.nl",
      )

    // When: Calling get privacy url
    val privacyUrl = viewModel.url

    // Then: Url is expected
    assertEquals("https://google.nl/privacy/toestemming", privacyUrl)
  }
}
