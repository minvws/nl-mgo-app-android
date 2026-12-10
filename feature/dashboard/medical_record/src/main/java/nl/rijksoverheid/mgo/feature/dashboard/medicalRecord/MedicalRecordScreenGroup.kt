package nl.rijksoverheid.mgo.feature.dashboard.medicalRecord

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import getString
import nl.rijksoverheid.mgo.component.mgo.mgoListItemCardPosition
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.data.healthCategories.models.TEST_HEALTH_CATEGORY_GROUP_HEALTH
import nl.rijksoverheid.mgo.feature.dashboard.medicalRecord.listItem.MedicalRecordListItem

@Composable
fun MedicalRecordScreenGroup(
  group: HealthCategoryGroup,
  onClickListItem: (category: HealthCategoryGroup.HealthCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      modifier = Modifier.padding(bottom = 12.dp),
      text = LocalContext.current.getString(group.heading),
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
    )
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      group.categories.forEachIndexed { index, category ->
        val position = mgoListItemCardPosition(index = index, size = group.categories.size)
        MedicalRecordListItem(
          category = category,
          position = position,
          onClick = { onClickListItem(category) },
        )
      }
    }
  }
}

@PreviewLightDark
@Composable
internal fun MedicalRecordScreenGroupPreview() {
  MgoTheme {
    MedicalRecordScreenGroup(group = TEST_HEALTH_CATEGORY_GROUP_HEALTH, onClickListItem = {}, modifier = Modifier.padding(16.dp))
  }
}
