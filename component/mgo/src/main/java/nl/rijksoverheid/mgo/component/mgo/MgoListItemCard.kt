package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.MgoTheme

object MgoListItemCardTestTag {
  const val CARD = "MgoListItemCard"
}

enum class MgoListItemCardPosition {
  SINGLE,
  TOP,
  MIDDLE,
  BOTTOM,
}

@Composable
fun MgoListItemCard(
  position: MgoListItemCardPosition,
  headline: String,
  supporting: String?,
  modifier: Modifier = Modifier,
  leadingContent: (@Composable () -> Unit)? = null,
  trailing: String? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  disabled: Boolean = false,
) {
  MgoCard(modifier = modifier.testTag(MgoListItemCardTestTag.CARD), shape = position.getShape()) {
    MgoListItem(
      headline = headline,
      supporting = supporting,
      leadingContent = leadingContent,
      trailing = trailing,
      trailingContent = trailingContent,
      onClick = onClick,
      disabled = disabled,
    )
  }
}

/**
 * The position of the item at [index] in a list of [size] cards, so the list gets rounded outer corners.
 */
fun mgoListItemCardPosition(
  index: Int,
  size: Int,
): MgoListItemCardPosition =
  when {
    size == 1 -> MgoListItemCardPosition.SINGLE
    index == 0 -> MgoListItemCardPosition.TOP
    index == size - 1 -> MgoListItemCardPosition.BOTTOM
    else -> MgoListItemCardPosition.MIDDLE
  }

fun MgoListItemCardPosition.getShape() =
  when (this) {
    MgoListItemCardPosition.SINGLE -> RoundedCornerShape(16.dp)
    MgoListItemCardPosition.TOP -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    MgoListItemCardPosition.MIDDLE -> RoundedCornerShape(4.dp)
    MgoListItemCardPosition.BOTTOM -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
  }

@Composable
@PreviewLightDark
internal fun MgoListItemCardSinglePreview() {
  MgoTheme {
    MgoListItemCard(position = MgoListItemCardPosition.SINGLE, headline = "Headline", supporting = "Supporting")
  }
}

@Composable
@PreviewLightDark
internal fun MgoListItemCardsPreview() {
  MgoTheme {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = spacedBy(2.dp)) {
      MgoListItemCard(position = MgoListItemCardPosition.TOP, headline = "Headline", supporting = "Supporting")
      MgoListItemCard(position = MgoListItemCardPosition.MIDDLE, headline = "Headline", supporting = "Supporting")
      MgoListItemCard(position = MgoListItemCardPosition.MIDDLE, headline = "Headline", supporting = "Supporting")
      MgoListItemCard(position = MgoListItemCardPosition.BOTTOM, headline = "Headline", supporting = "Supporting")
    }
  }
}
