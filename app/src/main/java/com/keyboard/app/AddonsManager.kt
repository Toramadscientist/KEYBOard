package com.keyboard.app

import android.content.Context

/**
 * Lightweight user-extensible Add-ons & Custom Snippets manager.
 * Allows users to customize UI/UX add-ons (corner radius, key borders)
 * and add custom text/kaomoji/macro snippets stored locally in SharedPreferences.
 */
object AddonsManager {

    private const val KEY_CUSTOM_SNIPPETS = "addon_custom_snippets_v1"
    private const val KEY_CORNER_RADIUS_DP = "addon_corner_radius_dp"
    private const val KEY_KEY_BORDER = "addon_key_border_enabled"

    private val defaultSnippets = listOf(
        "(｡•̀ᴗ-)✧",
        "(づ｡◕‿‿◕｡)づ",
        "¯\\_(ツ)_/¯",
        "(╯°□°)╯︵ ┻━┻",
        "Terima kasih!",
        "On my way!",
        "✓ Done",
        "★☆★"
    )

    fun getSnippets(context: Context): List<String> {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM_SNIPPETS, null)
        if (raw.isNullOrBlank()) return defaultSnippets
        return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun addSnippet(context: Context, snippet: String): List<String> {
        val clean = snippet.trim()
        if (clean.isEmpty()) return getSnippets(context)
        val list = getSnippets(context).toMutableList()
        if (!list.contains(clean)) {
            list.add(0, clean)
        }
        saveSnippets(context, list)
        return list
    }

    fun resetSnippets(context: Context) {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_CUSTOM_SNIPPETS).apply()
    }

    private fun saveSnippets(context: Context, list: List<String>) {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_SNIPPETS, list.joinToString("\n")).apply()
    }

    fun getCornerRadiusDp(context: Context): Int {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CORNER_RADIUS_DP, 10).coerceIn(2, 18)
    }

    fun setCornerRadiusDp(context: Context, dp: Int) {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_CORNER_RADIUS_DP, dp.coerceIn(2, 18)).apply()
    }

    fun isKeyBorderEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_KEY_BORDER, false)
    }

    fun setKeyBorderEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(MinimalKeyboardService.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_KEY_BORDER, enabled).apply()
    }
}
