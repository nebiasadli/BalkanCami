package com.balkancami.app.domain.model

/** Theme choices. The corporate emerald/gold theme is the default and never overridden by dynamic colour. */
enum class ThemeMode {
    CORPORATE,
    DARK,
    LIGHT,
    SYSTEM,
}

/** Supported application languages. */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en"),
    BULGARIAN("bg"),
    FRENCH("fr"),
    DUTCH("nl"),
    ARABIC("ar"),
    ;

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}

/** Time format preference for all displayed clock values. */
enum class TimeFormatPreference {
    HOUR_24,
    HOUR_12,
    ;

    fun is24Hour(): Boolean = this == HOUR_24
}

/** Non-notification preferences. */
data class AppSettings(
    val themeMode: ThemeMode,
    val language: AppLanguage,
    val timeFormat: TimeFormatPreference,
    val animationsEnabled: Boolean,
    val qiblaVibrationEnabled: Boolean,
    val onboarded: Boolean,
) {
    companion object {
        val DEFAULT = AppSettings(
            themeMode = ThemeMode.CORPORATE,
            language = AppLanguage.SYSTEM,
            timeFormat = TimeFormatPreference.HOUR_24,
            animationsEnabled = true,
            qiblaVibrationEnabled = true,
            onboarded = false,
        )
    }
}
