package com.colinho.tangible

import android.content.Context

/** Minimal on-device settings store (SharedPreferences). */
object Settings {
    private const val PREFS = "tangible_settings"
    private const val KEY_DEEPSEEK = "deepseek_api_key"

    fun getApiKey(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DEEPSEEK, "") ?: ""

    fun setApiKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DEEPSEEK, key.trim())
            .apply()
    }

    fun hasApiKey(context: Context): Boolean = getApiKey(context).isNotBlank()
}
