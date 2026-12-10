package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.compact

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.shimmer
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.theme.BackgroundsPrimary
import nl.rijksoverheid.mgo.component.theme.MgoTheme

@Composable
internal fun DicomViewerLoadingCompact(modifier: Modifier = Modifier) {
  val background = MaterialTheme.colorScheme.BackgroundsPrimary(!isSystemInDarkTheme()).copy(alpha = 0.08f)
  Column(modifier = modifier.shimmer()) {
    MgoCard(modifier = Modifier.padding(horizontal = 16.dp)) {
      Column(modifier = Modifier.padding(16.dp)) {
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
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .aspectRatio(1f)
          .padding(top = 16.dp)
          .background(background),
    )
  }
}

@PreviewLightDark
@Composable
internal fun DicomViewerLoadingCompactPreview() {
  MgoTheme {
    DicomViewerLoadingCompact(modifier = Modifier.fillMaxWidth())
  }
}
