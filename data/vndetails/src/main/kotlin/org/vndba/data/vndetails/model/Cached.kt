package org.vndba.data.vndetails.model

import java.time.Instant

/** A value read from, or just written to, the cache, with the time it was fetched (to the second). */
data class Cached<out T>(
    val value: T,
    val fetchedAt: Instant,
)
