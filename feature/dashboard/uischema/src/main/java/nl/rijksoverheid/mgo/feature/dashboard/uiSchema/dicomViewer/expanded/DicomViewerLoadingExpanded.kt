package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.expanded

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.shimmer
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardLoading
import nl.rijksoverheid.mgo.component.theme.BackgroundsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.PreviewTabletLightDark

@Composable
internal fun DicomViewerLoadingExpanded(modifier: Modifier = Modifier) {
  val background = MaterialTheme.colorScheme.BackgroundsPrimary(!isSystemInDarkTheme()).copy(alpha = 0.08f)
  Row(modifier = modifier.shimmer()) {
    MgoCard(modifier = Modifier.fillMaxWidth(0.3f).fillMaxHeight()) {
      Column {
        MgoListItemCardLoading(hasImage = true, hasHeading = true)
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        MgoListItemCardLoading(hasImage = true, hasHeading = true)
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        MgoListItemCardLoading(hasImage = true)
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        MgoListItemCardLoading(hasImage = true, hasHeading = true)
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        MgoListItemCardLoading(hasImage = true, hasHeading = true)
      }
    }
    Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
      MgoListItemCardLoading()
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background),
      )
    }
  }
}

@PreviewTabletLightDark
@Composable
internal fun DicomViewerLoadingExpandedPreview() {
  MgoTheme {
    DicomViewerLoadingExpanded(modifier = Modifier.fillMaxWidth().padding(16.dp))
  }
}
