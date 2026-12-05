package com.mermela.nearby.data.roam

import android.content.Context
import androidx.core.content.edit

object RoamPrefs {
    private const val PREFS = "roam_prefs"
    private const val KEY_INTRO_SEEN = "intro_seen"

    fun hasSeenIntro(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_INTRO_SEEN, false)

    fun setIntroSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_INTRO_SEEN, true)
            }
    }
}
