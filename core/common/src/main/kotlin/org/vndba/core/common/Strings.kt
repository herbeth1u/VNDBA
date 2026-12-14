package org.vndba.core.common

/** Cuts the text to [maxLength] characters and ends it with an ellipsis when it was longer. */
fun String.ellipsize(maxLength: Int): String {
    require(maxLength >= 1) { "maxLength must be at least 1" }
    return if (length <= maxLength) this else take(maxLength - 1) + ELLIPSIS
}

private const val ELLIPSIS = '…'
