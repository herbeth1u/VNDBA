package org.vndba.domain.vnlist

import kotlinx.coroutines.flow.first
import org.vndba.core.logging.ExpectedFailure
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListSyncAges
import org.vndba.data.vnlist.model.VnListSyncTrigger

/**
 * Synchronises the list of the connected account. It does nothing without a connected session. The account is read
 * inside `withToken`, where it cannot change. An expected failure, a logout included, is swallowed, because
 * `VnListRepository.syncState` and the session already show it; anything else is rethrown.
 */
class SyncVnListUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    // `ExpectedFailure` is an interface: it cannot be named in a catch.
    @Suppress("TooGenericExceptionCaught", "InstanceOfCheckForException")
    suspend operator fun invoke(trigger: VnListSyncTrigger) {
        try {
            sessionRepository.withToken { token ->
                val account =
                    (sessionRepository.session.first() as? Session.Connected)?.account ?: return@withToken
                val config = remoteConfigRepository.config.first()
                val ages = VnListSyncAges(config.listFreshSeconds.toLong(), config.listFullReadSeconds.toLong())
                vnListRepository.sync(token, account.userId, account.permissions.listRead, trigger, ages) {
                    sessionRepository.refreshAccount(token).permissions.listRead
                }
            }
        } catch (e: Exception) {
            if (e !is ExpectedFailure) throw e
        }
    }
}
