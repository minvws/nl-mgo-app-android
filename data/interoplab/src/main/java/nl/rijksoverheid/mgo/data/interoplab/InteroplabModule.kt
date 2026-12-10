package nl.rijksoverheid.mgo.data.interoplab

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import nl.rijksoverheid.mgo.data.interoplab.auth.DefaultGetInteroplabAuthUrl
import nl.rijksoverheid.mgo.data.interoplab.auth.GetInteroplabAuthUrl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class InteroplabModule {
  @Binds
  @Singleton
  abstract fun bindGetAuthUrl(default: DefaultGetInteroplabAuthUrl): GetInteroplabAuthUrl
}
