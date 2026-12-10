package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.BackgroundsTertiary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.R
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer.image.DicomViewerImage

@Composable
internal fun DicomViewerBottomSheetListItem(
  instance: DicomViewerStudy.Instance,
  organization: MgoOrganization,
  dataServiceId: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
) {
  ListItem(
    modifier = modifier,
    colors =
      ListItemDefaults.colors(
        containerColor = if (selected) MaterialTheme.colorScheme.BackgroundsTertiary() else ListItemDefaults.containerColor,
      ),
    headlineContent = { Text(text = instance.title) },
    supportingContent = { instance.description?.let { description -> Text(text = description) } },
    leadingContent = {
      Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
        DicomViewerImage(
          modifier = Modifier.fillMaxSize(),
          imageGatewayUrl = instance.thumbnailUrl,
          organization = organization,
          dataServiceId = dataServiceId,
          contentScale = ContentScale.Crop,
        )
        if (selected) {
          Image(painter = painterResource(R.drawable.ic_instance_selected), contentDescription = null)
        }
      }
    },
    trailingContent = {
    },
  )
}

@PreviewLightDark
@Composable
internal fun DicomViewerBottomSheetListItemPreview() {
  MgoTheme {
    val instance =
      DicomViewerStudy.Instance(
        renderUrl = "",
        thumbnailUrl = "",
        uuid = "",
        title = "Title",
        description = "Description",
      )
    DicomViewerBottomSheetListItem(
      modifier = Modifier.fillMaxWidth(),
      selected = false,
      instance = instance,
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
    )
  }
}

@PreviewLightDark
@Composable
internal fun DicomViewerBottomSheetListItemSelectedPreview() {
  MgoTheme {
    val instance =
      DicomViewerStudy.Instance(
        renderUrl = "",
        thumbnailUrl = "",
        uuid = "",
        title = "Title",
        description = "Description",
      )
    DicomViewerBottomSheetListItem(
      modifier = Modifier.fillMaxWidth(),
      selected = true,
      instance = instance,
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
    )
  }
}
