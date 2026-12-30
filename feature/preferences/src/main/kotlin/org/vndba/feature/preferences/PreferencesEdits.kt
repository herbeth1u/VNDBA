package org.vndba.feature.preferences

import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.ViolenceLevel

internal fun ThemeOption.toData(): ThemeMode =
    when (this) {
        ThemeOption.System -> ThemeMode.System
        ThemeOption.Light -> ThemeMode.Light
        ThemeOption.Dark -> ThemeMode.Dark
    }

internal fun TitlesOption.toData(): TitlesLanguage =
    when (this) {
        TitlesOption.Romanized -> TitlesLanguage.Romanized
        TitlesOption.Original -> TitlesLanguage.Original
    }

internal fun SpoilerOption.toData(): SpoilerLevel =
    when (this) {
        SpoilerOption.Hide -> SpoilerLevel.Hide
        SpoilerOption.Minor -> SpoilerLevel.Minor
        SpoilerOption.All -> SpoilerLevel.All
    }

internal fun SexualOption.toData(): SexualLevel =
    when (this) {
        SexualOption.Safe -> SexualLevel.Safe
        SexualOption.Suggestive -> SexualLevel.Suggestive
        SexualOption.Explicit -> SexualLevel.Explicit
    }

internal fun ViolenceOption.toData(): ViolenceLevel =
    when (this) {
        ViolenceOption.Safe -> ViolenceLevel.Safe
        ViolenceOption.Violent -> ViolenceLevel.Violent
        ViolenceOption.Brutal -> ViolenceLevel.Brutal
    }
