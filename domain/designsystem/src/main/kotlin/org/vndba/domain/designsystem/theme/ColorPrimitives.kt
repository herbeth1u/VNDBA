@file:Suppress("MagicNumber") // The ARGB literals of the primitives are data, not magic numbers.

package org.vndba.domain.designsystem.theme

import androidx.compose.ui.graphics.Color

/*
 * The only file with colour literals (`UI-12`). Only the tokens use these primitives: ColorSchemes.kt and
 * ExtendedColors.kt. A screen or a component uses a token.
 *
 * A name is a hue and a number: 1000 minus ten times the tone (the lightness, from 0 to 100), to the nearest ten. So
 * `iris700` has the tone 30, and a higher number is darker.
 */

internal val black = Color(0xFF000000)
internal val white = Color(0xFFFFFFFF)

internal val iris900 = Color(0xFF0E006A)
internal val iris800 = Color(0xFF251F82)
internal val iris700 = Color(0xFF3D3999)
internal val iris200 = Color(0xFFC3C0FF)
internal val iris100 = Color(0xFFE2DFFF)

internal val dusk900 = Color(0xFF1A192E)
internal val dusk800 = Color(0xFF2F2E44)
internal val dusk700 = Color(0xFF45445C)
internal val dusk600 = Color(0xFF5D5C74)
internal val dusk200 = Color(0xFFC6C4E0)
internal val dusk100 = Color(0xFFE3DFFD)

internal val lilac900 = Color(0xFF2D0051)
internal val lilac800 = Color(0xFF45176E)
internal val lilac700 = Color(0xFF5D3186)
internal val lilac600 = Color(0xFF764AA0)
internal val lilac200 = Color(0xFFDEB7FF)
internal val lilac100 = Color(0xFFF0DBFF)

internal val night960 = Color(0xFF0E0D15)
internal val night940 = Color(0xFF13131A)
internal val night900 = Color(0xFF1B1B23)
internal val night880 = Color(0xFF1F1F27)
internal val night830 = Color(0xFF2A2931)
internal val night800 = Color(0xFF302F38)
internal val night780 = Color(0xFF35343C)
internal val night760 = Color(0xFF393841)

internal val ink700 = Color(0xFF464554)
internal val ink500 = Color(0xFF777585)
internal val ink400 = Color(0xFF918F9F)

internal val cream130 = Color(0xFFE2D9CC)
internal val cream100 = Color(0xFFEBE1D4)
internal val cream80 = Color(0xFFF0E7D9)
internal val cream60 = Color(0xFFF6EDDF)
internal val cream50 = Color(0xFFF9EFE2)
internal val cream40 = Color(0xFFFCF2E5)
internal val cream20 = Color(0xFFFFF8F2)

internal val sand200 = Color(0xFFD2C5AF)
internal val sand100 = Color(0xFFEEE1CA)

internal val blue600 = Color(0xFF0057CF)
internal val blue270 = Color(0xFF8FB4FF)

internal val indigo610 = Color(0xFF4A4FB8)
internal val indigo200 = Color(0xFFBEC2FF)

internal val slate600 = Color(0xFF575E71)
internal val slate200 = Color(0xFFC0C6DC)

internal val grey830 = Color(0xFF292A2D)

internal val blueGrey700 = Color(0xFF44464F)
internal val blueGrey200 = Color(0xFFC5C6D0)

internal val red900 = Color(0xFF410002)
internal val red800 = Color(0xFF690005)
internal val red700 = Color(0xFF93000A)
internal val red600 = Color(0xFFBA1A1A)
internal val red200 = Color(0xFFFFB4AB)
internal val red100 = Color(0xFFFFDAD6)

internal val coral600 = Color(0xFFB3261E)
internal val coral300 = Color(0xFFFF8A65)

internal val crimson600 = Color(0xFFB3261E)
internal val crimson320 = Color(0xFFFF7A70)

internal val orange600 = Color(0xFF984700)
internal val orange240 = Color(0xFFFFA25C)

internal val amber600 = Color(0xFF745B00)
internal val amber180 = Color(0xFFFFC400)

internal val lime590 = Color(0xFF3F6B00)
internal val lime200 = Color(0xFFA5D65A)

internal val green600 = Color(0xFF006D2F)
internal val green220 = Color(0xFF4CD97B)
