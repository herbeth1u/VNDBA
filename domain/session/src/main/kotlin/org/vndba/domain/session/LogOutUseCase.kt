package org.vndba.domain.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.vndba.data.session.SessionRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/** Erases the data of the account from the device and keeps the preferences (`SEC-6`, ADR 0025). */
class LogOutUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /**
     * Clears the list, then the details cache, then the session, without being cancellable. The three steps run inside
     * `SessionRepository.withoutOperations`: the running operations are stopped first, and none starts before the end.
     * A failure stops the later steps and propagates. No request is made: VNDB has no call that revokes a token.
     */
    suspend operator fun invoke() {
        withContext(NonCancellable) {
            sessionRepository.withoutOperations {
                vnListRepository.clearList()
                vnDetailsRepository.clearDetailsCache()
                // The token goes last: if the process dies before this line, the user can still repeat the logout.
                sessionRepository.clearSession()
            }
        }
    }
}
