package org.vndba.data.vnlist.model

/** From which age, in seconds, an automatic synchronisation ([fresh]) and a full read ([fullRead]) are due. */
data class VnListSyncAges(
    val fresh: Long,
    val fullRead: Long,
)
