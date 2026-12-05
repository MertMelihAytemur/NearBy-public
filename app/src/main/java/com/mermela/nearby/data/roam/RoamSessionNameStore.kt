package com.mermela.nearby.data.roam

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.content.edit

@Singleton
class RoamSessionNameStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences("roam_session_names", Context.MODE_PRIVATE)

    fun getName(sessionId: String): String? = prefs.getString(sessionId, null)?.takeIf { it.isNotBlank() }

    fun getAll(): Map<String, String> =
        prefs.all.mapNotNull { (k, v) -> (v as? String)?.takeIf { it.isNotBlank() }?.let { k to it } }.toMap()

    fun setName(sessionId: String, name: String?) {
        val trimmed = name?.trim().orEmpty()
        prefs.edit {
            if (trimmed.isBlank()) remove(sessionId) else putString(sessionId, trimmed)
        }
    }

    fun remove(sessionId: String) {
        prefs.edit { remove(sessionId) }
    }
}
