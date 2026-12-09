package com.example.core

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.domain.model.AppLanguage

object AppLocaleManager {

    fun applyLanguage(language: AppLanguage) {
        val locales = LocaleListCompat.forLanguageTags(language.tag)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun getCurrentLanguage(): AppLanguage {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return if (tags.startsWith("fa", ignoreCase = true)) {
            AppLanguage.PERSIAN
        } else {
            AppLanguage.ENGLISH
        }
    }
}
