package org.vndba.domain.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.model.Permissions
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/** Checks a token with VNDB, then stores the session (ADR 0025). */
class LogInUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /**
     * Logs in with the text that the user typed. [rawToken] is trimmed, and the trimmed text is what is sent and
     * stored; a blank text throws `IllegalArgumentException` before any call. Nothing else is checked: VNDB judges the
     * token through `/authinfo`. Any exception of that call propagates and nothing was written. After the
     * verification, and without being cancellable, it clears the list and the details cache when the stored list owner
     * is not the account of the token, then stores the session. For another account these steps run inside
     * `SessionRepository.withoutOperations`, so no operation writes data of the former account after the clear.
     */
    suspend operator fun invoke(rawToken: String): Account {
        val token = rawToken.trim()
        require(token.isNotEmpty()) { "The token is blank" }
        val authInfo = sessionRepository.fetchAuthInfo(token)
        withContext(NonCancellable) {
            // No stored owner differs too: whose data is on the device is then unknown.
            if (sessionRepository.listOwnerId() != authInfo.id) {
                sessionRepository.withoutOperations {
                    vnListRepository.clearList()
                    vnDetailsRepository.clearDetailsCache()
                    sessionRepository.saveSession(token, authInfo)
                }
            } else {
                sessionRepository.saveSession(token, authInfo)
            }
        }
        return authInfo.toAccount()
    }

    private fun AuthInfo.toAccount(): Account =
        Account(
            userId = id,
            username = username,
            permissions = Permissions(listRead = "listread" in permissions, listWrite = "listwrite" in permissions),
        )
}
