package nl.rijksoverheid.mgo.navigation.dashboard

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import androidx.navigation.toRoute
import nl.rijksoverheid.mgo.MainViewModel
import nl.rijksoverheid.mgo.feature.profile.about.accessibility.SettingsAboutAccessibilityScreen
import nl.rijksoverheid.mgo.feature.profile.about.home.SettingsAboutHomeScreen
import nl.rijksoverheid.mgo.feature.profile.about.home.versions.SettingsHomeVersionsScreen
import nl.rijksoverheid.mgo.feature.profile.about.opensource.SettingsAboutOpenSourceScreen
import nl.rijksoverheid.mgo.feature.profile.about.safety.SettingsAboutSafetyScreen
import nl.rijksoverheid.mgo.feature.profile.advanced.SettingsAdvancedScreen
import nl.rijksoverheid.mgo.feature.profile.display.SettingsDisplayScreen
import nl.rijksoverheid.mgo.feature.profile.home.ProfileScreen
import nl.rijksoverheid.mgo.feature.profile.home.organization.ProfileOrganizationsScreen
import nl.rijksoverheid.mgo.feature.profile.home.organization.detail.ProfileOrganizationScreen
import nl.rijksoverheid.mgo.navigation.localisation.ManualLocalisationNavigation
import nl.rijksoverheid.mgo.navigation.mgoComposableExt
import nl.rijksoverheid.mgo.navigation.onboarding.OnboardingNavigation

internal fun NavGraphBuilder.addDashboardProfileNavGraph(
  rootNavController: NavController,
  navController: NavController,
  mainViewModel: MainViewModel,
) {
  navigation<DashboardNavigation.Profile.Root>(DashboardNavigation.Profile.Home) {
    mgoComposableExt<DashboardNavigation.Profile.Home>(animate = false) {
      ProfileScreen(
        onClickOrganizations = {
          navController.navigate(DashboardNavigation.Profile.Organizations)
        },
        onNavigateToDisplaySettings = {
          navController.navigate(DashboardNavigation.Profile.Display)
        },
        onNavigateToAdvancedSettings = {
          navController.navigate(DashboardNavigation.Profile.Advanced)
        },
        onNavigateToAboutThisAppSettings = {
          navController.navigate(DashboardNavigation.Profile.About.Home)
        },
        onResetApp = {
          mainViewModel.resetApp()
          rootNavController.navigate(OnboardingNavigation.Root) {
            popUpTo(rootNavController.graph.id) {
              inclusive = true
            }
          }
        },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.Organizations> {
      ProfileOrganizationsScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
        onNavigateToOrganization = { organization ->
          navController.navigate(DashboardNavigation.Profile.Organization(organization))
        },
        onNavigateToLocalisation = {
          rootNavController.navigate(ManualLocalisationNavigation.Root)
        },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.Organization> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.Profile.Organization>()
      ProfileOrganizationScreen(
        organization = route.organization,
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.Display> {
      SettingsDisplayScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.Advanced> {
      SettingsAdvancedScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.About.Home> {
      SettingsAboutHomeScreen(
        onNavigateToSecureUse = {
          navController.navigate(DashboardNavigation.Profile.About.Safety)
        },
        onNavigateToOpenSource = {
          navController.navigate(DashboardNavigation.Profile.About.OpenSource)
        },
        onNavigateToAccessibility = {
          navController.navigate(DashboardNavigation.Profile.About.Accessibility)
        },
        onNavigateToVersions = {
          navController.navigate(DashboardNavigation.Profile.About.Versions)
        },
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.About.Versions> {
      SettingsHomeVersionsScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.About.Safety> {
      SettingsAboutSafetyScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.About.OpenSource> {
      SettingsAboutOpenSourceScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Profile.About.Accessibility> {
      SettingsAboutAccessibilityScreen(
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }
  }
}
