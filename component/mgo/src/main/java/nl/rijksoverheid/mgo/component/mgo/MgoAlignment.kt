package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.Density

/**
 * Centers the last item within the leftover space when the combined size of all items
 * is smaller than the container (e.g. a short list, or a single empty-state item).
 *
 * Items before the last one are stacked normally, top to bottom, one after another.
 * The last item is then placed halfway through whatever space remains below them,
 * so it appears vertically centered in that leftover space rather than pinned to
 * the top or the bottom.
 *
 * Has no effect once there's enough content to fill or exceed the container (leftover
 * space becomes 0), so it's safe to use as the default arrangement even when the list
 * might later be scrollable with many items.
 */
val ListLastItemCenteredArrangement =
  object : Arrangement.Vertical {
    override fun Density.arrange(
      totalSize: Int,
      sizes: IntArray,
      outPositions: IntArray,
    ) {
      val consumedSize = sizes.fold(0) { a, b -> a + b }
      val remainingSize = (totalSize - consumedSize).coerceAtLeast(0)

      var current = 0
      sizes.forEachIndexed { index, size ->
        if (index == sizes.lastIndex) {
          // Center the last item in the leftover space instead of pinning it to the bottom
          outPositions[index] = current + remainingSize / 2
        } else {
          outPositions[index] = current
          current += size
        }
      }
    }
  }
