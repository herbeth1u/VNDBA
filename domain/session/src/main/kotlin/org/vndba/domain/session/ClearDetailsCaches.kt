package org.vndba.domain.session

import org.vndba.data.character.CharacterRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.vndetails.VnDetailsRepository

/**
 * Erases the three caches of the details (`SEC-9`). A failure of one does not keep the two others: each one is tried,
 * then the first failure is thrown.
 */
internal suspend fun clearDetailsCaches(
    vnDetailsRepository: VnDetailsRepository,
    characterRepository: CharacterRepository,
    releaseRepository: ReleaseRepository,
) {
    val results =
        listOf(
            runCatching { vnDetailsRepository.clearDetailsCache() },
            runCatching { characterRepository.clearCharacterCache() },
            runCatching { releaseRepository.clearReleaseCache() },
        )
    results.forEach { it.getOrThrow() }
}
