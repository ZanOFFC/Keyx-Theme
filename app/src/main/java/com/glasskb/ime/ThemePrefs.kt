package com.glasskb.ime

import android.content.Context

object ThemePrefs {
    private const val PREF_NAME = "glass_kb_prefs"
    private const val KEY_GLASS_ENABLED = "glass_enabled"
    private const val KEY_OPACITY = "glass_opacity"

    fun isGlassEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_GLASS_ENABLED, true)
    }

    fun setGlassEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_GLASS_ENABLED, enabled).apply()
    }

    fun getOpacity(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_OPACITY, 85)
    }

    fun setOpacity(context: Context, opacity: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_OPACITY, opacity.coerceIn(30, 100)).apply()
    }

    fun resetToDefaultAppearance(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GLASS_ENABLED, false)
            .putInt(KEY_OPACITY, 100)
            .apply()
    }
}
