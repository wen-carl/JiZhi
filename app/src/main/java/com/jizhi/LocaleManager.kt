package com.jizhi

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

const val ACTION_LANGUAGE_CHANGED = "com.jizhi.ACTION_LANGUAGE_CHANGED"

object LocaleManager {

    private var appContext: Context? = null

    private val _currentLanguage = MutableStateFlow(LanguageConstants.DEFAULT_LANGUAGE)
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _currentLocale = MutableStateFlow(Locale.getDefault())
    val currentLocale: StateFlow<Locale> = _currentLocale.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        val savedLanguage = getLanguageSetting(context)
        _currentLanguage.value = savedLanguage
        _currentLocale.value = resolveLocale(savedLanguage)
    }

    private fun resolveLocale(language: String): Locale {
        return when (language) {
            LanguageConstants.Language.CHINESE.value -> Locale.SIMPLIFIED_CHINESE
            LanguageConstants.Language.ENGLISH.value -> Locale.ENGLISH
            else -> Locale.getDefault()
        }
    }

    fun getLanguageSetting(context: Context): String {
        val prefs = context.getSharedPreferences("jizhi_prefs", Context.MODE_PRIVATE)
        return prefs.getString(LanguageConstants.KEY_LANGUAGE, LanguageConstants.DEFAULT_LANGUAGE)
            ?: LanguageConstants.DEFAULT_LANGUAGE
    }

    fun setLanguage(context: Context, language: String) {
        saveLanguage(context, language)
        _currentLanguage.value = language
        _currentLocale.value = resolveLocale(language)

        val localeList = when (language) {
            LanguageConstants.Language.CHINESE.value -> LocaleListCompat.create(Locale.SIMPLIFIED_CHINESE)
            LanguageConstants.Language.ENGLISH.value -> LocaleListCompat.create(Locale.ENGLISH)
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        AppCompatDelegate.setApplicationLocales(localeList)

        notifyLanguageChanged()
    }

    fun getLocale(context: Context): Locale {
        val language = getLanguageSetting(context)
        return resolveLocale(language)
    }

    fun isFollowSystem(context: Context): Boolean {
        return getLanguageSetting(context) == LanguageConstants.Language.SYSTEM.value
    }

    fun notifyLanguageChanged() {
        appContext?.let { ctx ->
            val intent = Intent(ACTION_LANGUAGE_CHANGED)
            intent.setPackage(ctx.packageName)
            ctx.sendBroadcast(intent)
        }
    }

    fun updateLocaleContext(context: Context): Context {
        val locale = getLocale(context)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return context.createConfigurationContext(config)
    }

    private fun saveLanguage(context: Context, language: String) {
        val prefs = context.getSharedPreferences("jizhi_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(LanguageConstants.KEY_LANGUAGE, language).apply()
    }
}
