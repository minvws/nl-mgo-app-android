package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import kotlinx.coroutines.flow.distinctUntilChanged
import nl.rijksoverheid.mgo.component.theme.LabelsInvert
import nl.rijksoverheid.mgo.component.theme.StatesCritical
import kotlin.math.abs
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

/**
 * Lets the user swipe an organization from end to start to remove it. The swipe is not finished by itself:
 * [onRemove] is called when the swipe passes the threshold, so a confirmation can be shown first.
 * Set [resetSwipe] to true to move the item back, for example when the confirmation is cancelled.
 *
 * @param shape The shape of the content, so the remove background follows the same corners.
 * @param onRemove Called when the user swiped far enough to remove the organization.
 * @param resetSwipe Moves the item back to its original position when true.
 * @param onSwipeReset Called after the item is moved back.
 * @param content The organization to show on top of the remove background.
 */
@Composable
fun SwipeToRemoveOrganization(
  shape: Shape,
  onRemove: () -> Unit,
  resetSwipe: Boolean,
  onSwipeReset: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val dismissState = rememberSwipeToDismissBoxState()
  val currentOnRemove by rememberUpdatedState(onRemove)
  val currentOnSwipeReset by rememberUpdatedState(onSwipeReset)
  val onDismiss =
    remember(dismissState) {
      { _: SwipeToDismissBoxValue ->
        currentOnRemove()
      }
    }
  LaunchedEffect(resetSwipe) {
    if (resetSwipe) {
      dismissState.reset()
      currentOnSwipeReset()
    }
  }

  // Give haptic feedback when the swipe passes the threshold to remove the organization
  val view = LocalView.current
  val dismissThreshold = SwipeToDismissBoxDefaults.positionalThreshold(0f)
  LaunchedEffect(dismissState) {
    snapshotFlow {
      val offset =
        try {
          dismissState.requireOffset()
        } catch (_: IllegalStateException) {
          0f
        }
      abs(offset) >= dismissThreshold
    }.distinctUntilChanged()
      .collect { pastThreshold ->
        if (pastThreshold) {
          ViewCompat.performHapticFeedback(
            view,
            HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_ACTIVATE,
          )
        }
      }
  }

  SwipeToDismissBox(
    modifier = modifier,
    state = dismissState,
    enableDismissFromStartToEnd = false,
    onDismiss = onDismiss,
    backgroundContent = {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .clip(shape)
            .background(MaterialTheme.colorScheme.StatesCritical())
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_delete),
          contentDescription = stringResource(CopyR.string.organizations_remove_organization),
          tint = MaterialTheme.colorScheme.LabelsInvert(),
        )
      }
    },
  ) {
    content()
  }
}
