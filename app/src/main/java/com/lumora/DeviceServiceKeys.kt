package com.lumora

import android.content.Context

/**
 * Service keys belong to the device, not to the APK. A private build made with
 * -PembedServiceKeys=true hands its keys over once; published builds carry none and keep
 * using what is stored here, so updating never disconnects a service.
 */
internal object DeviceServiceKeys {
    private const val PREFS = "device_service_keys"
    const val TMDB = "tmdb"
    const val SPORTAPI = "sportapi"
    const val SUBDL = "subdl"
    const val WYZIE = "wyzie"

    fun adoptBuildKeys(context: Context) {
        val built = mapOf(TMDB to BuildConfig.TMDB_API_KEYS, SPORTAPI to BuildConfig.SPORTAPI_KEYS,
            SUBDL to BuildConfig.SUBDL_API_KEY, WYZIE to BuildConfig.WYZIE_API_KEY).filterValues { it.isNotBlank() }
        if (built.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (built.all { (name, value) -> prefs.getString(name, null) == value }) return
        prefs.edit().apply { built.forEach { (name, value) -> putString(name, value) } }.apply()
    }

    fun get(name: String): String = runCatching {
        BaseApplication.instance.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(name, null).orEmpty()
    }.getOrDefault("")
}
