package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.listItem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import getString
import nl.rijksoverheid.mgo.component.healthCategories.getColor
import nl.rijksoverheid.mgo.component.healthCategories.getDrawable
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicator
import nl.rijksoverheid.mgo.component.mgo.MgoProgressIndicatorType
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import nl.rijksoverheid.mgo.component.theme.SymbolsSecondary
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_PROBLEMS
import nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.R
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object MedicalRecordListItemTestTag {
  const val LIST_ITEM = "MedicalRecordListItem"
}

@Composable
internal fun MedicalRecordListItem(
  category: HealthCategoryGroup.HealthCategory,
  position: MgoListItemCardPosition,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (LocalInspectionMode.current) {
    MedicalRecordListItemContent(
      modifier = modifier,
      category = category,
      position = position,
      listItemState = MedicalRecordListItemState.LOADED,
      onClick = onClick,
    )
  } else {
    val viewModel =
      hiltViewModel<MedicalRecordListItemViewModel, MedicalRecordListItemViewModel.Factory>(
        creationCallback = { factory -> factory.create(category = category) },
        key = category.toString(),
      )
    val listItemState by viewModel.listItemState.collectAsState()
    MedicalRecordListItemContent(
      modifier = modifier,
      category = category,
      position = position,
      listItemState = listItemState,
      onClick = onClick,
    )
  }
}

@Composable
internal fun MedicalRecordListItemContent(
  category: HealthCategoryGroup.HealthCategory,
  position: MgoListItemCardPosition,
  listItemState: MedicalRecordListItemState,
  modifier: Modifier = Modifier,
  onClick: () -> Unit = {},
) {
  val context = LocalContext.current
  MgoListItemCard(
    modifier = modifier.testTag(MedicalRecordListItemTestTag.LIST_ITEM),
    position = position,
    headline = context.getString(category.heading),
    supporting = context.getString(category.shortDescription),
    onClick = onClick,
    leadingContent = {
      LeadingContent(
        listItemState = listItemState,
        category = category,
      )
    },
    trailingContent = {
      listItemState.TrailingContent()
    },
  )
}

@Composable
private fun LeadingContent(
  listItemState: MedicalRecordListItemState,
  category: HealthCategoryGroup.HealthCategory,
) {
  val iconColor = listItemState.getIconColor(category)
  AnimatedContent(
    targetState = iconColor,
    transitionSpec = {
      fadeIn() togetherWith fadeOut()
    },
  ) { iconColor ->
    Box(
      modifier = Modifier.size(32.dp).background(color = iconColor, shape = RoundedCornerShape(10.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(painter = painterResource(id = category.icon.getDrawable()), contentDescription = null, tint = iconColor.copy(alpha = 1f))
    }
  }
}

@Composable
private fun MedicalRecordListItemState.getIconColor(category: HealthCategoryGroup.HealthCategory) =
  when (this) {
    MedicalRecordListItemState.NO_DATA -> MaterialTheme.colorScheme.SymbolsSecondary().copy(alpha = 0.15f)
    else -> category.icon.getColor().copy(alpha = 0.15f)
  }

@Composable
private fun MedicalRecordListItemState.TrailingContent() {
  AnimatedContent(
    targetState = this,
    transitionSpec = {
      fadeIn() togetherWith fadeOut()
    },
  ) { state ->
    when (state) {
      MedicalRecordListItemState.LOADING -> TrailingContentLoading()
      MedicalRecordListItemState.LOADED -> TrailingContentLoaded()
      MedicalRecordListItemState.HAS_ERROR -> TrailingContentError()
      MedicalRecordListItemState.NO_DATA -> TrailingContentNoData()
    }
  }
}

@Composable
private fun TrailingContentLoading() {
  Box(modifier = Modifier.size(32.dp)) {
    MgoProgressIndicator(
      type = MgoProgressIndicatorType.SMALL,
    )
  }
}

@Composable
private fun TrailingContentLoaded() {
  Box(modifier = Modifier.size(32.dp))
}

@Composable
private fun TrailingContentError() {
  Box(modifier = Modifier.size(32.dp)) {
    Icon(painter = painterResource(R.drawable.ic_retry), contentDescription = null, tint = MaterialTheme.colorScheme.SymbolsPrimary())
  }
}

@Composable
private fun TrailingContentNoData() {
  Box(modifier = Modifier.size(32.dp)) {
    Text(
      text = stringResource(CopyR.string.common_no_data),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordListItemLoadingPreview() {
  MgoTheme {
    MedicalRecordListItemContent(
      category = TEST_HEALTH_CATEGORY_PROBLEMS,
      position = MgoListItemCardPosition.SINGLE,
      listItemState = MedicalRecordListItemState.LOADING,
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordListItemNoDataPreview() {
  MgoTheme {
    MedicalRecordListItemContent(
      category = TEST_HEALTH_CATEGORY_PROBLEMS,
      position = MgoListItemCardPosition.SINGLE,
      listItemState = MedicalRecordListItemState.NO_DATA,
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordListItemLoadedPreview() {
  MgoTheme {
    MedicalRecordListItemContent(
      category = TEST_HEALTH_CATEGORY_PROBLEMS,
      position = MgoListItemCardPosition.SINGLE,
      listItemState = MedicalRecordListItemState.LOADED,
    )
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordListItemHasErrorPreview() {
  MgoTheme {
    MedicalRecordListItemContent(
      category = TEST_HEALTH_CATEGORY_PROBLEMS,
      position = MgoListItemCardPosition.SINGLE,
      listItemState = MedicalRecordListItemState.HAS_ERROR,
    )
  }
}
