package org.vndba.domain.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.preview.PreviewSurface

/** A language prepared by a ViewModel (`UI-8`). [flag] is an emoji, or null for a language without a country. */
@Immutable
data class LanguageUi(
    val name: UiText,
    val flag: String?,
)

/** TalkBack reads the name only. */
@Composable
fun LanguageChip(
    language: LanguageUi,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.labelMedium
    Row(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CatalogChipShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        language.flag?.let { Text(text = it, modifier = Modifier.clearAndSetSemantics { }, style = style) }
        Text(text = language.name.asString(), color = color, style = style)
    }
}

private val PreviewPlatforms =
    listOf(
        PlatformUi(UiText.Plain("Windows"), PlatformFamily.Windows),
        PlatformUi(UiText.Plain("Mac OS"), PlatformFamily.Apple),
        PlatformUi(UiText.Plain("Android"), PlatformFamily.Android),
        PlatformUi(UiText.Plain("PlayStation 2"), PlatformFamily.Sony),
        PlatformUi(UiText.Plain("Nintendo Switch"), PlatformFamily.Nintendo),
        PlatformUi(UiText.Plain("Xbox 360"), PlatformFamily.Microsoft),
        PlatformUi(UiText.Plain("Linux"), PlatformFamily.Other),
    )

private val PreviewLanguages =
    listOf(
        LanguageUi(UiText.Plain("Japanese"), flag = "\uD83C\uDDEF\uD83C\uDDF5"),
        LanguageUi(UiText.Plain("English"), flag = "\uD83C\uDDEC\uD83C\uDDE7"),
        LanguageUi(UiText.Plain("Esperanto"), flag = null),
    )

@PreviewLightDark
@Composable
private fun CatalogPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PreviewPlatforms.forEach { PlatformChip(it) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PreviewLanguages.forEach { LanguageChip(it) }
            }
        }
    }
}
