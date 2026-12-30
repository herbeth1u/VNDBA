@file:Suppress("MagicNumber") // The ARGB literals of the primitives are data, not magic numbers.

package org.vndba.domain.designsystem.theme

import androidx.compose.ui.graphics.Color

/*
 * The only file with colour literals (`UI-12`). Only the tokens use these primitives: ColorSchemes.kt and
 * ExtendedColors.kt. A screen or a component uses a token.
 *
 * A name is a hue and a number: 1000 minus ten times the tone (the lightness, from 0 to 100), to the nearest ten. So
 * `blue600` has the tone 40, and a higher number is darker.
 */

internal val black = Color(0xFF000000)
internal val white = Color(0xFFFFFFFF)

internal val blue900 = Color(0xFF001655)
internal val blue800 = Color(0xFF002B78)
internal val blue700 = Color(0xFF0041A1)
internal val blue600 = Color(0xFF0057CF)
internal val blue270 = Color(0xFF8FB4FF)
internal val blue200 = Color(0xFFB0C6FF)
internal val blue100 = Color(0xFFD9E2FF)

internal val indigo610 = Color(0xFF4A4FB8)
internal val indigo200 = Color(0xFFBEC2FF)

internal val slate900 = Color(0xFF141B2C)
internal val slate800 = Color(0xFF293042)
internal val slate700 = Color(0xFF404659)
internal val slate600 = Color(0xFF575E71)
internal val slate200 = Color(0xFFC0C6DC)
internal val slate100 = Color(0xFFDCE2F9)

internal val mauve900 = Color(0xFF2A132C)
internal val mauve800 = Color(0xFF412742)
internal val mauve700 = Color(0xFF593D5A)
internal val mauve600 = Color(0xFF725572)
internal val mauve200 = Color(0xFFE0BBDE)
internal val mauve100 = Color(0xFFFDD7FA)

internal val grey960 = Color(0xFF0D0E11)
internal val grey940 = Color(0xFF121316)
internal val grey900 = Color(0xFF1B1B1F)
internal val grey880 = Color(0xFF1F1F23)
internal val grey830 = Color(0xFF292A2D)
internal val grey800 = Color(0xFF303034)
internal val grey780 = Color(0xFF343438)
internal val grey760 = Color(0xFF39393C)
internal val grey130 = Color(0xFFDBD9DD)
internal val grey100 = Color(0xFFE3E2E6)
internal val grey80 = Color(0xFFE9E7EC)
internal val grey60 = Color(0xFFEFEDF1)
internal val grey50 = Color(0xFFF2F0F4)
internal val grey40 = Color(0xFFF5F3F7)
internal val grey20 = Color(0xFFFBF8FD)

internal val blueGrey700 = Color(0xFF44464F)
internal val blueGrey500 = Color(0xFF757780)
internal val blueGrey400 = Color(0xFF8F9099)
internal val blueGrey200 = Color(0xFFC5C6D0)
internal val blueGrey100 = Color(0xFFE1E2EC)

internal val red900 = Color(0xFF410002)
internal val red800 = Color(0xFF690005)
internal val red700 = Color(0xFF93000A)
internal val red600 = Color(0xFFBA1A1A)
internal val red200 = Color(0xFFFFB4AB)
internal val red100 = Color(0xFFFFDAD6)

internal val coral600 = Color(0xFFB3261E)
internal val coral300 = Color(0xFFFF8A65)

internal val amber600 = Color(0xFF745B00)
internal val amber180 = Color(0xFFFFC400)

internal val lime590 = Color(0xFF3F6B00)
internal val lime200 = Color(0xFFA5D65A)

internal val green600 = Color(0xFF006D2F)
internal val green220 = Color(0xFF4CD97B)
