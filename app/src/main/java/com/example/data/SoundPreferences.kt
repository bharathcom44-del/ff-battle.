package com.example.data

import android.content.Context

/**
 * Device-local preference toggle for interactive UI button click & reward sound effects.
 */
object SoundPreferences {
    private const val PREFS_NAME = "ff_battle_sfx_prefs"
    private const val KEY_SFX_ENABLED = "ui_sfx_enabled"

    fun isSfxEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SFX_ENABLED, true)
    }

    fun setSfxEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SFX_ENABLED, enabled).apply()
    }
}
