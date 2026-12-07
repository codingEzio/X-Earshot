package dev.earshot

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

internal object AppLanguage {
    const val DEFAULT = "zh-Hans"

    private fun preferences(context: Context) =
        context.createDeviceProtectedStorageContext().getSharedPreferences("app_language", Context.MODE_PRIVATE)

    private fun manager(context: Context) = context.getSystemService(LocaleManager::class.java)

    fun initialize(context: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val preferences = preferences(context)
        if (preferences.getBoolean("platform_initialized", false)) return
        val manager = manager(context)
        if (manager.applicationLocales.isEmpty) {
            manager.applicationLocales = LocaleList.forLanguageTags(preferences.getString("locale", DEFAULT))
        }
        preferences.edit().putBoolean("platform_initialized", true).apply()
    }

    fun selected(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) manager(context).applicationLocales.toLanguageTags()
        else preferences(context).getString("locale", DEFAULT) ?: DEFAULT

    fun select(activity: Activity, tag: String) {
        if (tag == selected(activity)) return
        if (Build.VERSION.SDK_INT >= 33) {
            manager(activity).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            preferences(activity).edit().putString("locale", tag).apply()
            activity.recreate()
        }
    }

    fun wrapLegacy(context: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return context
        val locales = LocaleList.forLanguageTags(selected(context))
        if (locales.isEmpty) return context
        val configuration = Configuration(context.resources.configuration).apply { setLocales(locales) }
        return context.createConfigurationContext(configuration)
    }
}
