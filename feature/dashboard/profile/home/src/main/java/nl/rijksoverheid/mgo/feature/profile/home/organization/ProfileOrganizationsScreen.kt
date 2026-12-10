package nl.rijksoverheid.mgo.feature.profile.home.organization

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.rijksoverheid.mgo.component.mgo.ListLastItemCenteredArrangement
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyState
import nl.rijksoverheid.mgo.component.mgo.OrganizationsEmptyStateBottomButtons
import nl.rijksoverheid.mgo.component.mgo.RemoveOrganizationDialog
import nl.rijksoverheid.mgo.component.mgo.SwipeToRemoveOrganization
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object ProfileOrganizationsScreenTestTag {
  const val ORGANIZATION = "ProfileOrganizationsScreenOrganization"
  const val ADD_ORGANIZATIONS = "ProfileOrganizationsScreenAddOrganizations"
  const val EMPTY_STATE = "ProfileOrganizationsScreenEmptyState"
}

@Composable
fun ProfileOrganizationsScreen(
  onNavigateBack: () -> Unit,
  onNavigateToOrganization: (organization: MgoOrganization) -> Unit,
  onNavigateToLocalisation: () -> Unit,
) {
  val viewModel: ProfileOrganizationsScreenViewModel = hiltViewModel()
  val viewState by viewModel.viewState.collectAsStateWithLifecycle()
  ProfileOrganizationsScreenContent(
    viewState = viewState,
    onClickBack = onNavigateBack,
    onClickOrganization = onNavigateToOrganization,
    onClickAddOrganizations = onNavigateToLocalisation,
    onRemoveOrganization = viewModel::removeOrganization,
  )
}

@Composable
private fun ProfileOrganizationsScreenContent(
  viewState: ProfileOrganizationsScreenViewState,
  onClickBack: () -> Unit,
  onClickOrganization: (organization: MgoOrganization) -> Unit,
  onClickAddOrganizations: () -> Unit,
  onRemoveOrganization: (organizationId: String) -> Unit,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)
  val organizations = viewState.organizations
  val isEmpty = organizations?.isEmpty() == true
  var organizationPendingRemoval by remember { mutableStateOf<MgoOrganization?>(null) }
  var organizationSwipeToReset by remember { mutableStateOf<String?>(null) }
  organizationPendingRemoval?.let { organization ->
    // Ask the user to confirm before removing the organization. Move it back when the user cancels.
    RemoveOrganizationDialog(
      organizationName = organization.name,
      onClickPositiveButton = {
        onRemoveOrganization(organization.id)
        organizationPendingRemoval = null
      },
      onClickNegativeButton = {
        organizationSwipeToReset = organization.id
        organizationPendingRemoval = null
      },
      onDismissRequest = {
        organizationSwipeToReset = organization.id
        organizationPendingRemoval = null
      },
    )
  }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      MgoLargeTopAppBar(
        title = stringResource(CopyR.string.profile_healthcare_providers_heading),
        scrollBehavior = scrollBehavior,
        onNavigateBack = onClickBack,
      )
    },
    content = { contentPadding ->
      Column(modifier = Modifier.padding(contentPadding)) {
        LazyColumn(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(16.dp),
          state = lazyListState,
          verticalArrangement = if (isEmpty) ListLastItemCenteredArrangement else Arrangement.spacedBy(2.dp),
        ) {
          when {
            organizations == null -> {
              // Show nothing while the saved organizations are loading
            }

            organizations.isEmpty() -> {
              item {
                OrganizationsEmptyState(modifier = Modifier.testTag(ProfileOrganizationsScreenTestTag.EMPTY_STATE))
              }
            }

            else -> {
              item {
                Text(
                  modifier = Modifier.padding(bottom = 22.dp),
                  text = stringResource(CopyR.string.organizations_subheading),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.LabelsSecondary(),
                )
              }
              itemsIndexed(organizations, key = { _, organization -> organization.id }) { index, organization ->
                val position = if (index == 0) MgoListItemCardPosition.TOP else MgoListItemCardPosition.MIDDLE
                SwipeToRemoveOrganization(
                  shape = position.getShape(),
                  onRemove = { organizationPendingRemoval = organization },
                  resetSwipe = organizationSwipeToReset == organization.id,
                  onSwipeReset = { organizationSwipeToReset = null },
                ) {
                  ProfileOrganizationListItem(
                    modifier = Modifier.testTag(ProfileOrganizationsScreenTestTag.ORGANIZATION),
                    organization = organization,
                    position = position,
                    onClick = { onClickOrganization(organization) },
                  )
                }
              }
              item {
                AddOrganizationsListItem(
                  modifier = Modifier.testTag(ProfileOrganizationsScreenTestTag.ADD_ORGANIZATIONS),
                  onClick = onClickAddOrganizations,
                )
              }
            }
          }
        }

        if (isEmpty) {
          OrganizationsEmptyStateBottomButtons(
            onClickAddOrganizations = onClickAddOrganizations,
            isElevated = lazyListState.canScrollForward,
          )
        }
      }
    },
  )
}

@Composable
private fun ProfileOrganizationListItem(
  organization: MgoOrganization,
  position: MgoListItemCardPosition,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier, shape = position.getShape()) {
    ListItem(
      modifier = Modifier.clickable(onClick = onClick),
      // Center the monogram when the name spans multiple lines
      verticalAlignment = Alignment.CenterVertically,
      leadingContent = {
        OrganizationMonogram(organization = organization)
      },
      supportingContent =
        organization.city?.let { city ->
          {
            Text(
              text = city,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.LabelsSecondary(),
            )
          }
        },
    ) {
      Text(
        text = organization.name,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsPrimary(),
      )
    }
  }
}

@Composable
private fun OrganizationMonogram(organization: MgoOrganization) {
  val color = organization.getMonogramColor()
  Box(
    modifier =
      Modifier
        .size(40.dp)
        .background(color = color.copy(alpha = 0.15f), shape = CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = getMonogram(organization.name),
      style = MaterialTheme.typography.bodyMedium,
      color = color,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun AddOrganizationsListItem(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier, shape = MgoListItemCardPosition.BOTTOM.getShape()) {
    ListItem(
      modifier = Modifier.clickable(onClick = onClick),
      trailingContent = {
        Icon(
          painter = painterResource(MgoR.drawable.ic_add),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.SymbolsPrimary(),
        )
      },
    ) {
      Text(
        text = stringResource(CopyR.string.common_add_organizations),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsPrimary(),
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ProfileOrganizationsScreenPreview() {
  MgoTheme {
    ProfileOrganizationsScreenContent(
      viewState =
        ProfileOrganizationsScreenViewState(
          organizations =
            listOf(
              TEST_MGO_ORGANIZATION.copy(id = "1", name = "Huisartsenpraktijk Boddeus en Steenbergen", city = "Groningen"),
              TEST_MGO_ORGANIZATION.copy(id = "2", name = "Ommelander Ziekenhuis Groningen", city = "Groningen"),
              TEST_MGO_ORGANIZATION.copy(id = "3", name = "Rijksinstituut voor Volksgezondheid en Milieu (RIVM)", city = "Bilthoven"),
              TEST_MGO_ORGANIZATION.copy(id = "4", name = "Apotheek Paddepoel", city = "Groningen"),
              TEST_MGO_ORGANIZATION.copy(id = "5", name = "Lentis", city = "Nijmegen"),
            ),
        ),
      onClickBack = {},
      onClickAddOrganizations = {},
      onRemoveOrganization = {},
      onClickOrganization = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun ProfileOrganizationsScreenEmptyPreview() {
  MgoTheme {
    ProfileOrganizationsScreenContent(
      viewState = ProfileOrganizationsScreenViewState(organizations = listOf()),
      onClickBack = {},
      onClickAddOrganizations = {},
      onRemoveOrganization = {},
      onClickOrganization = {},
    )
  }
}
