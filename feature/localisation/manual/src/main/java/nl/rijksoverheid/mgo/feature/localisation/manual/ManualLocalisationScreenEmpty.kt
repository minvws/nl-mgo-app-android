package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun ManualLocalisationScreenEmpty(
  heading: String,
  subheading: String,
  @DrawableRes image: Int,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Image(modifier = Modifier.width(125.dp), painter = painterResource(image), contentDescription = null)
    Text(
      modifier = Modifier.padding(top = 24.dp),
      text = heading,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
    )
    Text(
      modifier = Modifier.padding(top = 8.dp),
      text = subheading,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
      textAlign = TextAlign.Center,
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenEmptyPreview() {
  MgoTheme {
    ManualLocalisationScreenEmpty(
      modifier = Modifier.padding(16.dp),
      heading = stringResource(CopyR.string.search_organization_error_client_heading),
      subheading = stringResource(CopyR.string.errorstate_clientside_subheading),
      image = MgoR.drawable.illustration_no_internet,
    )
  }
}
