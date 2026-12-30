package org.vndba.domain.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.theme.ExtendedColors
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The part of the colour of a family that fills its chip. */
internal const val PLATFORM_CHIP_ALPHA: Float = 0.16f

internal val CatalogChipShape: Shape = RoundedCornerShape(6.dp)

enum class PlatformFamily { Windows, Apple, Android, Sony, Nintendo, Microsoft, Other }

/** A platform prepared by a ViewModel (`UI-8`). */
@Immutable
data class PlatformUi(
    val name: UiText,
    val family: PlatformFamily,
)

internal fun PlatformFamily.color(colors: ExtendedColors): Color =
    when (this) {
        PlatformFamily.Windows -> colors.platformWindows
        PlatformFamily.Apple -> colors.platformApple
        PlatformFamily.Android -> colors.platformAndroid
        PlatformFamily.Sony -> colors.platformSony
        PlatformFamily.Nintendo -> colors.platformNintendo
        PlatformFamily.Microsoft -> colors.platformMicrosoft
        PlatformFamily.Other -> colors.platformOther
    }

@Composable
fun PlatformChip(
    platform: PlatformUi,
    modifier: Modifier = Modifier,
) {
    val color = platform.family.color(VndbaTheme.colors)
    Text(
        text = platform.name.asString(),
        modifier =
            modifier
                .background(color.copy(alpha = PLATFORM_CHIP_ALPHA), CatalogChipShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        color = color,
        style = MaterialTheme.typography.labelMedium,
    )
}
