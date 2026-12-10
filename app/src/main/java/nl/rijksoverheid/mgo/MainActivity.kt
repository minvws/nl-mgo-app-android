package nl.rijksoverheid.mgo

import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import nl.rijksoverheid.mgo.component.mgo.MgoAlertDialog
import nl.rijksoverheid.mgo.component.mgo.window.DefaultLocalWindowSizeClass
import nl.rijksoverheid.mgo.component.mgo.window.LocalWindowSizeClass
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.vad.VadRefreshSessionBottomSheet
import nl.rijksoverheid.mgo.component.vad.VadRefreshSessionBottomSheetViewModel
import nl.rijksoverheid.mgo.devicerooted.DeviceRootedDialog
import nl.rijksoverheid.mgo.navigation.dashboard.addDashboardNavGraph
import nl.rijksoverheid.mgo.navigation.digid.DigidNavigation
import nl.rijksoverheid.mgo.navigation.digid.addDigidNavGraph
import nl.rijksoverheid.mgo.navigation.localisation.addManualLocalisationNavGraph
import nl.rijksoverheid.mgo.navigation.onboarding.addOnboardingNavGraph
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

/**
 * The app has a single activity architecture, which means this is the entry point to the app and only activity.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
  private val viewModel: MainViewModel by viewModels()

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      val textSelectionColors =
        TextSelectionColors(
          handleColor = Color.Red,
          backgroundColor = Color.Red,
        )

      val windowWidthSizeClass = calculateWindowSizeClass(this).widthSizeClass
      CompositionLocalProvider(
        LocalTextSelectionColors provides textSelectionColors,
        LocalWindowSizeClass provides DefaultLocalWindowSizeClass(windowWidthSizeClass),
      ) {
        MgoTheme(modifier = Modifier.fillMaxSize()) {
          val startDestination = remember { viewModel.getStartDestination() }
          val navController = rememberNavController()

          val textSelectionColors =
            TextSelectionColors(
              handleColor = MaterialTheme.colorScheme.ActionsGhostText(),
              backgroundColor = MaterialTheme.colorScheme.ActionsGhostText().copy(alpha = 0.2f),
            )
          CompositionLocalProvider(LocalTextSelectionColors provides textSelectionColors) {
            // The main navigation
            RootNavigation(
              navController = navController,
              startDestination = startDestination,
              viewModel = viewModel,
            )

            // Set if taking screenshots is enabled or not
            CheckFlagSecure(viewModel = viewModel)

            // Handle navigating to a dialog to display
            HandleNavigateDialog(viewModel = viewModel, navController = navController)

            // Device rooted dialog
            DeviceRootedDialog(show = false)

            // Handle VAD timeout
            HandleVadRefreshSession(navController = navController)

            // Show a dialog if user takes a screenshot
            HandleScreenshotDetection()

            // Set correct status bar icon colors for selected theme
            val darkTheme = isSystemInDarkTheme()
            LaunchedEffect(darkTheme) {
              WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !darkTheme
            }
          }
        }
      }
    }
  }

  override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
    if (ev?.actionMasked == MotionEvent.ACTION_DOWN) {
      viewModel.onUserActive()
    }
    return super.dispatchTouchEvent(ev)
  }

  @Composable
  private fun CheckFlagSecure(viewModel: MainViewModel) {
    LaunchedEffect(Unit) {
      viewModel.flagSecureFeatureToggle.collectLatest { enabled ->
        if (enabled) {
          window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
          )
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }
    }
  }

  @Composable
  private fun RootNavigation(
    navController: NavHostController,
    startDestination: Any,
    viewModel: MainViewModel,
  ) {
    NavHost(
      navController = navController,
      startDestination = startDestination,
      enterTransition = { EnterTransition.None },
      exitTransition = { ExitTransition.None },
    ) {
      addOnboardingNavGraph(navController = navController)
      addDashboardNavGraph(rootNavController = navController, mainViewModel = viewModel)
      addManualLocalisationNavGraph(navController = navController)
      addDigidNavGraph(navController = navController, mainViewModel = viewModel)
    }
  }

  @Composable
  private fun HandleNavigateDialog(
    viewModel: MainViewModel,
    navController: NavController,
  ) {
    LaunchedEffect(Unit) {
      viewModel.navigateDialog.collectLatest { screen ->
        navController.navigate(screen) {
          launchSingleTop = true
        }
      }
    }
  }

  @Composable
  private fun HandleVadRefreshSession(navController: NavHostController) {
    val viewModel: VadRefreshSessionBottomSheetViewModel = hiltViewModel()

    LaunchedEffect(Unit) {
      viewModel.loggedOut.collectLatest {
        navController.navigate(DigidNavigation.Root) {
          popUpTo(navController.graph.id) {
            inclusive = true
          }
        }
      }
    }

    VadRefreshSessionBottomSheet(viewModel = viewModel)
  }

  @Composable
  private fun HandleScreenshotDetection() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      var showDialog by remember { mutableStateOf(false) }
      if (showDialog) {
        MgoAlertDialog(
          heading = stringResource(CopyR.string.screenshotalert_heading),
          subHeading = stringResource(CopyR.string.screenshotalert_subheading),
          positiveButtonText = stringResource(CopyR.string.screenshotalert_action),
          positiveButtonTextColor = MaterialTheme.colorScheme.ActionsGhostText(),
          onClickPositiveButton = { showDialog = false },
          onDismissRequest = { showDialog = false },
        )
      }

      val screenCaptureCallback =
        remember {
          ScreenCaptureCallback {
            showDialog = true
          }
        }

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer =
          LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_START -> {
                registerScreenCaptureCallback(mainExecutor, screenCaptureCallback)
              }

              Lifecycle.Event.ON_STOP -> {
                unregisterScreenCaptureCallback(screenCaptureCallback)
              }

              else -> {}
            }
          }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
        }
      }
    }
  }
}
