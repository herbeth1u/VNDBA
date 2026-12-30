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
import org.vndba.domain.designsystem.theme.ExtendedColors
import org.vndba.domain.designsystem.theme.LocalExtendedColors

/** The part of the colour of a family that fills its chip. */
internal const val PLATFORM_CHIP_ALPHA: Float = 0.16f

internal val CatalogChipShape: Shape = RoundedCornerShape(6.dp)

enum class PlatformFamily { Windows, Apple, Android, Sony, Nintendo, Microsoft, Other }

@Immutable
data class PlatformUi(
    val code: String,
    val name: String,
    val family: PlatformFamily,
)

/** The names are data of VNDB, from the enumeration of `GET /schema`, and not texts of the app. */
private val Platforms: Map<String, PlatformUi> =
    listOf(
        PlatformUi("win", "Windows", PlatformFamily.Windows),
        PlatformUi("mac", "Mac OS", PlatformFamily.Apple),
        PlatformUi("ios", "Apple iProduct", PlatformFamily.Apple),
        PlatformUi("and", "Android", PlatformFamily.Android),
        PlatformUi("ps1", "PlayStation 1", PlatformFamily.Sony),
        PlatformUi("ps2", "PlayStation 2", PlatformFamily.Sony),
        PlatformUi("ps3", "PlayStation 3", PlatformFamily.Sony),
        PlatformUi("ps4", "PlayStation 4", PlatformFamily.Sony),
        PlatformUi("ps5", "PlayStation 5", PlatformFamily.Sony),
        PlatformUi("psp", "PlayStation Portable", PlatformFamily.Sony),
        PlatformUi("psv", "PlayStation Vita", PlatformFamily.Sony),
        PlatformUi("nes", "Famicom", PlatformFamily.Nintendo),
        PlatformUi("sfc", "Super Famicom", PlatformFamily.Nintendo),
        PlatformUi("gba", "Game Boy Advance", PlatformFamily.Nintendo),
        PlatformUi("gbc", "Game Boy Color", PlatformFamily.Nintendo),
        PlatformUi("nds", "Nintendo DS", PlatformFamily.Nintendo),
        PlatformUi("n3d", "Nintendo 3DS", PlatformFamily.Nintendo),
        PlatformUi("wii", "Nintendo Wii", PlatformFamily.Nintendo),
        PlatformUi("wiu", "Nintendo Wii U", PlatformFamily.Nintendo),
        PlatformUi("swi", "Nintendo Switch", PlatformFamily.Nintendo),
        PlatformUi("sw2", "Nintendo Switch 2", PlatformFamily.Nintendo),
        PlatformUi("xb1", "Xbox", PlatformFamily.Microsoft),
        PlatformUi("xb3", "Xbox 360", PlatformFamily.Microsoft),
        PlatformUi("xbo", "Xbox One", PlatformFamily.Microsoft),
        PlatformUi("xxs", "Xbox X/S", PlatformFamily.Microsoft),
        PlatformUi("lin", "Linux", PlatformFamily.Other),
        PlatformUi("web", "Website", PlatformFamily.Other),
        PlatformUi("tdo", "3DO", PlatformFamily.Other),
        PlatformUi("bdp", "Blu-ray Player", PlatformFamily.Other),
        PlatformUi("dos", "DOS", PlatformFamily.Other),
        PlatformUi("dvd", "DVD Player", PlatformFamily.Other),
        PlatformUi("drc", "Dreamcast", PlatformFamily.Other),
        PlatformUi("fm7", "FM-7", PlatformFamily.Other),
        PlatformUi("fm8", "FM-8", PlatformFamily.Other),
        PlatformUi("fmt", "FM Towns", PlatformFamily.Other),
        PlatformUi("msx", "MSX", PlatformFamily.Other),
        PlatformUi("p88", "PC-88", PlatformFamily.Other),
        PlatformUi("p98", "PC-98", PlatformFamily.Other),
        PlatformUi("pce", "PC Engine", PlatformFamily.Other),
        PlatformUi("pcf", "PC-FX", PlatformFamily.Other),
        PlatformUi("smd", "Sega Mega Drive", PlatformFamily.Other),
        PlatformUi("scd", "Sega Mega-CD", PlatformFamily.Other),
        PlatformUi("sat", "Sega Saturn", PlatformFamily.Other),
        PlatformUi("vnd", "VNDS", PlatformFamily.Other),
        PlatformUi("x1s", "Sharp X1", PlatformFamily.Other),
        PlatformUi("x68", "Sharp X68000", PlatformFamily.Other),
        PlatformUi("mob", "Other (mobile)", PlatformFamily.Other),
        PlatformUi("oth", "Other", PlatformFamily.Other),
    ).associateBy { it.code }

/** An unknown [code] gives its text as the name, and the family `Other`. */
fun platformUi(code: String): PlatformUi = Platforms[code] ?: PlatformUi(code, name = code, PlatformFamily.Other)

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
    val color = platform.family.color(LocalExtendedColors.current)
    Text(
        text = platform.name,
        modifier =
            modifier
                .background(color.copy(alpha = PLATFORM_CHIP_ALPHA), CatalogChipShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        color = color,
        style = MaterialTheme.typography.labelMedium,
    )
}
