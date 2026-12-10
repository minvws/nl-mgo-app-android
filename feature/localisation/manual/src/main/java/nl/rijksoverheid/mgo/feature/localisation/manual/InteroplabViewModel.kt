package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.interoplab.InteroplabAccessToken
import nl.rijksoverheid.mgo.data.interoplab.auth.GetInteroplabAuthUrl
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Named

/**
 * Handles clicking on an Interoplab organization.
 *
 * Unlike other organizations, Interoplab requires an authentication flow in the browser before
 * we can add it: we request an auth URL, open it in the browser, and then receive the result via
 * a deeplink back into the app.
 *
 * This logic lives in a separate view model because it's for development purposes only, not for
 * production use.
 */
@HiltViewModel
class InteroplabViewModel
  @Inject
  constructor(
    private val organizationRepository: OrganizationRepository,
    private val getInteroplabAuthUrl: GetInteroplabAuthUrl,
    private val interoplabAccessToken: InteroplabAccessToken,
    @param:Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
  ) : ViewModel() {
    private val _navigateToDashboard = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val navigateToDashboard = _navigateToDashboard.asSharedFlow()

    private val _navigateToUrl = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val navigateToUrl = _navigateToUrl.asSharedFlow()
    private lateinit var organization: MgoOrganization

    fun onClickOrganization(organization: MgoOrganization) =
      viewModelScope.launch(ioDispatcher) {
        // Set the organization so we can save it later when the auth flow is complete
        this@InteroplabViewModel.organization = organization

        // Make request to get the url to authenticate
        val result = getInteroplabAuthUrl.invoke(organization)

        // When the request succeeds, open the browser
        result.onSuccess { url ->
          _navigateToUrl.tryEmit(url)
        }

        // When the request fails
        result.onFailure { error ->
          Timber.e(error, "Failed to get interoplab auth url")
        }
      }

    /**
     * Called when the browser returns to the app from the Interoplab authentication flow via a
     * deeplink, e.g. `mgo-tst://app/interoplab?access_code=...`.
     */
    fun handleDeeplink(uriString: String?) {
      val uri = uriString?.toUri()
      val accessToken = uri!!.getQueryParameter("access_code")!!

      interoplabAccessToken.save(accessToken)
      addOrganization(organization)
    }

    private fun addOrganization(organization: MgoOrganization) {
      organizationRepository.save(organization.id)
      _navigateToDashboard.tryEmit(Unit)
    }
  }
