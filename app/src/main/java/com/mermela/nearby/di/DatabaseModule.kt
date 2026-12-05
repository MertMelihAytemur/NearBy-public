package com.mermela.nearby.di

import android.content.Context
import androidx.room.Room
import com.mermela.nearby.data.db.NearByDatabase
import com.mermela.nearby.data.db.dao.RecentSearchDao
import com.mermela.nearby.data.db.dao.RoamRouteDao
import com.mermela.nearby.data.db.dao.RouteDao
import com.mermela.nearby.data.db.dao.SavedPlaceDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for database dependencies.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): NearByDatabase {
        return Room.databaseBuilder(
            context,
            NearByDatabase::class.java,
            NearByDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }
    
    @Provides
    @Singleton
    fun provideSavedPlaceDao(database: NearByDatabase): SavedPlaceDao {
        return database.savedPlaceDao()
    }
    
    @Provides
    @Singleton
    fun provideRecentSearchDao(database: NearByDatabase): RecentSearchDao {
        return database.recentSearchDao()
    }
    
    @Provides
    @Singleton
    fun provideRouteDao(database: NearByDatabase): RouteDao {
        return database.routeDao()
    }

    @Provides
    @Singleton
    fun provideRoamRouteDao(database: NearByDatabase): RoamRouteDao {
        return database.roamRouteDao()
    }
}

