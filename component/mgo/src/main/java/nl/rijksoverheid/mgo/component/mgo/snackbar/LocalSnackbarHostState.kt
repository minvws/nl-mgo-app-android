package nl.rijksoverheid.mgo.component.mgo.snackbar

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.compositionLocalOf

/**
 * Provides the dashboard [SnackbarHostState] so screens can show native snackbars.
 */
val LocalSnackbarHostState = compositionLocalOf { SnackbarHostState() }
