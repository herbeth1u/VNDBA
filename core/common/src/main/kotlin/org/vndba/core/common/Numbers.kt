package org.vndba.core.common

import java.text.NumberFormat
import java.util.Locale

/** 11748 gives "11,748". */
fun formatInteger(number: Int): String = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(number)
