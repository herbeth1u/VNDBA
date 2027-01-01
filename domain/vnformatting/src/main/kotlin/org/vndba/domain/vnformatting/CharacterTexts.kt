package org.vndba.domain.vnformatting

import kotlinx.collections.immutable.persistentListOf
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.model.VnCharacter
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.blursImage
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.PortraitUi
import org.vndba.domain.designsystem.page.SpoilerChoice
import java.util.Locale

/** The ratio of an image whose size is not known. */
private const val DEFAULT_RATIO = 2f / 3f

/** "Male", "Female", "Both" or "Sexless". Null without a value, and for one that the app does not know. */
fun VnCharacter.sexText(choice: SpoilerChoice): UiText? =
    when (sex.shownAt(choice)) {
        CharacterSex.Known.Male -> UiText.Resource(R.string.vnformatting_sex_m)
        CharacterSex.Known.Female -> UiText.Resource(R.string.vnformatting_sex_f)
        CharacterSex.Known.Both -> UiText.Resource(R.string.vnformatting_sex_b)
        CharacterSex.Known.Sexless -> UiText.Resource(R.string.vnformatting_sex_n)
        is CharacterSex.Unrecognised, null -> null
    }

/** The gender to show, by the rule of the sex. */
fun VnCharacter.genderAt(choice: SpoilerChoice): CharacterGender? = gender.shownAt(choice)

/** The apparent value, or the real one with "Spoil me!" when VNDB gives it (`API-PIT-2`). */
private fun <T : Any> List<T?>.shownAt(choice: SpoilerChoice): T? {
    val real = if (choice == SpoilerChoice.All) getOrNull(1) else null
    return real ?: firstOrNull()
}

/** "13 May". */
fun VnCharacter.birthdayText(): UiText? = birthday?.let { dayMonthText(it.month, it.day) }

/** "Blood type AB". */
fun VnCharacter.bloodTypeText(): UiText? =
    bloodType?.let {
        UiText.Resource(R.string.vnformatting_blood_type, persistentListOf(it.code.uppercase(Locale.ROOT)))
    }

/** Null without an image. [preferences] has the image levels of the page. */
fun VnCharacter.portraitUi(preferences: UserPreferences): PortraitUi? {
    val url = image?.url ?: return null
    val size = image?.size?.takeIf { it.width > 0 && it.height > 0 }
    return PortraitUi(
        url = url,
        isHidden = preferences.blursImage(image?.sexual, image?.violence),
        aspectRatio = size?.let { it.width.toFloat() / it.height } ?: DEFAULT_RATIO,
    )
}
