package com.mermela.nearby.ui.components.topbar

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentCategoryStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _recent = MutableStateFlow(loadFromDisk())
    val recent: StateFlow<List<Int>> = _recent.asStateFlow()

    fun recordTap(labelRes: Int) {
        val previous = _recent.value
        val updated = (listOf(labelRes) + previous.filterNot { it == labelRes }).take(MAX_RECENT)
        if (updated == previous) return
        _recent.value = updated
        prefs.edit { putString(KEY, updated.joinToString(",")) }
    }

    private fun loadFromDisk(): List<Int> {
        val raw = prefs.getString(KEY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.take(MAX_RECENT)
    }

    companion object {
        private const val PREFS_NAME = "assistant_recent_categories"
        private const val KEY = "recent_label_ids"
        private const val MAX_RECENT = 8
    }
}
