package nl.rijksoverheid.mgo.navigation.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import androidx.navigation.toRoute
import nl.rijksoverheid.mgo.feature.dashboard.editOverview.EditOverviewBottomSheet
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.HealthCategoryScreen
import nl.rijksoverheid.mgo.feature.dashboard.overview.OverviewScreen
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.UiSchemaScreen
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.fullscreen.DicomViewerFullScreen
import nl.rijksoverheid.mgo.navigation.localisation.ManualLocalisationNavigation
import nl.rijksoverheid.mgo.navigation.mgoComposableDialogExt
import nl.rijksoverheid.mgo.navigation.mgoComposableExt

/**
 * Adds all the navigation destinations that can be found in the overview bottom bar tab in the dashboard.
 *
 * @param rootNavController The top level nav controller.
 * @param navController The nav controller used in this navigation.
 */
fun NavGraphBuilder.addDashboardOverviewNavGraph(
  rootNavController: NavController,
  navController: NavController,
) {
  navigation<DashboardNavigation.Overview.Root>(DashboardNavigation.Overview.Home) {
    mgoComposableExt<DashboardNavigation.Overview.Home>(animate = false) { backStackEntry ->
      // Edit overview bottomsheet
      var showBottomSheet by remember { mutableStateOf(false) }
      if (showBottomSheet) {
        EditOverviewBottomSheet {
          showBottomSheet = false
        }
      }

      OverviewScreen(
        onNavigateToLocalisation = {
          rootNavController.navigate(ManualLocalisationNavigation.Root)
        },
        onNavigateToHealthCategory = { category ->
          navController.navigate(
            DashboardNavigation.Overview.HealthCareCategory(category = category),
          )
        },
        onShowBottomSheet = {
          showBottomSheet = true
        },
      )
    }

    mgoComposableExt<DashboardNavigation.Overview.HealthCareCategory> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.Overview.HealthCareCategory>()
      HealthCategoryScreen(
        category = route.category,
        onClickListItem = { organization, uiSchema ->
          navController.navigate(
            DashboardNavigation.Overview.UiSchema(
              organization = organization,
              referenceId = uiSchema,
              isSummary = true,
            ),
          )
        },
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.Overview.UiSchema> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.Overview.UiSchema>()
      UiSchemaScreen(
        organization = route.organization,
        referenceId = route.referenceId,
        isSummary = route.isSummary,
        onNavigateToReference = { organization, referenceId ->
          val uiSchema =
            DashboardNavigation.Overview.UiSchema(
              organization = organization,
              referenceId = referenceId,
              isSummary = false,
            )
          navController.navigate(uiSchema)
        },
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
        onNavigateToDicomViewer = { organization, selectedInstance, dataServiceId ->
          navController.navigate(
            DashboardNavigation.Overview.DicomViewerFullScreen(
              organization = organization,
              selectedInstance = selectedInstance,
              dataServiceId = dataServiceId,
            ),
          )
        },
      )
    }

    mgoComposableDialogExt<DashboardNavigation.Overview.DicomViewerFullScreen> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.Overview.DicomViewerFullScreen>()
      DicomViewerFullScreen(
        organization = route.organization,
        selectedInstance = route.selectedInstance,
        dataServiceId = route.dataServiceId,
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }
  }
}
