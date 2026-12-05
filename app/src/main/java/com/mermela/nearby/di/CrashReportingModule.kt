package com.mermela.nearby.di

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.core.crash.FirebaseCrashReporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CrashReportingModule {

    @Binds
    @Singleton
    abstract fun bindCrashReporter(
        firebaseCrashReporter: FirebaseCrashReporter
    ): CrashReporter
}
