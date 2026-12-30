package org.vndba.domain.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** The tokens that `MaterialTheme` does not have, for a composable under the theme of the same name (`UI-12`). */
object VndbaTheme {
    val colors: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current
}
