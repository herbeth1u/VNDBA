package org.vndba.domain.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.vndba.data.character.CharacterRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/** Erases the data of the account from the device and keeps the preferences (`SEC-6`, ADR 0025). */
class LogOutUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
    private val characterRepository: CharacterRepository,
    private val releaseRepository: ReleaseRepository,
) {
    /**
     * Clears the list, then the three details caches, then the session, without being cancellable. The steps run inside
     * `SessionRepository.withoutOperations`: the running operations are stopped first, and none starts before the end.
     * A failure stops the later steps and propagates; the three caches are one step ([clearDetailsCaches]). No request
     * is made: VNDB has no call that revokes a token.
     */
    suspend operator fun invoke() {
        withContext(NonCancellable) {
            sessionRepository.withoutOperations {
                vnListRepository.clearList()
                clearDetailsCaches(vnDetailsRepository, characterRepository, releaseRepository)
                // The token goes last: if the process dies before this line, the user can still repeat the logout.
                sessionRepository.clearSession()
            }
        }
    }
}
