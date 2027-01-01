package org.vndba.domain.release

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.supervisorScope
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.ReleaseId

/** Brings the page of a release up to date, with the age of the remote configuration. */
class RefreshReleasePageUseCase(
    private val releaseRepository: ReleaseRepository,
    private val vnDetailsRepository: VnDetailsRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    /**
     * The release and its visual novels are asked at the same time, and the failure of one does not stop the other.
     * With [force], VNDB is always asked. When both have ended, throws the failure of the release, otherwise the one
     * of the visual novels.
     */
    suspend operator fun invoke(
        id: ReleaseId,
        force: Boolean,
    ) {
        val maxAgeSeconds = if (force) 0L else freshSeconds()
        supervisorScope {
            val release = async { releaseRepository.refreshRelease(id, maxAgeSeconds) }
            val visualNovels = async { vnDetailsRepository.refreshVnsOfRelease(id, maxAgeSeconds) }
            joinAll(release, visualNovels)
            release.await()
            visualNovels.await()
        }
    }

    private suspend fun freshSeconds(): Long =
        remoteConfigRepository.config
            .first()
            .releasesFreshSeconds
            .toLong()
}
