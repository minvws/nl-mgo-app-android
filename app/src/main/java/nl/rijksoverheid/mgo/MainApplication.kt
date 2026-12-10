package nl.rijksoverheid.mgo

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.theme.theme.KEY_APP_THEME
import nl.rijksoverheid.mgo.component.theme.theme.setAppTheme
import nl.rijksoverheid.mgo.data.organization.OrganizationRepository
import nl.rijksoverheid.mgo.data.pft.PftRepository
import nl.rijksoverheid.mgo.data.vad.tokens.VadSessionStore
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import nl.rijksoverheid.mgo.init.AppInitializer
import timber.log.Timber
import timber.log.Timber.Forest.plant
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class MainApplication : Application() {
  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Inject
  lateinit var appInitializer: AppInitializer

  @Inject
  lateinit var pftRepository: PftRepository

  @Inject
  lateinit var organizationRepository: OrganizationRepository

  @Inject
  lateinit var vadSessionStore: VadSessionStore

  @Inject
  @Named("sharedPreferencesMgoKeyValueStorage")
  lateinit var keyValueStorage: MgoKeyValueStorage

  override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
      plant(Timber.DebugTree())
    }

    val appTheme = keyValueStorage.get<Int>(KEY_APP_THEME)
    setAppTheme(appTheme)

    // The VAD session timer does not advance while the device is asleep, so recalculate it when the app is opened again
    ProcessLifecycleOwner.get().lifecycle.addObserver(
      object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
          vadSessionStore.reevaluate()
        }
      },
    )

    applicationScope.launch(Dispatchers.IO) {
      launch { pftRepository.sync() }
      launch { organizationRepository.sync() }
    }
  }
}
