package nl.rijksoverheid.mgo.feature.profile.about.opensource

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import nl.rijksoverheid.mgo.component.mgo.MgoCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.mgo.MgoTopAppBar
import nl.rijksoverheid.mgo.component.mgo.getShape
import nl.rijksoverheid.mgo.component.mgo.mgoListItemCardPosition
import nl.rijksoverheid.mgo.component.theme.DefaultPreviews
import nl.rijksoverheid.mgo.component.theme.LabelsPrimary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import nl.rijksoverheid.mgo.framework.util.launchBrowser
import java.io.InputStream
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun SettingsAboutOpenSourceScreen(onNavigateBack: () -> Unit) {
  val context = LocalContext.current
  val libs by produceLibraries {
    context.getAboutLibrariesJson()
  }
  val libraries =
    libs?.libraries?.map { lib ->
      OpenSourceLibrary(
        name = lib.name,
        license = lib.licenses.firstOrNull()?.name,
        website = lib.website,
      )
    } ?: listOf()
  SettingsAboutOpenSourceScreenContent(
    libraries = libraries,
    onClickBack = onNavigateBack,
  )
}

@Composable
fun SettingsAboutOpenSourceScreenContent(
  libraries: List<OpenSourceLibrary>,
  onClickBack: () -> Unit,
) {
  val context = LocalContext.current
  Scaffold(
    topBar = {
      MgoTopAppBar(
        title = stringResource(CopyR.string.settings_about_this_app_open_source),
        onNavigateBack = onClickBack,
      )
    },
    content = { contentPadding ->
      LazyColumn(modifier = Modifier.padding(contentPadding), contentPadding = PaddingValues(16.dp)) {
        item {
          MgoCard(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 32.dp),
            shape = MgoListItemCardPosition.SINGLE.getShape(),
          ) {
            Text(
              modifier = Modifier.padding(16.dp),
              text = stringResource(id = CopyR.string.settings_about_this_app_open_source_subheading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.LabelsPrimary(),
            )
          }
        }
        items(libraries.size) { position ->
          val library = libraries[position]
          val website = library.website
          SettingsAboutOpenSourceListItem(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            library = library,
            position = mgoListItemCardPosition(index = position, size = libraries.size),
            onClick = website?.let { { context.launchBrowser(website) } },
          )
        }
      }
    },
  )
}

@Composable
private fun SettingsAboutOpenSourceListItem(
  library: OpenSourceLibrary,
  position: MgoListItemCardPosition,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  MgoCard(modifier = modifier, shape = position.getShape()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clickable(enabled = onClick != null) { onClick?.invoke() }
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = library.name,
          style = MaterialTheme.typography.bodyMedium,
        )
        val license = library.license
        if (license != null) {
          // The supporting text is limited to two lines, unless the user has set a large font size.
          val limitLines = LocalDensity.current.fontScale < 1.3f
          Text(
            text = license,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.LabelsSecondary(),
            maxLines = if (limitLines) 2 else Int.MAX_VALUE,
            overflow = if (limitLines) TextOverflow.Ellipsis else TextOverflow.Clip,
          )
        }
      }
      if (onClick != null) {
        Icon(
          modifier = Modifier.padding(start = 16.dp),
          imageVector = Icons.AutoMirrored.Default.OpenInNew,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.SymbolsPrimary(),
        )
      }
    }
  }
}

private fun Context.getAboutLibrariesJson(): String {
  val inputStream: InputStream = resources.openRawResource(R.raw.aboutlibraries)
  return inputStream.bufferedReader().use { it.readText() }
}

@DefaultPreviews
@Composable
internal fun SettingsAboutOpenSourceScreenPreview() {
  MgoTheme {
    SettingsAboutOpenSourceScreenContent(
      libraries =
        listOf(
          OpenSourceLibrary(name = "Library #1", license = "Apache License 2.0", website = "https://example.com/1"),
          OpenSourceLibrary(name = "Library #2", license = "Apache License 2.0", website = "https://example.com/2"),
          OpenSourceLibrary(name = "Library #3", license = "Apache License 2.0", website = "https://example.com/3"),
        ),
      onClickBack = {},
    )
  }
}
