@file:Suppress("ktlint:standard:filename")

package nl.rijksoverheid.mgo.component.theme

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview

@Preview(device = Devices.TABLET, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(device = Devices.TABLET, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class PreviewTabletLightDark
