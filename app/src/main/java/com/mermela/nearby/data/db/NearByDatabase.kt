package com.mermela.nearby.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mermela.nearby.data.db.dao.RecentSearchDao
import com.mermela.nearby.data.db.dao.RoamRouteDao
import com.mermela.nearby.data.db.dao.RouteDao
import com.mermela.nearby.data.db.dao.SavedPlaceDao
import com.mermela.nearby.data.db.entity.RecentSearchEntity
import com.mermela.nearby.data.db.entity.RoamLocalDiscoveryEntity
import com.mermela.nearby.data.db.entity.RoamRouteEntity
import com.mermela.nearby.data.db.entity.RoamRoutePointEntity
import com.mermela.nearby.data.db.entity.RouteEntity
import com.mermela.nearby.data.db.entity.RouteStopEntity
import com.mermela.nearby.data.db.entity.SavedPlaceEntity

/**
 * Room database for NearBy app.
 */
@Database(
    entities = [
        SavedPlaceEntity::class,
        RecentSearchEntity::class,
        RouteEntity::class,
        RouteStopEntity::class,
        RoamRouteEntity::class,
        RoamRoutePointEntity::class,
        RoamLocalDiscoveryEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class NearByDatabase : RoomDatabase() {

    abstract fun savedPlaceDao(): SavedPlaceDao

    abstract fun recentSearchDao(): RecentSearchDao

    abstract fun routeDao(): RouteDao

    abstract fun roamRouteDao(): RoamRouteDao
    
    companion object {
        const val DATABASE_NAME = "nearby_database"
    }
}
