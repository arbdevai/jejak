package com.arbdevai.jejak.data

import android.content.Context
import android.net.Uri

/** Pengaturan kecil berbasis SharedPreferences. Semua lokal. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("jejak_settings", Context.MODE_PRIVATE)

    var storyFolderUri: Uri?
        get() = prefs.getString(KEY_STORY_URI, null)?.let { Uri.parse(it) }
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_STORY_URI)
                else putString(KEY_STORY_URI, value.toString())
            }.apply()
        }

    var lastStoryScanAt: Long
        get() = prefs.getLong(KEY_LAST_SCAN, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SCAN, value).apply()

    var lastStoryScanResult: String
        get() = prefs.getString(KEY_LAST_SCAN_RESULT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_SCAN_RESULT, value).apply()

    var lastUpdateCheckAt: Long
        get() = prefs.getLong(KEY_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_UPDATE_CHECK, value).apply()

    var notifyOnDelete: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_DELETE, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_DELETE, value).apply()

    companion object {
        private const val KEY_STORY_URI = "story_folder_uri"
        private const val KEY_LAST_SCAN = "last_story_scan_at"
        private const val KEY_LAST_SCAN_RESULT = "last_story_scan_result"
        private const val KEY_UPDATE_CHECK = "last_update_check_at"
        private const val KEY_NOTIFY_DELETE = "notify_on_delete"
    }
}
