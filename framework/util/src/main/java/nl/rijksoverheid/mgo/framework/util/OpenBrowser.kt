package nl.rijksoverheid.mgo.framework.util

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Opens a URL in a web browser using Chrome Custom Tabs if available,
 * falling back to the default browser if necessary.
 *
 * This function attempts to launch the given URL using Chrome Custom Tabs for
 * an optimized browsing experience. If Chrome is not available or disabled,
 * it falls back to a standard web browser intent.
 *
 * @param url The web address to open.
 */
fun Context.launchBrowser(url: String) {
  startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
}
