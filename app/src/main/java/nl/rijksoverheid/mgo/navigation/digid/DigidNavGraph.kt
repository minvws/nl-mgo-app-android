package nl.rijksoverheid.mgo.navigation.digid

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import nl.rijksoverheid.mgo.MainViewModel
import nl.rijksoverheid.mgo.feature.digid.DigidLoginScreen
import nl.rijksoverheid.mgo.navigation.dashboard.DashboardNavigation
import nl.rijksoverheid.mgo.navigation.localisation.ManualLocalisationNavigation
import nl.rijksoverheid.mgo.navigation.mgoComposableExt

fun NavGraphBuilder.addDigidNavGraph(
  navController: NavController,
  mainViewModel: MainViewModel,
) {
  navigation<DigidNavigation.Root>(DigidNavigation.Login) {
    mgoComposableExt<DigidNavigation.Login> {
      val onNavigateBack: (() -> Unit)? =
        if (navController.previousBackStackEntry == null) {
          null
        } else {
          dropUnlessResumed { navController.popBackStack() }
        }

      DigidLoginScreen(
        onNavigateBack = onNavigateBack,
        onFinishedLogin = {
          val navigation = if (mainViewModel.getFinishedOnboarding()) DashboardNavigation.Root else ManualLocalisationNavigation.Root
          navController.navigate(navigation) {
            popUpTo(navController.graph.id) {
              inclusive = true
            }
          }
        },
      )
    }
  }
}
