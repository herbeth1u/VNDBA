package org.vndba.domain.release

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.release.model.VnRelease
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

/** The stored page of a release. */
class ObserveReleasePageUseCase(
    private val releaseRepository: ReleaseRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /** Null without a copy. Until the release has its own copy, the one of the visual novel [from] is used. */
    operator fun invoke(
        id: ReleaseId,
        from: VnId?,
    ): Flow<ReleasePage?> =
        combine(observeRelease(id, from), vnDetailsRepository.observeVnsOfRelease(id)) { release, vns ->
            release?.let { ReleasePage(it, vns) }
        }.distinctUntilChanged()

    private fun observeRelease(
        id: ReleaseId,
        from: VnId?,
    ): Flow<VnRelease?> {
        val own = releaseRepository.observeRelease(id)
        if (from == null) return own
        return combine(own, releaseRepository.observeReleases(from)) { release, ofVn ->
            release ?: ofVn?.find { it.id == id }
        }
    }
}
