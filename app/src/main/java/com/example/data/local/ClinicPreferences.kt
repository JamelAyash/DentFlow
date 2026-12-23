package com.example.data.local

import android.content.Context
import com.example.i18n.AppLanguage

class ClinicPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "clinic_app_preferences",
        Context.MODE_PRIVATE
    )

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.AR.code))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun getLastOnlineMillis(): Long = prefs.getLong(KEY_LAST_ONLINE, 0L)
    fun setLastOnlineMillis(ts: Long) {
        prefs.edit().putLong(KEY_LAST_ONLINE, ts).apply()
    }

    fun getLastSyncMillis(): Long = prefs.getLong(KEY_LAST_SYNC, 0L)
    fun setLastSyncMillis(ts: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC, ts).apply()
    }

    fun getOfflineStartedMillis(): Long = prefs.getLong(KEY_OFFLINE_STARTED, 0L)
    fun setOfflineStartedMillis(ts: Long) {
        prefs.edit().putLong(KEY_OFFLINE_STARTED, ts).apply()
    }

    companion object {
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_LAST_ONLINE = "last_online_millis"
        private const val KEY_LAST_SYNC = "last_sync_millis"
        private const val KEY_OFFLINE_STARTED = "offline_started_millis"
    }
}
