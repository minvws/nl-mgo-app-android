package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

@Composable
fun MgoBottomSheet(
  sheetState: SheetState,
  onDismissRequest: () -> Unit,
  dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
  modifier: Modifier = Modifier,
  wrapContentHeight: Boolean = false,
  dismissible: Boolean = true,
  content: @Composable ColumnScope.() -> Unit,
) {
  ModalBottomSheet(
    modifier = modifier,
    contentWindowInsets = { WindowInsets(0) },
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
    dragHandle = dragHandle,
    sheetGesturesEnabled = dismissible,
    properties =
      ModalBottomSheetProperties(
        shouldDismissOnBackPress = dismissible,
        shouldDismissOnClickOutside = dismissible,
      ),
  ) {
    // Don't let bottom sheet go inside the status bar as per design.
    Column(modifier = if (wrapContentHeight) Modifier else Modifier.fillMaxHeight(0.95f)) {
      SetCorrectStatusBarIconColor()
      content()
    }
  }
}

/**
 * Since we have a override in the app where you can select if you want to view the app in dark or light mode,
 * we also need to adjust the status bar color in a bottom sheet ourselves. If we don't do that it will just follow the system settings.
 */
@Composable
private fun SetCorrectStatusBarIconColor() {
  val view = LocalView.current
  (view.parent as? DialogWindowProvider)?.window?.let { window ->
    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isSystemInDarkTheme()
  }
}
