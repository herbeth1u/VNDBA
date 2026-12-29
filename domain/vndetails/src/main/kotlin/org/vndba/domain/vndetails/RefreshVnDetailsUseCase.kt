package org.vndba.domain.vndetails

import kotlinx.coroutines.flow.first
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.VnId

/** Brings the details of a VN up to date, with the age of the remote configuration. */
class RefreshVnDetailsUseCase(
    private val vnDetailsRepository: VnDetailsRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    /** With [force], VNDB is always asked. The failures are those of `VnDetailsRepository.refreshDetails`. */
    suspend operator fun invoke(
        id: VnId,
        force: Boolean,
    ) {
        val maxAgeSeconds =
            if (force) {
                0L
            } else {
                remoteConfigRepository.config
                    .first()
                    .detailsFreshSeconds
                    .toLong()
            }
        vnDetailsRepository.refreshDetails(id, maxAgeSeconds)
    }
}
