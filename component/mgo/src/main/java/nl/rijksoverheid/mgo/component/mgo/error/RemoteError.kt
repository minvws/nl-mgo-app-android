package nl.rijksoverheid.mgo.component.mgo.error

import nl.rijksoverheid.mgo.component.mgo.R
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

enum class RemoteError {
  USER,
  SERVER,
}

fun RemoteError.getImage() =
  when (this) {
    RemoteError.USER -> R.drawable.illustration_no_internet
    RemoteError.SERVER -> R.drawable.illustration_no_access
  }

fun RemoteError.getSubheading() =
  when (this) {
    RemoteError.SERVER -> CopyR.string.errorstate_serverside_subheading
    RemoteError.USER -> CopyR.string.errorstate_clientside_subheading
  }
