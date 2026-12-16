package com.faysoft.tvambience.ui.locale

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.faysoft.tvambience.data.preferences.AppLanguage
import com.faysoft.tvambience.data.preferences.SharedPreferencesUserStore
import java.util.Locale

object LocaleHelper {

    fun systemLocale(): Locale =
        Resources.getSystem().configuration.locales[0] ?: Locale.ENGLISH

    fun resolveEffectiveCode(savedTag: String?): String =
        AppLanguage.resolveEffectiveCode(savedTag, systemLocale().language)

    fun resolveEffectiveLocale(savedTag: String?): Locale {
        val code = resolveEffectiveCode(savedTag)
        return when (code) {
            "zh" -> Locale.SIMPLIFIED_CHINESE
            else -> Locale.forLanguageTag(code)
        }
    }

    fun createLocalizedContext(base: Context, locale: Locale): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun wrapAttachBaseContext(base: Context): Context {
        val prefs = base.getSharedPreferences(
            SharedPreferencesUserStore.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val savedTag = prefs.getString(SharedPreferencesUserStore.KEY_LANGUAGE_TAG, "")
        val effectiveLocale = resolveEffectiveLocale(savedTag)
        return createLocalizedContext(base, effectiveLocale)
    }
}
