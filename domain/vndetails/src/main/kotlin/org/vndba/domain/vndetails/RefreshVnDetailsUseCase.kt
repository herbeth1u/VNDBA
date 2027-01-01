package org.vndba.domain.vndetails

import kotlinx.coroutines.flow.first
import org.vndba.data.character.CharacterRepository
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.VnId

/** Brings one part of the page of a VN up to date, with the age of the remote configuration. */
class RefreshVnDetailsUseCase(
    private val vnDetailsRepository: VnDetailsRepository,
    private val characterRepository: CharacterRepository,
    private val releaseRepository: ReleaseRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    /** With [force], VNDB is always asked. The failures are those of the Repository of the [part]. */
    suspend operator fun invoke(
        id: VnId,
        part: VnDetailsPart,
        force: Boolean,
    ) {
        val maxAgeSeconds = if (force) 0L else maxAgeSecondsOf(part)
        when (part) {
            VnDetailsPart.Details -> vnDetailsRepository.refreshDetails(id, maxAgeSeconds)
            VnDetailsPart.Characters -> characterRepository.refreshCharacters(id, maxAgeSeconds)
            VnDetailsPart.Releases -> releaseRepository.refreshReleases(id, maxAgeSeconds)
        }
    }

    private suspend fun maxAgeSecondsOf(part: VnDetailsPart): Long {
        val config = remoteConfigRepository.config.first()
        return when (part) {
            VnDetailsPart.Details, VnDetailsPart.Characters -> config.detailsFreshSeconds
            VnDetailsPart.Releases -> config.releasesFreshSeconds
        }.toLong()
    }
}
