package com.dystobear.cryptobear

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.edit

enum class AppDisguise(val labelKey: String, val className: String) {
    ORIGINAL("disguise_original", "com.dystobear.cryptobear.AliasOriginal"),
    TEXT_EDITOR("disguise_text", "com.dystobear.cryptobear.AliasTextEditor"),
    VIDEO_EDITOR("disguise_video", "com.dystobear.cryptobear.AliasVideoEditor"),
    IMAGE_VIEWER("disguise_image", "com.dystobear.cryptobear.AliasImageViewer"),
    CAMERA("disguise_camera", "com.dystobear.cryptobear.AliasCamera"),
    CALCULATOR("disguise_calculator", "com.dystobear.cryptobear.AliasCalculator"),
    CALENDAR("disguise_calendar", "com.dystobear.cryptobear.AliasCalendar"),
    COMPASS("disguise_compass", "com.dystobear.cryptobear.AliasCompass"),
    MAPS("disguise_maps", "com.dystobear.cryptobear.AliasMaps"),
    CLOCK("disguise_clock", "com.dystobear.cryptobear.AliasClock"),
    FILES("disguise_files", "com.dystobear.cryptobear.AliasFiles"),
    RECORDER("disguise_recorder", "com.dystobear.cryptobear.AliasRecorder"),
    MUSIC("disguise_music", "com.dystobear.cryptobear.AliasMusic"),
    EMAIL("disguise_email", "com.dystobear.cryptobear.AliasEmail"),
    CONTACTS("disguise_contacts", "com.dystobear.cryptobear.AliasContacts"),
    PHONE("disguise_phone", "com.dystobear.cryptobear.AliasPhone"),
    BROWSER("disguise_browser", "com.dystobear.cryptobear.AliasBrowser"),
    WEATHER("disguise_weather", "com.dystobear.cryptobear.AliasWeather"),
    TASKS("disguise_tasks", "com.dystobear.cryptobear.AliasTasks"),
    SETTINGS("disguise_settings", "com.dystobear.cryptobear.AliasSettings"),
    HELP("disguise_help", "com.dystobear.cryptobear.AliasHelp"),
    SYNC("disguise_sync", "com.dystobear.cryptobear.AliasSync"),
    SHARE("disguise_share", "com.dystobear.cryptobear.AliasShare"),
    INFO("disguise_info", "com.dystobear.cryptobear.AliasInfo"),
    BOOKMARKS("disguise_bookmarks", "com.dystobear.cryptobear.AliasBookmarks")
}

object CamouflageManager {
    private const val PREFS_NAME = "cryptobear_prefs"
    private const val KEY_DISGUISE = "active_disguise"

    fun getCurrentDisguise(context: Context): AppDisguise {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_DISGUISE, AppDisguise.ORIGINAL.name)
        return try {
            AppDisguise.valueOf(saved ?: AppDisguise.ORIGINAL.name)
        } catch (_: Exception) {
            AppDisguise.ORIGINAL
        }
    }

    fun applyDisguise(context: Context, target: AppDisguise) {
        val pm = context.packageManager
        pm.setComponentEnabledSetting(
            ComponentName(context, target.className),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppDisguise.entries.filter { it != target }.forEach { disguise ->
            pm.setComponentEnabledSetting(
                ComponentName(context, disguise.className),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_DISGUISE, target.name)
        }
    }
}
