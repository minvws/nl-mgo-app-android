package nl.rijksoverheid.mgo.component.mgo.snackbar

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.BackgroundsInvert
import nl.rijksoverheid.mgo.component.theme.LabelsInvert

/**
 * App-styled [SnackbarHost] with fixed background, text color and typography.
 */
@Composable
fun MgoSnackbarHost(
  hostState: SnackbarHostState,
  modifier: Modifier = Modifier,
) {
  SnackbarHost(hostState = hostState, modifier = modifier) { data ->
    val actionLabel = data.visuals.actionLabel
    Snackbar(
      modifier = Modifier.padding(16.dp),
      containerColor = MaterialTheme.colorScheme.BackgroundsInvert(),
      contentColor = MaterialTheme.colorScheme.LabelsInvert(),
      actionContentColor = MaterialTheme.colorScheme.LabelsInvert(),
      action =
        actionLabel?.let { label ->
          {
            TextButton(onClick = { data.performAction() }) {
              Text(text = label, style = MaterialTheme.typography.bodySmall)
            }
          }
        },
    ) {
      Text(
        text = data.visuals.message,
        style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}
