package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.theme.ActionsTonalBackground
import nl.rijksoverheid.mgo.component.theme.CategoriesRijkslint
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsSecondary
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.R
import kotlin.math.roundToInt
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun DicomViewerImageScrubber(
  currentFrame: Int,
  totalFrames: Int,
  onSetFrame: (position: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    MgoCard(shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)) {
      FrameText(currentFrame = currentFrame, totalFrames = totalFrames, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    MgoCard(shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)) {
      Slider(
        modifier = Modifier.padding(16.dp),
        colors =
          SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.CategoriesRijkslint(),
            activeTrackColor = MaterialTheme.colorScheme.CategoriesRijkslint(),
            inactiveTrackColor = MaterialTheme.colorScheme.ActionsTonalBackground(),
          ),
        value = (currentFrame - 1).toFloat(),
        onValueChange = { position ->
          onSetFrame(position.roundToInt())
        },
        steps = totalFrames - 2,
        valueRange = 0f..(totalFrames - 1).toFloat(),
      )
    }
  }
}

@Composable
private fun FrameText(
  currentFrame: Int,
  totalFrames: Int,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painter = painterResource(R.drawable.ic_frame),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.SymbolsSecondary(),
    )
    Text(
      style = MaterialTheme.typography.bodyMedium,
      text =
        buildAnnotatedString {
          append(stringResource(CopyR.string.dicom_viewer_selected_instance_scrubber_frame))
          append(" ")
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(currentFrame.toString())
          }
          append(stringResource(CopyR.string.dicom_viewer_selected_instance_selected_instance, "", totalFrames))
        },
      color = MaterialTheme.colorScheme.LabelsSecondary(),
    )
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerImageScrubberPreview() {
  MgoTheme {
    DicomViewerImageScrubber(currentFrame = 1, totalFrames = 4, onSetFrame = {}, modifier = Modifier.padding(16.dp))
  }
}
