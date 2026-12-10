package nl.rijksoverheid.mgo.feature.dashboard.uiSchema.dicomViewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.window.ApplyWindowSizeForPreviews
import nl.rijksoverheid.mgo.component.mgo.window.LocalWindowSizeClass
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.PreviewTabletLightDark
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY
import nl.rijksoverheid.mgo.data.dicom.testModels.TEST_DICOM_VIEWER_STUDY_INSTANCE

@Composable
internal fun DicomViewerMenu(
  study: DicomViewerStudy,
  organization: MgoOrganization,
  dataServiceId: String,
  selectedInstance: DicomViewerStudy.Instance,
  onClickInstance: (instance: DicomViewerStudy.Instance) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacedBy = if (LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Expanded) 0.dp else 2.dp
  LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacedBy)) {
    study.series.forEachIndexed { serieIndex, serie ->
      item {
        val paddingTop =
          when {
            serieIndex == 0 -> 16.dp
            LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Expanded -> 16.dp
            else -> 32.dp
          }
        Text(
          modifier = Modifier.padding(top = paddingTop, start = 16.dp, end = 16.dp, bottom = 12.dp),
          text = serie.title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.LabelsSecondary(),
          fontWeight = FontWeight.SemiBold,
        )
      }

      itemsIndexed(serie.instances) { index, instance ->
        val shape =
          when {
            selectedInstance == instance -> RoundedCornerShape(16.dp)
            serie.instances.size == 1 -> RoundedCornerShape(16.dp)
            index == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            index == serie.instances.lastIndex -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
            else -> RectangleShape
          }

        DicomViewerBottomSheetListItem(
          modifier = Modifier.clip(shape).clickable { onClickInstance(instance) },
          instance = instance,
          organization = organization,
          dataServiceId = dataServiceId,
          selected = instance == selectedInstance,
        )

        val isLastInstanceOfLastSerie = index == serie.instances.lastIndex && serieIndex == study.series.lastIndex
        if (LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Expanded && !isLastInstanceOfLastSerie) {
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }
      }
    }
  }
}

@Composable
@PreviewLightDark
internal fun DicomViewerMenuPreview() {
  MgoTheme {
    DicomViewerMenu(
      modifier = Modifier.wrapContentSize(),
      study = TEST_DICOM_VIEWER_STUDY,
      organization = TEST_MGO_ORGANIZATION,
      dataServiceId = "61",
      selectedInstance = TEST_DICOM_VIEWER_STUDY_INSTANCE,
      onClickInstance = {},
    )
  }
}

@Composable
@PreviewTabletLightDark
internal fun DicomViewerMenuTabletPreview() {
  MgoTheme {
    ApplyWindowSizeForPreviews {
      MgoCard {
        DicomViewerMenu(
          modifier = Modifier.wrapContentSize(),
          study = TEST_DICOM_VIEWER_STUDY,
          organization = TEST_MGO_ORGANIZATION,
          dataServiceId = "61",
          selectedInstance = TEST_DICOM_VIEWER_STUDY_INSTANCE,
          onClickInstance = {},
        )
      }
    }
  }
}
