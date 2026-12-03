package com.balkancami.app.core.common

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate

/**
 * Builds a context that uses the language the user picked in the app, so notifications and
 * widgets created while the app is in the background are written in the selected language.
 */
object Localization {

    fun appLanguageTags(): String? {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return null
        return locales.toLanguageTags().takeIf { it.isNotBlank() }
    }

    fun localizedContext(context: Context): Context {
        val tags = appLanguageTags() ?: return context
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags(tags))
        return context.createConfigurationContext(configuration)
    }
}
