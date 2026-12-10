package nl.rijksoverheid.mgo.component.mgo.window

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

data class DefaultLocalWindowSizeClass(
  val widthSizeClass: WindowWidthSizeClass,
)

val LocalWindowSizeClass = compositionLocalOf { DefaultLocalWindowSizeClass(WindowWidthSizeClass.Compact) }

/**
 * Wraps [content] with a [LocalWindowSizeClass] derived from the current preview dimensions.
 *
 * Use this in preview functions that contain composables relying on [LocalWindowSizeClass],
 * so the window size class reflects the preview device rather than a hardcoded value.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun ApplyWindowSizeForPreviews(content: @Composable () -> Unit) {
  val configuration = LocalConfiguration.current
  CompositionLocalProvider(
    LocalWindowSizeClass provides
      DefaultLocalWindowSizeClass(
        WindowSizeClass
          .calculateFromSize(
            DpSize(configuration.screenWidthDp.dp, configuration.screenHeightDp.dp),
          ).widthSizeClass,
      ),
  ) {
    content()
  }
}
