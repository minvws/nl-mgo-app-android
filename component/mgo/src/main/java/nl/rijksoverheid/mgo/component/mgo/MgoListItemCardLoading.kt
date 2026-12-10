package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.BackgroundsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme

@Composable
fun MgoListItemCardLoading(
  modifier: Modifier = Modifier,
  hasImage: Boolean = false,
  hasHeading: Boolean = false,
) {
  val background = MaterialTheme.colorScheme.BackgroundsPrimary(!isSystemInDarkTheme()).copy(alpha = 0.08f)
  MgoCard(modifier = modifier) {
    Column(modifier = Modifier.padding(16.dp)) {
      if (hasHeading) {
        Text(
          modifier =
            Modifier
              .fillMaxWidth(0.4f)
              .padding(bottom = 16.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(background),
          text = "",
        )
      }
      Row {
        if (hasImage) {
          Box(
            modifier =
              Modifier
                .padding(end = 12.dp)
                .size(56.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(background),
          )
        }
        Column {
          Text(
            modifier =
              Modifier
                .fillMaxWidth(0.4f)
                .clip(RoundedCornerShape(16.dp))
                .background(background),
            text = "",
          )
          Text(
            modifier =
              Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(background),
            text = "",
          )
        }
      }
    }
  }
}

@Composable
@PreviewLightDark
internal fun MgoListItemCardLoadingPreview() {
  MgoTheme {
    MgoListItemCardLoading(modifier = Modifier.padding(16.dp))
  }
}

@Composable
@PreviewLightDark
internal fun MgoListItemCardLoadingWithImagePreview() {
  MgoTheme {
    MgoListItemCardLoading(hasImage = true, modifier = Modifier.padding(16.dp))
  }
}

@Composable
@PreviewLightDark
internal fun MgoListItemCardLoadingWithImageAndHeadingPreview() {
  MgoTheme {
    MgoListItemCardLoading(hasImage = true, hasHeading = true, modifier = Modifier.padding(16.dp))
  }
}
