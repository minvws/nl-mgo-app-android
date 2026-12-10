package nl.rijksoverheid.mgo.feature.dashboard.overview.pinned

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import nl.rijksoverheid.mgo.component.theme.BackgroundsSecondary
import nl.rijksoverheid.mgo.component.theme.CategoriesRijkslint
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_ALLERGIES
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_PROBLEMS
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import kotlin.math.roundToInt
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

private val PinnedCardWidth = 182.dp
private val PinnedCardFallbackHeight = 120.dp
private val PinnedCardSpacing = 8.dp

@Composable
fun OverviewScreenPinned(
  pinned: List<HealthCategoryGroup.HealthCategory>,
  onClickAddPinned: () -> Unit,
  onClickPinned: (pinned: HealthCategoryGroup.HealthCategory) -> Unit,
  onReorderPinned: (pinned: List<HealthCategoryGroup.HealthCategory>) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (pinned.isEmpty()) return

  Column(modifier = modifier) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        modifier = Modifier.weight(1f),
        text = stringResource(CopyR.string.overview_favorites_heading),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
      )

      TextButton(
        onClick = onClickAddPinned,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.CategoriesRijkslint()),
      ) {
        Text(
          text = stringResource(CopyR.string.overview_favorites_action_edit),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    ReorderablePinnedGrid(
      pinned = pinned,
      onClickPinned = onClickPinned,
      onReorderPinned = onReorderPinned,
      modifier = Modifier.padding(top = 2.dp),
    )
  }
}

@Composable
private fun ReorderablePinnedGrid(
  pinned: List<HealthCategoryGroup.HealthCategory>,
  onClickPinned: (pinned: HealthCategoryGroup.HealthCategory) -> Unit,
  onReorderPinned: (pinned: List<HealthCategoryGroup.HealthCategory>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val density = LocalDensity.current
  var isDragging by remember { mutableStateOf(false) }
  var reorderedPinned by remember { mutableStateOf(pinned) }
  var measuredCardHeightPx by remember { mutableIntStateOf(0) }
  var gridTopInWindowPx by remember { mutableIntStateOf(0) }

  LaunchedEffect(pinned) {
    if (!isDragging) {
      reorderedPinned = pinned
    }
  }

  val lazyGridState = rememberLazyGridState()
  val reorderableLazyGridState =
    rememberReorderableLazyGridState(lazyGridState) { from, to ->
      reorderedPinned =
        reorderedPinned.toMutableList().apply {
          add(to.index, removeAt(from.index))
        }
      ViewCompat.performHapticFeedback(
        view,
        HapticFeedbackConstantsCompat.SEGMENT_FREQUENT_TICK,
      )
    }

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val columns =
      maxOf(
        2,
        ((maxWidth + PinnedCardSpacing) / (PinnedCardWidth + PinnedCardSpacing)).toInt(),
      )
    val rows = (reorderedPinned.size + columns - 1) / columns
    val cardHeight =
      if (measuredCardHeightPx > 0) {
        with(density) { measuredCardHeightPx.toDp() }
      } else {
        PinnedCardFallbackHeight
      }
    val gridHeight = cardHeight * rows + PinnedCardSpacing * (rows - 1).coerceAtLeast(0)
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val topAllowancePx = gridTopInWindowPx.coerceAtLeast(0)
    val topAllowance = with(density) { topAllowancePx.toDp() }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(gridHeight)
          .onGloballyPositioned { coordinates ->
            gridTopInWindowPx = coordinates.positionInWindow().y.roundToInt()
          }
          .graphicsLayer { clip = !isDragging }
          .zIndex(if (isDragging) 1f else 0f),
    ) {
      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier =
          Modifier
            .fillMaxWidth()
            .align(Alignment.TopStart)
            .offset { IntOffset(0, -topAllowancePx) }
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
            .requiredHeight(maxOf(gridHeight, screenHeight)),
        state = lazyGridState,
        contentPadding = PaddingValues(top = topAllowance),
        userScrollEnabled = false,
        horizontalArrangement = spacedBy(PinnedCardSpacing),
        verticalArrangement = spacedBy(PinnedCardSpacing),
      ) {
        items(reorderedPinned, key = { it.id }) { pinned ->
          ReorderableItem(reorderableLazyGridState, key = pinned.id) { isDraggingItem ->
            val elevation by animateDpAsState(if (isDraggingItem) 8.dp else 0.dp)

            Surface(
              modifier =
                Modifier.onSizeChanged { size ->
                  if (size.height > measuredCardHeightPx) {
                    measuredCardHeightPx = size.height
                  }
                },
              color = MaterialTheme.colorScheme.BackgroundsSecondary(),
              shadowElevation = elevation,
              tonalElevation = 0.dp,
              shape = CardDefaults.shape,
            ) {
              OverviewPinnedCard(
                category = pinned,
                onClick = { onClickPinned(pinned) },
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .longPressDraggableHandle(
                      onDragStarted = {
                        isDragging = true
                        ViewCompat.performHapticFeedback(
                          view,
                          HapticFeedbackConstantsCompat.GESTURE_START,
                        )
                      },
                      onDragStopped = {
                        isDragging = false
                        onReorderPinned(reorderedPinned)
                        ViewCompat.performHapticFeedback(
                          view,
                          HapticFeedbackConstantsCompat.GESTURE_END,
                        )
                      },
                    ),
              )
            }
          }
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
internal fun OverviewScreenPinnedPreview() {
  MgoTheme {
    OverviewScreenPinned(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(16.dp),
      pinned = listOf(TEST_HEALTH_CATEGORY_PROBLEMS, TEST_HEALTH_CATEGORY_ALLERGIES),
      onClickAddPinned = {},
      onClickPinned = {},
      onReorderPinned = {},
    )
  }
}
