package com.mermela.nearby.data

import android.content.Context
import com.mermela.nearby.domain.repository.AutocompletePrediction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.content.edit

/**
 * SharedPreferences-backed recent-picks store for the top-bar search
 * field. When the user focuses the search bar without typing, the
 * dropdown surfaces these so a previously visited place is one tap
 * away instead of a full re-type.
 *
 * Pattern intentionally mirrors [AssistantLocationCache] — plain
 * `SharedPreferences` instead of DataStore so the dependency surface
 * stays narrow and the read path is synchronous (no Flow plumbing
 * needed in the VM to seed the list on first composition).
 *
 * Storage shape: a single JSON-encoded `List<AutocompletePrediction>`
 * keeps the prefs file flat; serialization is via kotlinx.serialization
 * because [AutocompletePrediction] is already `@Serializable`.
 *
 * Cap is [MAX_ENTRIES] (10). New picks push existing duplicates out
 * by placeId so the same place doesn't appear twice in the history.
 */
@Singleton
class AssistantSearchHistoryCache @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Returns the cached entries, most-recent first. Empty when never used. */
    fun read(): List<AutocompletePrediction> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            Json.decodeFromString(SERIALIZER, raw)
        } catch (e: SerializationException) {
            // Corrupted or schema-drifted payload — drop it rather than
            // crash on every read. The user just loses their history once.
            emptyList()
        }
    }

    /**
     * Inserts [prediction] at the head of the history. If a prior
     * entry has the same `placeId`, it's removed first so the new
     * pick takes the head slot (most-recent semantics) and the list
     * stays deduplicated. List is trimmed to [MAX_ENTRIES].
     *
     * Returns the new list so the VM can update its StateFlow in the
     * same call without re-reading prefs.
     */
    fun add(prediction: AutocompletePrediction): List<AutocompletePrediction> {
        val current = read()
        val deduped = current.filterNot { it.placeId == prediction.placeId }
        val next = (listOf(prediction) + deduped).take(MAX_ENTRIES)
        prefs.edit { putString(KEY_ENTRIES, Json.encodeToString(SERIALIZER, next)) }
        return next
    }

    /** Wipes the history. Currently unused — exposed for a future "clear history" UI. */
    fun clear() {
        prefs.edit { remove(KEY_ENTRIES) }
    }

    private companion object {
        const val PREFS_NAME = "assistant_search_history"
        const val KEY_ENTRIES = "entries"
        const val MAX_ENTRIES = 10
        val SERIALIZER = ListSerializer(AutocompletePrediction.serializer())
    }
}
