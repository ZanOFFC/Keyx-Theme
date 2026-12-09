package com.glasskb.ime

import android.content.Context
import org.json.JSONArray

object ThemePrefs {
    private const val PREF_NAME = "glass_kb_prefs"
    private const val KEY_GLASS_ENABLED = "glass_enabled"
    private const val KEY_OPACITY = "glass_opacity"
    private const val KEY_HEIGHT_PERCENT = "kb_height_percent"
    private const val KEY_WIDTH_PERCENT = "kb_width_percent"
    private const val KEY_CLIPBOARD_HISTORY = "clipboard_history_json"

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
            .edit().putInt(KEY_OPACITY, opacity.coerceIn(35, 100)).apply()
    }

    // Tinggi keyboard dalam persen (70% - 140%, default 100%)
    fun getHeightPercent(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_HEIGHT_PERCENT, 100)
    }

    fun setHeightPercent(context: Context, percent: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_HEIGHT_PERCENT, percent.coerceIn(70, 140)).apply()
    }

    // Lebar keyboard dalam persen (75% - 100%, default 100%)
    fun getWidthPercent(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_WIDTH_PERCENT, 100)
    }

    fun setWidthPercent(context: Context, percent: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_WIDTH_PERCENT, percent.coerceIn(75, 100)).apply()
    }

    // Manajemen Riwayat Copy / Paste (maksimal 25 item)
    fun getClipboardHistory(context: Context): MutableList<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CLIPBOARD_HISTORY, "[]") ?: "[]"
        val list = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val item = arr.getString(i)
                if (item.isNotBlank()) list.add(item)
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun addClipboardItem(context: Context, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val list = getClipboardHistory(context)
        list.remove(clean)
        list.add(0, clean)
        while (list.size > 25) {
            list.removeAt(list.size - 1)
        }
        saveClipboardHistory(context, list)
    }

    fun removeClipboardItem(context: Context, text: String) {
        val list = getClipboardHistory(context)
        list.remove(text)
        saveClipboardHistory(context, list)
    }

    fun clearClipboardHistory(context: Context) {
        saveClipboardHistory(context, emptyList())
    }

    private fun saveClipboardHistory(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_CLIPBOARD_HISTORY, arr.toString()).apply()
    }

    // Reset tampilan & ukuran keyboard ke bawaan
    fun resetToDefaultAppearance(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GLASS_ENABLED, false)
            .putInt(KEY_OPACITY, 100)
            .putInt(KEY_HEIGHT_PERCENT, 100)
            .putInt(KEY_WIDTH_PERCENT, 100)
            .apply()
    }
}
