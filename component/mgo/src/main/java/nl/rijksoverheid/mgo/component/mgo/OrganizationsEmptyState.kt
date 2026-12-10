package nl.rijksoverheid.mgo.component.mgo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

/**
 * The empty state to show when the user has not added any organizations yet.
 *
 * @param modifier The [Modifier] to be applied.
 */
@Composable
fun OrganizationsEmptyState(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Image(
      modifier = Modifier.size(160.dp),
      painter = painterResource(id = R.drawable.illustration_organizations_empty),
      contentDescription = null,
    )
    Text(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(top = 24.dp),
      text = stringResource(id = CopyR.string.common_no_organizations_heading),
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center,
    )
    Text(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(top = 8.dp),
      text = stringResource(id = CopyR.string.common_no_organizations_subheading),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.LabelsSecondary(),
      textAlign = TextAlign.Center,
    )
  }
}

/**
 * The bottom buttons to show together with [OrganizationsEmptyState], with a button to add organizations.
 *
 * @param onClickAddOrganizations Called when the add organizations button is clicked.
 * @param isElevated If the buttons should be shown elevated, for example when the content behind it can scroll.
 */
@Composable
fun OrganizationsEmptyStateBottomButtons(
  onClickAddOrganizations: () -> Unit,
  isElevated: Boolean,
) {
  MgoBottomButtons(
    primaryButton =
      MgoBottomButton(
        text = stringResource(CopyR.string.common_add_organizations),
        icon = R.drawable.plus,
        iconSize = 24.dp,
        onClick = onClickAddOrganizations,
        theme = MgoButtonTheme.SOLID,
      ),
    isElevated = isElevated,
  )
}

@PreviewLightDark
@Composable
internal fun OrganizationsEmptyStatePreview() {
  MgoTheme {
    OrganizationsEmptyState(modifier = Modifier.padding(16.dp))
  }
}
