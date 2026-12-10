package nl.rijksoverheid.mgo.feature.profile.display

import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.rijksoverheid.mgo.component.theme.theme.KEY_APP_THEME
import nl.rijksoverheid.mgo.framework.storage.keyvalue.MgoKeyValueStorage
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
internal class SettingsDisplayScreenViewModel
  @Inject
  constructor(
    @Named("ioDispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("sharedPreferencesMgoKeyValueStorage") private val keyValueStorage: MgoKeyValueStorage,
  ) : ViewModel() {
    // When the user has not chosen a theme yet, the app follows the system theme.
    val appTheme =
      keyValueStorage
        .observe<Int>(KEY_APP_THEME)
        .map { appTheme -> appTheme ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM }
        .stateIn(
          viewModelScope,
          SharingStarted.Lazily,
          keyValueStorage.get<Int>(KEY_APP_THEME) ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        )

    fun setTheme(appTheme: Int) {
      viewModelScope.launch(ioDispatcher) {
        keyValueStorage.save(KEY_APP_THEME, appTheme)
      }
    }
  }
