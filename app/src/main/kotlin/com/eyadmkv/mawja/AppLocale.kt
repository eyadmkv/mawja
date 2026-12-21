package com.eyadmkv.mawja

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList

/**
 * The app's language: English when the phone asks for English, Arabic for everything else.
 *
 * The Arabic strings are the default resources and the English ones sit behind the English
 * qualifier, so a phone in a language the app does not ship would otherwise show Arabic text in a
 * left-to-right layout. Resolving the language here keeps the words and the direction together: a
 * phone set to French gets the app as it is, in Arabic, reading right to left.
 *
 * Nothing is stored and there is no picker of the app's own. The phone decides, and on Android 13
 * and up the per-app language in system settings arrives here as the same configuration.
 */
object AppLocale {

    /** The language tag the app resolves for a configuration: "en" for English, "ar" otherwise. */
    fun language(configuration: Configuration): String {
        val locales = configuration.locales
        if (locales.isEmpty) return ARABIC
        return if (locales[0].language == "en") "en" else ARABIC
    }

    /**
     * [base] with its language resolved. A configuration the app already speaks is left exactly as
     * it is, so an Arabic phone keeps its own regional Arabic and its own digits.
     */
    fun wrap(base: Context): Context {
        val configuration = base.resources.configuration
        val resolved = language(configuration)
        if (!configuration.locales.isEmpty && configuration.locales[0].language == resolved) return base
        val override = Configuration(configuration)
        override.setLocales(LocaleList.forLanguageTags(resolved))
        return base.createConfigurationContext(override)
    }

    private const val ARABIC = "ar"
}
