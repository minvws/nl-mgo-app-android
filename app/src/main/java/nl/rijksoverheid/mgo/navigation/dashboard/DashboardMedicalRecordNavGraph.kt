package nl.rijksoverheid.mgo.navigation.dashboard

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
import androidx.navigation.toRoute
import nl.rijksoverheid.mgo.feature.dashboard.healthCategory.HealthCategoryScreen
import nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.MedicalRecordScreen
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.UiSchemaScreen
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.fullscreen.DicomViewerFullScreen
import nl.rijksoverheid.mgo.navigation.localisation.ManualLocalisationNavigation
import nl.rijksoverheid.mgo.navigation.mgoComposableDialogExt
import nl.rijksoverheid.mgo.navigation.mgoComposableExt

/**
 * Adds all the navigation destinations that can be found in the medical record bottom bar tab in the dashboard.
 *
 * @param rootNavController The top level nav controller.
 * @param navController The nav controller used in this navigation.
 */
fun NavGraphBuilder.addDashboardMedicalRecordNavGraph(
  rootNavController: NavController,
  navController: NavController,
) {
  navigation<DashboardNavigation.MedicalRecord.Root>(DashboardNavigation.MedicalRecord.Home) {
    mgoComposableExt<DashboardNavigation.MedicalRecord.Home>(animate = false) {
      MedicalRecordScreen(
        onNavigateToLocalisation = {
          rootNavController.navigate(ManualLocalisationNavigation.Root)
        },
        onNavigateToHealthCategory = { category ->
          navController.navigate(DashboardNavigation.MedicalRecord.HealthCareCategory(category = category))
        },
      )
    }

    mgoComposableExt<DashboardNavigation.MedicalRecord.HealthCareCategory> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.MedicalRecord.HealthCareCategory>()
      HealthCategoryScreen(
        category = route.category,
        onClickListItem = { organization, uiSchema ->
          navController.navigate(
            DashboardNavigation.MedicalRecord.UiSchema(
              organization = organization,
              referenceId = uiSchema,
              isSummary = true,
            ),
          )
        },
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }

    mgoComposableExt<DashboardNavigation.MedicalRecord.UiSchema> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.MedicalRecord.UiSchema>()
      UiSchemaScreen(
        organization = route.organization,
        referenceId = route.referenceId,
        isSummary = route.isSummary,
        onNavigateToReference = { organization, referenceId ->
          val uiSchema =
            DashboardNavigation.MedicalRecord.UiSchema(
              organization = organization,
              referenceId = referenceId,
              isSummary = false,
            )
          navController.navigate(uiSchema)
        },
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
        onNavigateToDicomViewer = { organization, selectedInstance, dataServiceId ->
          navController.navigate(
            DashboardNavigation.MedicalRecord.DicomViewerFullScreen(
              organization = organization,
              selectedInstance = selectedInstance,
              dataServiceId = dataServiceId,
            ),
          )
        },
      )
    }

    mgoComposableDialogExt<DashboardNavigation.MedicalRecord.DicomViewerFullScreen> { backStackEntry ->
      val route = backStackEntry.toRoute<DashboardNavigation.MedicalRecord.DicomViewerFullScreen>()
      DicomViewerFullScreen(
        organization = route.organization,
        selectedInstance = route.selectedInstance,
        dataServiceId = route.dataServiceId,
        onNavigateBack = dropUnlessResumed { navController.popBackStack() },
      )
    }
  }
}
