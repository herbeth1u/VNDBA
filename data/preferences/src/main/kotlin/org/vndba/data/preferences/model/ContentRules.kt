package org.vndba.data.preferences.model

// The bounds of the VNDB site on the average of the votes, from 0 to 2 (PREF-4). They are a definition of VNDB, not a
// setting of the app.
private const val SUGGESTIVE_ABOVE = 0.4
private const val EXPLICIT_ABOVE = 1.3

/** The level of the `sexual` score of an image. A missing score has the highest level, as on the site. */
fun sexualLevelOf(score: Double?): SexualLevel =
    // The comparisons are written so that `NaN` falls in the last branch.
    when {
        score != null && score <= SUGGESTIVE_ABOVE -> SexualLevel.Safe
        score != null && score <= EXPLICIT_ABOVE -> SexualLevel.Suggestive
        else -> SexualLevel.Explicit
    }

/** The level of the `violence` score of an image. A missing score has the highest level, as on the site. */
fun violenceLevelOf(score: Double?): ViolenceLevel =
    when {
        score != null && score <= SUGGESTIVE_ABOVE -> ViolenceLevel.Safe
        score != null && score <= EXPLICIT_ABOVE -> ViolenceLevel.Violent
        else -> ViolenceLevel.Brutal
    }

/** True when an image with these two scores is blurred. */
fun UserPreferences.blursImage(
    sexual: Double?,
    violence: Double?,
): Boolean = sexualLevelOf(sexual) > sexualLevel || violenceLevelOf(violence) > violenceLevel

/** The spoiler level to apply to one visual novel. [isFinished] is true when the entry of the user has the label 2. */
fun UserPreferences.spoilerLevelFor(isFinished: Boolean): SpoilerLevel =
    if (spoilIfFinished && isFinished) SpoilerLevel.All else spoilerLevel
