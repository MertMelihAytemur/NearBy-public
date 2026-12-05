package com.mermela.nearby.data.cache

import android.content.Context
import com.mermela.nearby.ui.screens.favorites.CollectionSummary
import com.mermela.nearby.ui.screens.favorites.CollectionType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionsSummaryCache @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(context.cacheDir, "collections_summary.json")

    @Serializable
    private data class Item(val type: String, val count: Int, val thumbnailUrls: List<String>)

    @Serializable
    private data class Entry(val timestamp: Long, val items: List<Item>)

    suspend fun read(): List<CollectionSummary>? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        runCatching {
            json.decodeFromString<Entry>(file.readText()).items.mapNotNull { item ->
                runCatching { CollectionType.valueOf(item.type) }.getOrNull()?.let { type ->
                    CollectionSummary(type, item.count, item.thumbnailUrls)
                }
            }
        }.onFailure { Timber.w(it, "collections summary cache read failed") }.getOrNull()
    }

    suspend fun write(summaries: List<CollectionSummary>): Unit = withContext(Dispatchers.IO) {
        runCatching {
            file.writeText(
                json.encodeToString(
                    Entry(
                        timestamp = System.currentTimeMillis(),
                        items = summaries.map { Item(it.type.name, it.count, it.thumbnailUrls) },
                    )
                )
            )
        }.onFailure { Timber.w(it, "collections summary cache write failed") }
        Unit
    }
}
