package com.mermela.nearby.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Room entity for recent searches.
 */
@Serializable
@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey
    @SerialName("query") val query: String,
    @SerialName("timestamp") val timestamp: Long = System.currentTimeMillis()
)
