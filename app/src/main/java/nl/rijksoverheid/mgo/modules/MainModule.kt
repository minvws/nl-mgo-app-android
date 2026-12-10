package nl.rijksoverheid.mgo.modules

import android.content.Context
import android.os.Build
import com.scottyab.rootbeer.RootBeer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import nl.nl.rijksoverheid.mgo.framework.network.auth.MgoAuthentication
import nl.rijksoverheid.mgo.BuildConfig
import nl.rijksoverheid.mgo.data.healthCategories.GetDataSetsFromDisk
import nl.rijksoverheid.mgo.devicerooted.ShowDeviceRootedDialog
import nl.rijksoverheid.mgo.framework.environment.Environment
import nl.rijksoverheid.mgo.framework.environment.EnvironmentRepository
import nl.rijksoverheid.mgo.framework.storage.keyvalue.KeyValueStore
import java.io.File
import java.time.Clock
import javax.inject.Named
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
internal object MainModule {
  @Provides
  @Singleton
  @Named("cacheDir")
  fun provideCacheDir(
    @ApplicationContext context: Context,
  ): File = context.cacheDir

  @Provides
  @Singleton
  @Named("systemUTC")
  fun provideClockUTC(): Clock = Clock.systemUTC()

  @Provides
  @Singleton
  @Named("systemDefaultZone")
  fun provideClockDefaultZone(): Clock = Clock.systemDefaultZone()

  @Provides
  @Singleton
  fun provideShowDeviceRootedDialog(
    @ApplicationContext context: Context,
    @Named("keyValueStore") keyValueStore: KeyValueStore,
  ): ShowDeviceRootedDialog {
    val rootBeer = RootBeer(context)
    return ShowDeviceRootedDialog(rootBeer = rootBeer, keyValueStore = keyValueStore)
  }

  @Named("appFlavor")
  @Provides
  fun provideAppFlavor(): String = BuildConfig.FLAVOR

  @Named("isDebug")
  @Provides
  fun provideIsDebug(): Boolean = BuildConfig.DEBUG

  @Named("versionName")
  @Provides
  fun provideVersionName(): String = BuildConfig.VERSION_NAME

  @Named("versionCode")
  @Provides
  fun provideVersionCode(): Int = BuildConfig.VERSION_CODE

  @Named("deeplinkHost")
  @Provides
  fun provideDeeplinkHost(): String = BuildConfig.DEEPLINK_HOST

  @Provides
  fun provideMgoAuthentication(): MgoAuthentication {
    val basicAuthUser = BuildConfig.BASIC_AUTH_USER
    val basicAuthPassword = BuildConfig.BASIC_AUTH_PASSWORD
    if (basicAuthUser.isNotEmpty() && basicAuthPassword.isNotEmpty()) {
      return MgoAuthentication.Basic(user = basicAuthUser, password = basicAuthPassword)
    }
    return MgoAuthentication.None
  }

  @Provides
  @Named("ioDispatcher")
  fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

  @Provides
  @Named("sdkVersion")
  fun provideSdkVersion() = Build.VERSION.SDK_INT

  @Provides
  @Singleton
  @Named("loadApiBaseUrl")
  fun provideLoadApiBaseUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://lo-ad.acc.mgo.irealisatie.nl"
      is Environment.Prod -> "https://lo-ad.acc.mgo.irealisatie.nl"
      is Environment.Tst -> "https://lo-ad.test.mgo.irealisatie.nl"
      is Environment.Custom -> environment.url
    }

  // TODO Set urls for other environments when available.
  @Provides
  @Singleton
  @Named("dvaApiBaseUrl")
  fun provideDvaApiBaseUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://dvp-proxy.acc.mgo.irealisatie.nl"
      is Environment.Prod -> "https://dvp-proxy.acc.mgo.irealisatie.nl"
      is Environment.Tst -> "https://dvp-proxy.test.mgo.irealisatie.nl"
      is Environment.Custom -> environment.url
    }

  // TODO Set urls for other environments when available.
  @Provides
  @Singleton
  @Named("pftUrl")
  fun providePftUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://app-api.acc.mgo.irealisatie.nl/v1/mgo/pft.json"
      is Environment.Prod -> "https://app-api.acc.mgo.irealisatie.nl/v1/mgo/pft.json"
      is Environment.Tst -> "https://app-api.test.mgo.irealisatie.nl/v1/mgo/pft.json"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("supportedDataServiceIds")
  fun provideSupportedDataServiceIds(getDataSetsFromDisk: GetDataSetsFromDisk) = getDataSetsFromDisk.invoke().map { dataSet -> dataSet.id }

  @Provides
  @Singleton
  @Named("organizationsUrl")
  fun provideOrganizationsUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://lo-ad.acc.mgo.irealisatie.nl/static/search/organizations.json"
      is Environment.Prod -> "https://lo-ad.acc.mgo.irealisatie.nl/static/search/organizations.json"
      is Environment.Tst -> "https://lo-ad.test.mgo.irealisatie.nl/static/search/organizations.json"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("vadUrl")
  fun providesVadUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Tst -> "https://vad.k8s-test.mgo.irealisatie.nl"
      is Environment.Acc -> "https://vad.test.mgo.irealisatie.nl"
      is Environment.Prod -> "https://vad.test.mgo.irealisatie.nl"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("vadClientId")
  fun providesVadClientId(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Tst -> "a2b61ef5-a71d-4b3d-b900-1cf198fd9b45"
      is Environment.Acc -> "a2b61ef5-a71d-4b3d-b900-1cf198fd9b45"
      is Environment.Prod -> "a2b61ef5-a71d-4b3d-b900-1cf198fd9b45"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("endpointsUrl")
  fun provideEndpointsUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://lo-ad.acc.mgo.irealisatie.nl/static/search/endpoints.json"
      is Environment.Prod -> "https://lo-ad.acc.mgo.irealisatie.nl/static/search/endpoints.json"
      is Environment.Tst -> "https://lo-ad.test.mgo.irealisatie.nl/static/search/endpoints.json"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("webUrl")
  fun providesWebUrl(environmentRepository: EnvironmentRepository): String =
    when (val environment = environmentRepository.getEnvironment()) {
      is Environment.Acc -> "https://web.acc.mgo.irealisatie.nl"
      is Environment.Prod -> "https://web.acc.mgo.irealisatie.nl"
      is Environment.Tst -> "https://web.test.mgo.irealisatie.nl"
      is Environment.Custom -> environment.url
    }

  @Provides
  @Singleton
  @Named("defaultJson")
  fun provideJson(): Json = Json { ignoreUnknownKeys = true }
}
