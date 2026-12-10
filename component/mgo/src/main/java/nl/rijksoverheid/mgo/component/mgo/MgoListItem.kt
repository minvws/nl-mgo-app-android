package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme

object MgoListItem {
  const val LIST_ITEM = "MgoListItem"
}

@Composable
fun MgoListItem(
  headline: String,
  supporting: String?,
  modifier: Modifier = Modifier,
  leadingContent: (@Composable () -> Unit)? = null,
  trailing: String? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  disabled: Boolean = false,
) {
  ListItem(
    modifier =
      modifier
        .height(IntrinsicSize.Max)
        .clickable(enabled = onClick != null) {
          onClick?.invoke()
        }.testTag(MgoListItem.LIST_ITEM),
    headlineContent = {
      val color = if (disabled) MaterialTheme.colorScheme.LabelsSecondary() else MaterialTheme.colorScheme.LabelsPrimary()
      Text(text = headline, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    },
    supportingContent = {
      Text(text = supporting ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.LabelsSecondary())
    },
    leadingContent = leadingContent,
    trailingContent = {
      if (trailing != null) {
        Box(modifier = Modifier.fillMaxHeight().padding(vertical = 2.dp), contentAlignment = Alignment.TopCenter) {
          Text(
            text = trailing,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
          )
        }
      } else if (trailingContent != null) {
        Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
          trailingContent()
        }
      }
    },
  )
}

@PreviewLightDark
@Composable
internal fun MgoListItemPreview() {
  MgoTheme {
    MgoListItem(headline = "Headline", supporting = "Supporting")
  }
}

@PreviewLightDark
@Composable
internal fun MgoListItemDisabledPreview() {
  MgoTheme {
    MgoListItem(headline = "Headline", supporting = "Supporting", disabled = true)
  }
}

@PreviewLightDark
@Composable
internal fun MgoListItemTrailingPreview() {
  MgoTheme {
    MgoListItem(headline = "Headline", supporting = "Supporting", trailing = "Trailing")
  }
}

@PreviewLightDark
@Composable
internal fun MgoListItemTrailingContentPreview() {
  MgoTheme {
    MgoListItem(headline = "Headline", supporting = "Supporting", trailingContent = { Checkbox(checked = true, onCheckedChange = {}) })
  }
}
