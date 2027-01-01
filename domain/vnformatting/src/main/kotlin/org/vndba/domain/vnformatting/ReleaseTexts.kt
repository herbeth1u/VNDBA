package org.vndba.domain.vnformatting

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.release.model.ReleaseProducer
import org.vndba.data.release.model.ReleaseType
import org.vndba.data.release.model.VnRelease
import org.vndba.domain.designsystem.catalog.LanguageUi
import org.vndba.domain.designsystem.catalog.PlatformUi
import org.vndba.domain.designsystem.message.UiText

/** "All ages" or "18+". */
fun VnRelease.ageText(): UiText? =
    minage?.let {
        if (it == 0) {
            UiText.Resource(R.string.vnformatting_all_ages)
        } else {
            UiText.Resource(R.string.vnformatting_age, persistentListOf("$it"))
        }
    }

/** The marks in their order. [type] is the one of the release for the visual novel that is shown. */
fun VnRelease.marks(type: ReleaseType?): ImmutableList<UiText> =
    listOfNotNull(
        R.string.vnformatting_unofficial.takeIf { official == false },
        when (type) {
            ReleaseType.Known.Partial -> R.string.vnformatting_mark_partial
            ReleaseType.Known.Trial -> R.string.vnformatting_mark_trial
            else -> null
        },
        R.string.vnformatting_mark_patch.takeIf { patch == true },
        R.string.vnformatting_mark_freeware.takeIf { freeware == true },
    ).map { UiText.Resource(it) }.toImmutableList()

fun VnRelease.publisherNames(language: TitlesLanguage): List<String> =
    producers.filter { it.publisher == true }.names(language)

fun VnRelease.developerNames(language: TitlesLanguage): List<String> =
    producers.filter { it.developer == true }.names(language)

private fun List<ReleaseProducer>.names(language: TitlesLanguage): List<String> =
    mapNotNull { namesOf(it.name, it.original, language).first }

fun VnRelease.platformsUi(): ImmutableList<PlatformUi> = platforms.map { it.toUi() }.toImmutableList()

/** A machine translation says so after its name. */
fun VnRelease.languagesUi(): ImmutableList<LanguageUi> =
    languages
        .map {
            val language = it.lang.toUi()
            if (it.mtl == true) {
                val name = UiText.Composed(R.string.vnformatting_machine_translation, persistentListOf(language.name))
                LanguageUi(name, language.flag)
            } else {
                language
            }
        }.toImmutableList()
