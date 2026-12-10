package nl.rijksoverheid.mgo.feature.dashboard.bottombar

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.mgo.snackbar.LocalSnackbarHostState
import nl.rijksoverheid.mgo.component.mgo.snackbar.MgoSnackbarHost
import nl.rijksoverheid.mgo.component.theme.ActionsSolidBackground
import nl.rijksoverheid.mgo.component.theme.ActionsTonalBackground
import nl.rijksoverheid.mgo.component.theme.BackgroundsSecondary
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsSecondary
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object DashboardBottomBarScreenTestTag {
  const val SCREEN = "DashboardBottomBarScreen"
}

/**
 * Composable that shows the a screen with bottom bar. The dashboard screen is the root screen of the app that shows after inputting the
 * local pin code (apart from if the user has not completed the initial onboarding, then that will be shown first).
 *
 * @param overviewStartDestination The start destination of the overview tab.
 * @param overviewNavGraph The navigation graph of the overview tab.
 * @param medicalRecordStartDestination The start destination of the medical record tab.
 * @param medicalRecordNavGraph The navigation graph of the medical record tab.
 * @param profileStartDestination The start destination of the profile tab.
 * @param profileNavGraph The navigation graph of the profile tab.
 */
@Composable
fun DashboardBottomBarScreen(
  overviewStartDestination: Any,
  overviewNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
  medicalRecordStartDestination: Any,
  medicalRecordNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
  profileStartDestination: Any,
  profileNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
) {
  val viewModel = hiltViewModel<DashboardBottomBarScreenViewModel>()
  DashboardBottomBarScreenContent(
    organizationRemoved = viewModel.organizationRemoved,
    overviewStartDestination = overviewStartDestination,
    overviewNavGraph = overviewNavGraph,
    medicalRecordStartDestination = medicalRecordStartDestination,
    medicalRecordNavGraph = medicalRecordNavGraph,
    profileStartDestination = profileStartDestination,
    profileNavGraph = profileNavGraph,
  )
}

@Composable
fun DashboardBottomBarScreenContent(
  organizationRemoved: SharedFlow<String>,
  overviewStartDestination: Any,
  overviewNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
  medicalRecordStartDestination: Any,
  medicalRecordNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
  profileStartDestination: Any,
  profileNavGraph: NavGraphBuilder.(navController: NavController) -> Unit,
) {
  val navigateToRootOfGraph = remember { MutableSharedFlow<Int>(extraBufferCapacity = 1) }
  val coroutineScope = rememberCoroutineScope()
  val bottomBarItems = BottomBarItem.entries
  val pagerState = rememberPagerState(pageCount = { bottomBarItems.size })
  val snackbarHostState = remember { SnackbarHostState() }
  val view = LocalView.current
  val resources = LocalResources.current
  var snackbarJob by remember { mutableStateOf<Job?>(null) }
  LaunchedEffect(organizationRemoved) {
    organizationRemoved.collectLatest { organizationName ->
      snackbarJob?.cancel()
      snackbarHostState.currentSnackbarData?.dismiss()
      ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.CONFIRM)
      snackbarJob =
        coroutineScope.launch {
          snackbarHostState.showSnackbar(resources.getString(CopyR.string.toast_organization_removed_heading, organizationName))
        }
    }
  }

  CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
    Scaffold(
      modifier = Modifier.testTag(DashboardBottomBarScreenTestTag.SCREEN),
      snackbarHost = { MgoSnackbarHost(hostState = snackbarHostState) },
      content = { contentPadding ->
        HorizontalPager(
          modifier = Modifier.consumeWindowInsets(contentPadding).padding(contentPadding),
          state = pagerState,
          userScrollEnabled = false,
        ) { position ->
          val bottomBarItem = bottomBarItems[position]
          val navController = rememberNavController()
          LaunchedEffect(Unit) {
            // Navigate to the root of nav controller if requested
            navigateToRootOfGraph.collectLatest {
              if (position == it) {
                navController.navigate(navController.graph.findStartDestination().id)
              }
            }
          }
          val startDestination =
            when (bottomBarItem.route) {
              BottomBarItemNavigation.Profile -> profileStartDestination
              BottomBarItemNavigation.MedicalRecord -> medicalRecordStartDestination
              BottomBarItemNavigation.Overview -> overviewStartDestination
            }
          NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
          ) {
            when (bottomBarItem.route) {
              BottomBarItemNavigation.Profile -> profileNavGraph(navController)
              BottomBarItemNavigation.MedicalRecord -> medicalRecordNavGraph(navController)
              BottomBarItemNavigation.Overview -> overviewNavGraph(navController)
            }
          }
        }
      },
      bottomBar = {
        BottomNavigationBar(
          currentRoute = bottomBarItems[pagerState.currentPage].route,
          onClickItem = { position ->
            // If we are selecting a different item, navigate to that screen
            val isDifferentItem = position != pagerState.currentPage
            if (isDifferentItem) {
              coroutineScope.launch {
                pagerState.scrollToPage(position)
              }
              return@BottomNavigationBar
            }

            // If re selecting the item, navigate to the root of that nav controller
            navigateToRootOfGraph.tryEmit(pagerState.currentPage)
          },
        )
      },
    )
  }
}

@Composable
private fun BottomNavigationBar(
  currentRoute: BottomBarItemNavigation,
  onClickItem: (position: Int) -> Unit,
) {
  BottomAppBar(
    containerColor = MaterialTheme.colorScheme.BackgroundsSecondary(),
    contentColor = MaterialTheme.colorScheme.ActionsSolidBackground(),
  ) {
    BottomBarItem.entries.forEachIndexed { index, item ->
      val isSelected = item.route == currentRoute
      NavigationBarItem(
        modifier = Modifier.testTag(item.testTag),
        icon = {
          val iconId =
            if (isSelected) {
              item.selectedIconId
            } else {
              item.deselectedIconId
            }
          Icon(painter = painterResource(id = iconId), contentDescription = null)
        },
        label = {
          val fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
          Text(stringResource(item.titleId), style = MaterialTheme.typography.labelSmall, fontWeight = fontWeight)
        },
        selected = isSelected,
        onClick = {
          onClickItem(index)
        },
        colors =
          NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.ActionsSolidBackground(),
            selectedTextColor = MaterialTheme.colorScheme.ActionsSolidBackground(),
            unselectedIconColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            unselectedTextColor = MaterialTheme.colorScheme.SymbolsSecondary(),
            indicatorColor = MaterialTheme.colorScheme.ActionsTonalBackground(),
          ),
      )
    }
  }
}

@DefaultPreviews
@Composable
internal fun DashboardBottomBarScreenPreview() {
  MgoTheme {
    BottomNavigationBar(
      currentRoute = BottomBarItemNavigation.Overview,
      onClickItem = {},
    )
  }
}
