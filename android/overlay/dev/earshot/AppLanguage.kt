package dev.earshot

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

internal object AppLanguage {
    const val DEFAULT = "zh-CN"

    private fun preferences(context: Context) =
        context.createDeviceProtectedStorageContext().getSharedPreferences("app_language", Context.MODE_PRIVATE)

    private fun manager(context: Context) = context.getSystemService(LocaleManager::class.java)

    fun initialize(context: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val preferences = preferences(context)
        val initialized = preferences.getBoolean("platform_initialized", false)
        val manager = manager(context)
        val tags = manager.applicationLocales.toLanguageTags()
        val target = when {
            tags == "zh-Hans" -> "zh-CN"
            tags == "zh-Hant" -> "zh-TW"
            tags.isEmpty() && !initialized -> preferences.getString("locale", DEFAULT)
            else -> null
        }
        if (target != null) manager.applicationLocales = LocaleList.forLanguageTags(target)
        if (!initialized) preferences.edit().putBoolean("platform_initialized", true).apply()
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
        return wrapActivity(context)
    }

    // LocaleManager may persist the initial choice before the first activity receives it.
    fun wrapActivity(context: Context): Context {
        val locales = LocaleList.forLanguageTags(selected(context))
        if (locales.isEmpty || context.resources.configuration.locales[0] == locales[0]) return context
        val configuration = Configuration().apply { setLocales(locales) }
        return context.createConfigurationContext(configuration)
    }
}
