package org.vndba.data.preferences.model

import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform

enum class ThemeMode { System, Light, Dark }

enum class TitlesLanguage { Romanized, Original }

/** [value] is the spoiler level of the kana API. The entries go from the mildest to the strongest. */
enum class SpoilerLevel(
    val value: Int,
) {
    Hide(0),
    Minor(1),
    All(2),
}

/** From the mildest to the strongest: the code compares the entries by this order. */
enum class SexualLevel { Safe, Suggestive, Explicit }

/** From the mildest to the strongest: the code compares the entries by this order. */
enum class ViolenceLevel { Safe, Violent, Brutal }

/** The choice of the user on the crash reports. [Unknown]: no choice was made yet. */
enum class Consent { Unknown, Granted, Denied }

/**
 * The preferences of the user. The constructor has no default value, so a preference that a caller forgets does not
 * compile. The defaults are in [Default].
 */
data class UserPreferences(
    val themeMode: ThemeMode,
    val dynamicColors: Boolean,
    val titlesLanguage: TitlesLanguage,
    val spoilerLevel: SpoilerLevel,
    val spoilIfFinished: Boolean,
    val sexualLevel: SexualLevel,
    val violenceLevel: ViolenceLevel,
    /** The languages and the platforms that the tab Releases keeps when a page opens. Empty: all of them. */
    val defaultReleaseLanguages: Set<Language>,
    val defaultReleasePlatforms: Set<Platform>,
    val resetFiltersAtStartup: Boolean,
    val crashReports: Consent,
) {
    companion object {
        /**
         * The only source of truth of the default of every preference (PREF-6). To change a default, change it here and
         * in the table of `docs/product/preferences.md`. No other code writes a default: it reads this value.
         */
        val Default: UserPreferences =
            UserPreferences(
                themeMode = ThemeMode.System,
                dynamicColors = true,
                titlesLanguage = TitlesLanguage.Romanized,
                spoilerLevel = SpoilerLevel.Hide,
                spoilIfFinished = false,
                sexualLevel = SexualLevel.Safe,
                violenceLevel = ViolenceLevel.Safe,
                defaultReleaseLanguages = emptySet(),
                defaultReleasePlatforms = emptySet(),
                resetFiltersAtStartup = false,
                crashReports = Consent.Unknown,
            )
    }
}
