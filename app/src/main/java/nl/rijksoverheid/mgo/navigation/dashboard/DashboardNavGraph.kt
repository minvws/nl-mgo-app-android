package nl.rijksoverheid.mgo.navigation.dashboard

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import nl.rijksoverheid.mgo.MainViewModel
import nl.rijksoverheid.mgo.feature.dashboard.bottombar.DashboardBottomBarScreen

internal fun NavGraphBuilder.addDashboardNavGraph(
  rootNavController: NavController,
  mainViewModel: MainViewModel,
) {
  navigation<DashboardNavigation.Root>(DashboardNavigation.BottomBar) {
    composable<DashboardNavigation.BottomBar> {
      DashboardBottomBarScreen(
        overviewStartDestination = DashboardNavigation.Overview.Root,
        overviewNavGraph = { navController ->
          addDashboardOverviewNavGraph(rootNavController = rootNavController, navController = navController)
        },
        medicalRecordStartDestination = DashboardNavigation.MedicalRecord.Root,
        medicalRecordNavGraph = { navController ->
          addDashboardMedicalRecordNavGraph(rootNavController = rootNavController, navController = navController)
        },
        profileStartDestination = DashboardNavigation.Profile.Root,
        profileNavGraph = { navController ->
          addDashboardProfileNavGraph(
            mainViewModel = mainViewModel,
            rootNavController = rootNavController,
            navController = navController,
          )
        },
      )
    }
  }
}
