package nl.rijksoverheid.mgo.navigation.onboarding

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import nl.rijksoverheid.mgo.feature.onboarding.carousel.OnboardingCarouselScreen
import nl.rijksoverheid.mgo.feature.onboarding.introduction.IntroductionScreen
import nl.rijksoverheid.mgo.feature.onboarding.proposition.PropositionOverviewScreen
import nl.rijksoverheid.mgo.feature.profile.advanced.SettingsAdvancedScreen
import nl.rijksoverheid.mgo.navigation.digid.DigidNavigation
import nl.rijksoverheid.mgo.navigation.mgoComposableExt

/**
 * Adds all the navigation destinations that can be found when going through the onboarding.
 * @param navController The nav controller used in this navigation.
 */
fun NavGraphBuilder.addOnboardingNavGraph(navController: NavController) {
  navigation<OnboardingNavigation.Root>(OnboardingNavigation.Introduction) {
    mgoComposableExt<OnboardingNavigation.Introduction> {
      IntroductionScreen(
        onNavigateToProposition = {
          navController.navigate(OnboardingNavigation.Carousel)
        },
        onNavigateToAdvancedSettings = {
          navController.navigate(OnboardingNavigation.AdvancedSettings)
        },
      )
    }

    mgoComposableExt<OnboardingNavigation.Carousel> {
      OnboardingCarouselScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
        onFinished = {
          navController.navigate(OnboardingNavigation.Proposition)
        },
      )
    }

    mgoComposableExt<OnboardingNavigation.Proposition> {
      PropositionOverviewScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
        onOnboardingFinished = {
          navController.navigate(DigidNavigation.Root)
        },
      )
    }

    mgoComposableExt<OnboardingNavigation.AdvancedSettings> {
      SettingsAdvancedScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }
  }
}
