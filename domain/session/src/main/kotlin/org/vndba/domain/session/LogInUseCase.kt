package org.vndba.domain.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.vndba.data.character.CharacterRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/** Checks a token with VNDB, then stores the session (ADR 0025). */
class LogInUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
    private val characterRepository: CharacterRepository,
    private val releaseRepository: ReleaseRepository,
) {
    /**
     * Logs in with the text that the user typed. [rawToken] is trimmed, and the trimmed text is what is sent and
     * stored; a blank text throws `IllegalArgumentException` before any call. Nothing else is checked: VNDB judges the
     * token through `/authinfo`. Any exception of that call propagates and nothing was written. After the
     * verification, and without being cancellable, it clears the list and the three details caches when the stored list
     * owner is not the account of the token, then stores the session. For another account these steps run inside
     * `SessionRepository.withoutOperations`, so no operation writes data of the former account after the clear.
     */
    suspend operator fun invoke(rawToken: String): Account {
        val token = rawToken.trim()
        require(token.isNotEmpty()) { "The token is blank" }
        val account = sessionRepository.fetchAccount(token)
        withContext(NonCancellable) {
            // No stored owner differs too: whose data is on the device is then unknown.
            if (sessionRepository.listOwnerId() != account.userId) {
                sessionRepository.withoutOperations {
                    vnListRepository.clearList()
                    clearDetailsCaches(vnDetailsRepository, characterRepository, releaseRepository)
                    sessionRepository.saveSession(token, account)
                }
            } else {
                sessionRepository.saveSession(token, account)
            }
        }
        return account
    }
}
