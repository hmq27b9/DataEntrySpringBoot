// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/net/TokenStore.kt
package com.example.dataentry.net

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Keeps the JWT in app-private storage (the Android counterpart of localStorage "token"). */
object TokenStore {
    private const val PREFS = "auth"
    private const val KEY = "token"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(ctx: Context): String? = prefs(ctx).getString(KEY, null)

    fun set(ctx: Context, token: String) = prefs(ctx).edit { putString(KEY, token) }

    fun clear(ctx: Context) = prefs(ctx).edit { remove(KEY) }
}
