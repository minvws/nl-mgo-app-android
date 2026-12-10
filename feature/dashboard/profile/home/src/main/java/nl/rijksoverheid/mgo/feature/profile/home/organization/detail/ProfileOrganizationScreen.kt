package nl.rijksoverheid.mgo.feature.profile.home.organization.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoLargeTopAppBar
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.RemoveOrganizationDialog
import nl.rijksoverheid.mgo.component.mgo.getMgoAppBarScrollBehaviour
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.StatesCritical
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import timber.log.Timber
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

object ProfileOrganizationScreenTestTag {
  const val ADDRESS = "ProfileOrganizationScreenAddress"
  const val REMOVE_ORGANIZATION = "ProfileOrganizationScreenRemoveOrganization"
}

@Composable
fun ProfileOrganizationScreen(
  organization: MgoOrganization,
  onNavigateBack: () -> Unit,
) {
  val viewModel: ProfileOrganizationScreenViewModel = hiltViewModel()
  val context = LocalContext.current
  ProfileOrganizationScreenContent(
    organization = organization,
    onClickBack = onNavigateBack,
    onClickAddress = { address ->
      // Show the address in a maps app
      try {
        context.startActivity(Intent(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(address)}".toUri()))
      } catch (error: ActivityNotFoundException) {
        Timber.e(error, "No app found to show the address")
      }
    },
    onRemoveOrganization = {
      viewModel.removeOrganization(organization.id)
      onNavigateBack()
    },
  )
}

@Composable
private fun ProfileOrganizationScreenContent(
  organization: MgoOrganization,
  onClickBack: () -> Unit,
  onClickAddress: (address: String) -> Unit,
  onRemoveOrganization: () -> Unit,
) {
  val lazyListState = rememberLazyListState()
  val scrollBehavior = getMgoAppBarScrollBehaviour(lazyListState.canScrollForward, lazyListState.canScrollBackward)
  var showRemoveDialog by remember { mutableStateOf(false) }
  if (showRemoveDialog) {
    RemoveOrganizationDialog(
      organizationName = organization.name,
      onClickPositiveButton = {
        showRemoveDialog = false
        onRemoveOrganization()
      },
      onClickNegativeButton = { showRemoveDialog = false },
      onDismissRequest = { showRemoveDialog = false },
    )
  }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      MgoLargeTopAppBar(
        title = organization.name,
        scrollBehavior = scrollBehavior,
        onNavigateBack = onClickBack,
      )
    },
  ) { contentPadding ->
    LazyColumn(
      modifier = Modifier.padding(contentPadding),
      contentPadding = PaddingValues(16.dp),
      state = lazyListState,
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      // The address line can contain windows line endings
      val address = organization.address?.replace("\r\n", "\n")?.trim()
      if (!address.isNullOrEmpty()) {
        item {
          AddressCard(
            modifier = Modifier.testTag(ProfileOrganizationScreenTestTag.ADDRESS),
            address = address,
            onClick = { onClickAddress(address) },
          )
        }
      }

      item {
        RemoveOrganizationCard(
          modifier = Modifier.testTag(ProfileOrganizationScreenTestTag.REMOVE_ORGANIZATION),
          onClick = { showRemoveDialog = true },
        )
      }
    }
  }
}

@Composable
private fun AddressCard(
  address: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier.fillMaxWidth(), shape = MgoListItemCardPosition.SINGLE.getShape()) {
    ListItem(
      modifier = Modifier.clickable(onClick = onClick),
      verticalAlignment = Alignment.CenterVertically,
      overlineContent = {
        Text(
          text = stringResource(CopyR.string.organization_address),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.LabelsSecondary(),
        )
      },
      trailingContent = {
        Icon(
          imageVector = Icons.Outlined.Map,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.SymbolsPrimary(),
        )
      },
    ) {
      Text(
        text = address,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.LabelsPrimary(),
      )
    }
  }
}

@Composable
private fun RemoveOrganizationCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier.fillMaxWidth(), shape = MgoListItemCardPosition.SINGLE.getShape()) {
    ListItem(
      modifier = Modifier.clickable(onClick = onClick),
      verticalAlignment = Alignment.CenterVertically,
      leadingContent = {
        Icon(
          painter = painterResource(MgoR.drawable.ic_delete),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.StatesCritical(),
        )
      },
    ) {
      Text(
        text = stringResource(CopyR.string.organization_remove_organization_heading),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.StatesCritical(),
      )
    }
  }
}

@PreviewLightDark
@Composable
internal fun ProfileOrganizationScreenPreview() {
  MgoTheme {
    ProfileOrganizationScreenContent(
      organization = TEST_MGO_ORGANIZATION.copy(name = "Apotheek Paddepoel", address = "Dierenriemstraat 110\r\n9742 AK Groningen"),
      onClickBack = {},
      onClickAddress = {},
      onRemoveOrganization = {},
    )
  }
}

@PreviewLightDark
@Composable
internal fun ProfileOrganizationScreenWithoutAddressPreview() {
  MgoTheme {
    ProfileOrganizationScreenContent(
      organization = TEST_MGO_ORGANIZATION.copy(name = "Apotheek Paddepoel", address = null),
      onClickBack = {},
      onClickAddress = {},
      onRemoveOrganization = {},
    )
  }
}
