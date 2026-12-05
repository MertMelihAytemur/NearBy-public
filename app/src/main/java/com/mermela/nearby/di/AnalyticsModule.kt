package com.mermela.nearby.di

import com.mermela.nearby.core.analytics.AnalyticsManager
import com.mermela.nearby.core.analytics.NearByAnalyticsManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AnalyticsModule {

    @Binds
    @Singleton
    abstract fun bindAnalyticsManager(
        manager: NearByAnalyticsManager
    ): AnalyticsManager
}
