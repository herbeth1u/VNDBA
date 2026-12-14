package org.vndba.feature.vnlist

/**
 * A stand-in for a navigation key. It reaches the ViewModel through `koinViewModel { parametersOf(key) }`
 * (ARCH-STATE-10), so that the first composed frame already knows it.
 */
data class VnListKey(
    val heading: String,
)
