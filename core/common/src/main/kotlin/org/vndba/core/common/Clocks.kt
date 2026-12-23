package org.vndba.core.common

import java.time.Clock

/** The current time of this clock, in whole seconds since 1970-01-01T00:00:00Z. */
fun Clock.epochSecond(): Long = instant().epochSecond
