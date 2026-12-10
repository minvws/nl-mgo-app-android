package nl.rijksoverheid.mgo.feature.onboarding.proposition

import android.net.Uri
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class PropositionScreenViewModel
  @Inject
  constructor(
    @Named("webUrl") private val webUrl: String,
  ) : ViewModel() {
    val url =
      Uri
        .Builder()
        .scheme("https")
        .encodedAuthority(webUrl.removePrefix("https://"))
        .appendPath("privacy")
        .appendPath("toestemming")
        .toString()
  }
