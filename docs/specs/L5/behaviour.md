# Lot L5 - Behaviour
Purpose: state what the synchronisation does and what My VN list shows of it, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-23

## Behaviour
The local database is a mirror of the VNDB list of one account. A run of the synchronisation has two parts: an incremental read, which brings the recent changes in one request, then, when it is due, a full read of the list by ascending id, which also finds the removed entries and the changes that VNDB does not date. The full read replaces the deletion sweep of the earlier documents.

### Triggers
| Trigger | Where | `VnListSyncTrigger` | Effect |
|---|---|---|---|
| Start of the app with a connected session | reaction of `AppViewModel` | `Automatic` | runs when the list is not fresh |
| Login, or login again after a rejected token | the same reaction: `session` emits `Connected` | `Automatic` | the same |
| Return to the foreground | the same reaction: `uiState` is collected again after more than 5 seconds without a collector, so `session` is read again | `Automatic` | the same: a success less than 5 minutes old is fresh |
| Pull-to-refresh on My VN list | `VnListViewModel.onRefresh` | `Manual` | always runs, with a full read |
| "Retry" of the banner or of the failure state | `VnListViewModel.onRefresh` | `Manual` | the same |

The app does not synchronise in the background, does not watch the connectivity, and does not repeat a synchronisation while it stays in the foreground (`API-SYNC-7`).

### The My VN list screen
The top bar and the insets are unchanged. For `Loading`, `NotConnected` and `TokenRejected` the content is the one of lot L4, without pull-to-refresh. `TokenRejected` hides the list that is on the device: the banner above the list is lot L7.

For the four other statuses the content of the `Scaffold` is a Material 3 `PullToRefreshBox(isRefreshing = uiState.isRefreshing, onRefresh = onRefresh, modifier = Modifier.padding(innerPadding).fillMaxSize())` that holds a `LazyColumn(Modifier.fillMaxSize())`. A lazy list keeps its position by key, so a banner that appears above the body would be out of sight: when a banner appears or goes while the list is at its top, the screen calls `LazyListState.requestScrollToItem(0)`. When the user has scrolled, nothing moves. Its items, in order:
1. key `limited`, when `showLimitedAccess`: `StatusBanner`, tone `Info`, icon `AppIcon.Info`, title `vnlist_limited_title`, message `vnlist_limited_message`, action `StateAction(stringResource(R.string.vnlist_limited_action), onOpenTokens)`. The Route opens `TOKEN_PAGE_URL` in a custom tab (`SEC-12`).
2. key `failure`, when `failure != null` and the status is not `FirstSyncFailed`: `StatusBanner`, tone `Error`, icon `AppIcon.Offline` when `isOffline`, else `AppIcon.Error`, title and message of `failure`, action `StateAction(stringResource(R.string.vnlist_retry), onRefresh)`.
3. key `body`, always: a `Box` with `Modifier.fillParentMaxSize()` that holds the body of the status.

Each banner has the outer padding 16 dp at the start and the end, and 8 dp at the top and the bottom.

| Status | Body |
|---|---|
| `FirstSync` | a `Column` with `LoadingBar()` then `EmptyState(title = vnlist_first_sync_title, message = vnlist_first_sync_message, icon = AppIcon.MyVnList)` |
| `FirstSyncFailed` | `OfflineState` when `isOffline`, else `ErrorState`, with the title and the message of `failure` and the action "Retry" |
| `Empty` | `EmptyState(title = vnlist_empty_title, message = vnlist_empty_message, icon = AppIcon.MyVnList)`, with the existing texts |
| `Content` | a centred `Column`, spacing 8 dp, padding 24 dp: `count` in `titleLarge`, `detail` in `bodyMedium` with the colour `onSurfaceVariant`, both centred. Lot L7 replaces these two texts by the list |

`StatusBanner` is a `Card` that fills the width, with the colours `errorContainer` and `onErrorContainer` for `Error`, `secondaryContainer` and `onSecondaryContainer` for `Info`. Inside, a `Row` with the padding 16 dp and the spacing 12 dp holds the icon (24 dp, `contentDescription = null`, because the title says the same) and a `Column` with the weight 1 and the spacing 4 dp: the title in `titleSmall`, then the message in `bodyMedium`. Under the `Row`, which then has no bottom padding, the action is a `TextButton` aligned to the end, whose content colour is the content colour of the card. Its outer padding is 4 dp at the start and the end and 2 dp at the bottom: with the space that the button keeps around its label, the label is 16 dp from the edges of the card, and the touch target stays 48 dp high. The width is at most 640 dp, centred (`UI-7`): the root of the component is a `Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter)` that holds the card.

### The state of the screen
The private flow `content` is the `combine` of three flows, in this order: `sessionRepository.session`, `vnListRepository.syncState` and `vnListRepository.observeEntryCount()`. It gives every member of the table and of the list below, with its text ready. `uiState` is the `combine` of `content` and of the private `refreshing: MutableStateFlow<Boolean>`, and only copies their values: a change of `refreshing` does not prepare the texts again. `isRefreshing` is false when the session is not `Connected`. It runs on `dispatchers.io`, with `stateIn(viewModelScope + exceptionHandler, WhileSubscribed(5_000), VnListUiState(VnListScreenStatus.Loading))`.

| Session | `lastSyncedAt` | Entries | `isSyncing` | `failure` | Status | `detail` |
|---|---|---|---|---|---|---|
| `NotConnected` | any | any | any | any | `NotConnected` | null |
| `Expired` | any | any | any | any | `TokenRejected` | null |
| `Connected` | not null | 0 | any | any | `Empty` | null |
| `Connected` | not null | 1 or more | any | any | `Content` | "Last synchronised" with the time |
| `Connected` | null | 1 or more | true | any | `Content` | `vnlist_downloading_rest` |
| `Connected` | null | 1 or more | false | any | `Content` | `vnlist_incomplete` |
| `Connected` | null | 0 | true | any | `FirstSync` | null |
| `Connected` | null | 0 | false | null | `FirstSync` | null |
| `Connected` | null | 0 | false | not null | `FirstSyncFailed` | null |

- For `NotConnected` and `TokenRejected` every other member has its default value.
- `showLimitedAccess` is true when the session is `Connected` and `permissions.listRead` is false.
- `failure` is null when `syncState.failure` is null. Otherwise `isOffline` is true for `Offline` only, `title` comes from the table of the strings, and `message` is "Last synchronised" with the time when `lastSyncedAt` is not null, else `vnlist_incomplete_short`. For `FirstSyncFailed` the message is `vnlist_first_sync_failed_message`.
- `failure` stays shown while a new run is in progress: a run clears it when it succeeds.
- `count` is `UiText.Plural(R.plurals.vnlist_count, quantity = n, args = [n])`, where the argument is `NumberFormat.getIntegerInstance(Locale.ENGLISH).format(n)`: "1 visual novel", "527 visual novels", "1,250 visual novels".
- The time is `lastSyncedAt.formatTimeOrDateTime(clock.instant(), ZoneId.systemDefault())`, computed when the state is computed. A screen that stays open over midnight keeps its text until the next change of the state.

### The strings
All in `feature/vnlist/src/main/res/values/strings.xml`. The existing strings are unchanged.
| Name | Text |
|---|---|
| `vnlist_count` (plurals) | one: "%1$s visual novel"; other: "%1$s visual novels" |
| `vnlist_last_synced` | "Last synchronised %1$s" |
| `vnlist_downloading_rest` | "Downloading the rest of your list." |
| `vnlist_incomplete` | "This list is incomplete. Pull down to download the rest." |
| `vnlist_incomplete_short` | "This list is incomplete." |
| `vnlist_first_sync_title` | "Downloading your list" |
| `vnlist_first_sync_message` | "Your visual novels will appear here." |
| `vnlist_first_sync_failed_message` | "Your list was not downloaded yet." |
| `vnlist_limited_title` | "Limited access" |
| `vnlist_limited_message` | "Your token cannot read your private lists, so only the public part is synchronised. Allow the token to read your list on VNDB, then pull down to refresh." |
| `vnlist_limited_action` | "Manage tokens on VNDB" |
| `vnlist_failure_offline_title` | "No connection" |
| `vnlist_failure_rate_limited_title` | "VNDB receives too many requests" |
| `vnlist_failure_server_title` | "VNDB has a problem" |
| `vnlist_failure_unexpected_title` | "The synchronisation failed" |
| `vnlist_retry` | "Retry" |

The previews of `VnListScreen.kt`, light and dark, are the existing `VnListScreenLoading`, `VnListScreenNotConnected`, `VnListScreenTokenRejected`, `VnListScreenEmpty`, and the new `VnListScreenFirstSync`, `VnListScreenFirstSyncFailed`, `VnListScreenContent`, `VnListScreenContentWithBanners` (both banners). `StatusBanner.kt` has the previews `StatusBannerInfoPreview` and `StatusBannerErrorPreview`.

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `FRESH_SECONDS` | 300 | s | Age under which an automatic synchronisation is skipped. 299 is fresh, 300 is due | constant, `VnListSyncPlan.kt`, until [telemetry lot T5](../../telemetry/lot-5.md#open-points) moves it to the remote configuration |
| `FULL_READ_SECONDS` | 86,400 | s | Age from which a full read is due without the user. 86,399 is not due, 86,400 is due | the same as `FRESH_SECONDS` |
| `PAGE_SIZE` | 100 | entries | Size of a page, the maximum of the API | existing constant, `VnListRemoteDataSource.kt` |
| `DELETE_CHUNK_SIZE` | 500 | ids | Size of one `IN` list | existing constant, `VnListDao.kt` |
| `REFRESH_INDICATOR_MIN` | 500 | ms | Shortest time that the pull indicator is shown | private constant, `VnListViewModel.kt` |
| `STOP_TIMEOUT_MS` | 5,000 | ms | Time without a collector after which the reactions stop | existing private constants of the two ViewModels |

The four others stay constants (`SPEC-16`): `PAGE_SIZE` is the maximum of the API, `DELETE_CHUNK_SIZE` a limit of SQLite, and the two durations in ms are interface details that no server condition changes.

## States
| State | Behaviour |
|---|---|
| Loading | The session or the database has not answered: `Loading`, a `LoadingBar`. The first download: `FirstSync` |
| Empty | A complete list without an entry: `Empty` |
| Error | With local entries: the failure banner above the content. Without one: `FirstSyncFailed` |
| Offline | The same as Error, with the title "No connection" and the icon `Offline`. The local list stays readable. Nothing starts by itself when the connection comes back: the user taps "Retry", or the next automatic trigger runs |
| Read-only | A token without `listwrite` changes nothing here. A token without `listread`: the public part is mirrored and the limited-access banner is shown |
| First run | Not logged in: `NotConnected`, unchanged. After the first login: `FirstSync`, then `Content` as soon as the first page is saved, with "Downloading the rest of your list." until the end |

## Data and API
| Order | Request | When |
|---|---|---|
| 1 | `GET /authinfo` | every run that is not skipped as fresh |
| 2 | `GET /ulist_labels?fields=count` | the same |
| 3 | `POST /ulist` with `LIST_CARD`, `sort` `lastmod`, `reverse` true, `results` 100, pages 1, 2 and on | the same |
| 4 | `POST /ulist` with `LIST_CARD`, `sort` `id`, `results` 100, `page` 1, no filter for the first page, then `["id",">","v<last id>"]` | when the full read is due |

A run without a full read costs 3 requests. A run with a full read costs 3 requests and one per 100 entries, rounded up, with a minimum of one: 9 requests for 527 entries, which the bucket of 10 requests lets pass without a wait. The retries, the rate limit and the timeouts are those of the client (`API-CLI-2`, `API-CLI-4`).

| Failure of a run | `VnListSyncState.failure` | Session | Reported |
|---|---|---|---|
| `NetworkException.Offline` | `Offline` | unchanged | no |
| `NetworkException.RateLimited` | `RateLimited` | unchanged | no |
| `NetworkException.Server` | `Server` | unchanged | no |
| `NetworkException.Unauthorized` | null | `Expired`, through `withToken` | no |
| any other `ExpectedFailure` | null | unchanged | no |
| anything else, `Malformed` and `Unknown` included | `Unexpected` | unchanged | once: the same instance is rethrown, and `AppErrorReporter` ignores an instance that it has seen |
| `CancellationException` | keeps its value | unchanged | no |

The failure is held in memory: a new process starts without one.

A token without `listread` receives HTTP 200 with the public entries only, and the private labels are absent. No request fails for it.

The table `list_sync` is new in the schema version 1. An installation of a development build with the earlier schema fails when it opens its database, because the version did not change: the developer clears the data of the app. No release exists (`ARCH-DATA-10`).

## Specification
### The coroutines
In the pseudo-code of this lot, `launch` is the real function of `kotlinx.coroutines`, and it starts a coroutine that nobody awaits for a result. `async` is not used. The lot has these four calls and no other:
| Call | Scope | Context passed to `launch` | Dispatcher | A failure goes to |
|---|---|---|---|---|
| the effect of `sessionReaction`, `AppViewModel` | `viewModelScope` | `exceptionHandler + dispatchers.io` | io | `exceptionHandler`, which reports it (`ARCH-STATE-19`) |
| `onRefresh`, `VnListViewModel` | `viewModelScope` | `exceptionHandler + dispatchers.io` | io | the same |
| `shown`, inside `onRefresh` | the coroutine of `onRefresh` | nothing: it inherits | io | it only calls `delay`, so it cannot fail; it is cancelled with its parent |
| `run.job`, inside `sync` | the `coroutineScope` of `sync` | nothing: it inherits | io, from the `withContext` of `sync` | the `coroutineScope`, which rethrows it to the caller of `sync`, and so to the handler of one of the two first rows |

The two child calls pass no handler, because the library ignores the handler of a child coroutine.

### One run at a time
`sync` runs in `withContext(dispatchers.io)`. The class holds a `Mutex`, the current `Run` and a `MutableStateFlow<RunStatus>`.
```
private class Run(val ownerId: String, @Volatile var fullReadRequested: Boolean) {
    lateinit var job: Job
    @Volatile var skippedFullRead = false     // set when the run decides that no full read is due
}
private data class RunStatus(val isSyncing: Boolean = false, val failure: VnListSyncFailure? = null)

sync(token, ownerId, canReadPrivate, trigger, refreshCanReadPrivate) = withContext(io) { coroutineScope {
    val manual = trigger == Manual
    val joined: Run? = mutex.withLock {
        val current = running?.takeUnless { it.job.isCompleted }
        if (current != null && current.ownerId == ownerId) {
            if (manual) current.fullReadRequested = true
            current
        } else {
            current?.job?.cancelAndJoin()
            val run = Run(ownerId, fullReadRequested = manual)
            run.job = launch { execute(run, token, canReadPrivate, refreshCanReadPrivate) }   // child of this coroutineScope: io, no handler
            running = run
            null
        }
    }
    joined?.job?.join()     // outside the lock; a failure of the joined run is not thrown here
    if (manual && joined?.skippedFullRead == true) <do the whole body again, from the lock>
} }

clearList() = withContext(io) { mutex.withLock {
    running?.job?.cancelAndJoin()
    running = null
    local.clear()
    status.value = RunStatus()
} }
```
1. The call that starts the run is its parent: `coroutineScope` rethrows the failure of the run to it, and returns normally when the run was cancelled by another call.
2. A run never takes the lock, so a wait inside the lock cannot block it.
3. When the caller that started the run is cancelled, the run is cancelled, and the callers that joined it return.
4. A manual call that joins a run is answered by its full read, whether that read is to come or in progress. When the run had already decided to do none, the manual call starts again and makes its own run: a pull always gives a full read. A run that failed or was cancelled before the decision is not repeated, because `skippedFullRead` is false.

### The run
`now` is `clock.epochSecond()`, an extension of `:core:common`, read again at each use.
```
execute(run, token, canReadPrivate, refreshCanReadPrivate):
 1  record = local.syncRecord()
    if (record?.ownerId != run.ownerId) { local.clear(); record = null }        // also when there is no record
 2  if (!run.fullReadRequested && record != null && isFresh(record, canReadPrivate, status.value.failure, now)) {
        run.skippedFullRead = true
        return
    }
    status.update { it.copy(isSyncing = true) }
    try {
 3      readPrivate = refreshCanReadPrivate()
 4      local.saveLabels(remote.fetchLabels(token).labels.map { it.toModel() })
 5      record = incrementalRead(record ?: ListSyncRecord(run.ownerId, listRead = readPrivate), token)
 6      record = fullRead(record, readPrivate, manual = run.fullReadRequested, token)   // Skip sets run.skippedFullRead
 7      local.saveSyncRecord(record.copy(syncedAt = now))
        status.value = RunStatus(isSyncing = false, failure = null)
    } catch (e: CancellationException) { status.update { it.copy(isSyncing = false) }; throw e
    } catch (e: Exception) { status.value = RunStatus(isSyncing = false, failure = failureOf(e)); throw e }
```
`failureOf` is the table of [Data and API](#data-and-api). `syncState` is `combine(status, local.observeSyncRecord())`, then `distinctUntilChanged()`, then `flowOn(dispatchers.io)`; `lastSyncedAt` is `syncedAt` as an `Instant`, null without a record.

### Freshness
```
isFresh(record, canReadPrivate, lastFailure, now) =
    record.syncedAt != null && record.fullReadStartedAt == null && record.listRead == canReadPrivate &&
    lastFailure == null && now - record.syncedAt in 0 until FRESH_SECONDS
```
A clock that was set back gives a negative age, which is not fresh.

### The incremental read
```
incrementalRead(record, token):
    collected = []
    remote.recentEntryPages(token), page by page:
        for (entry in page.items)
            if (record.watermark != null && entry.lastmod < record.watermark) stop everything
            collected += entry
        if (record.watermark == null) stop after this page
        go on while the page has more
    next = collected.firstOrNull()?.lastmod ?: record.watermark ?: 0
    saved = record.copy(watermark = next)
    local.saveRecentEntries(collected, saved)      // one transaction, after the last page
    return saved
```
1. `lastmod` is compared in epoch seconds. An equal value is collected.
2. Nothing is saved before the last page. The pages arrive from the newest to the oldest: saving the newest first and stopping would move the highest `lastmod` over changes that were never read.
3. Without a watermark, one page is enough: the full read that follows brings the rest. The page gives the user 100 entries at once.
4. The early stop uses `Flow.transformWhile` or `takeWhile`, never an exception written by hand.

### The full read plan
| Case, first match wins | Plan |
|---|---|
| `manual` false, `fullReadAt` not null, `fullReadStartedAt` null, `listRead == canReadPrivate`, and `now - fullReadAt` in `0 until 86,400` | `Skip` |
| `fullReadStartedAt` not null, `listRead == canReadPrivate`, `syncedAt` null | `Resume(fullReadCursor)` |
| `fullReadStartedAt` not null, `listRead == canReadPrivate`, `manual` false, and `now - fullReadStartedAt` in `0 until 86,400` | `Resume(fullReadCursor)` |
| every other case | `Restart` |

The second row resumes at any age and also for a pull: the user waits for the missing part, not for the part that is there. `fullReadAt` keeps the start of the read, so a read that took more than a day is due again at once.

### The full read
```
fullRead(record, readPrivate, manual, token):
    plan = planFullRead(record, readPrivate, manual, now)
    Skip          -> return record
    Restart       -> current = record.copy(listRead = readPrivate, fullReadStartedAt = now, fullReadCursor = null)
                     local.saveSyncRecord(current)
    Resume(after) -> current = record
    loop:
        page = remote.entriesAfter(token, current.fullReadCursor).toPage { it.toModel() }
        check(page.items.isNotEmpty() || !page.hasMore)
        check(the ids of the page are strictly increasing, and the first is greater than current.fullReadCursor)
        after = current.fullReadCursor
        if (page.hasMore)
            current = current.copy(fullReadCursor = page.items.last().id)
            local.saveFullReadPage(page.items, after, through = page.items.last().id, current)
        else
            current = current.copy(fullReadAt = current.fullReadStartedAt, fullReadStartedAt = null, fullReadCursor = null)
            local.saveFullReadPage(page.items, after, through = null, current)
            return current
```
1. The two `check` calls throw `IllegalStateException` with the texts "An empty page of /ulist says that more follow" and "The ids of /ulist are not increasing". No text holds an id or a title. The failure is `Unexpected`, and the page changes nothing.
2. The cursor is an id, not a page number: an entry that is added or removed on VNDB during the read moves no other entry out of a page.
3. Every page increases the cursor, so the read ends.
4. A change made on VNDB during the full read has a `lastmod` at or above the watermark of step 5 of the run, so the next incremental read brings it.

### The account refresh
1. `refreshAccount(token)` calls `remote.fetchAuthInfo(token)`. A failure is rethrown and stores nothing.
2. The mapper keeps `listread` and `listwrite` of the answer. `store.updateAccount(ifToken = token, username, permissions)` stores their names.
3. It returns `Account(userId, username, permissions)` of the answer.

When the values changed, `session` emits a new `Connected`, and the reaction of `AppViewModel` asks for an `Automatic` synchronisation, which joins the run in progress. When nothing changed, nothing is emitted, so the reaction cannot loop.

### The guard of the logout
`SessionRepository` holds `guard: Mutex` and `operations: MutableSet<Operation>`, made by `ConcurrentHashMap.newKeySet()`.
```
private class Operation(val job: Job) {
    @Volatile var stopped = false
}

withToken(block) = withContext(io) {
    var operation: Operation? = null
    try {
        coroutineScope {
            val own = Operation(coroutineContext.job)
            operation = own
            try {
                val token = guard.withLock { operations += own; usableToken() }     // waits while a guard runs
                try { block(token) }
                catch (e: NetworkException.Unauthorized) { store.markExpired(ifToken = token); throw e }
            } finally { operations -= own }
        }
    } catch (e: CancellationException) {
        ensureActive()                                                  // the caller itself is cancelled: rethrown
        if (operation?.stopped == true) throw SessionException.NotConnected()
        throw e
    }
}

withoutOperations(block) = withContext(io) { guard.withLock {
    val running = operations.toList()
    running.forEach { it.stopped = true; it.job.cancel() }
    running.forEach { it.job.join() }
    block()
} }
```
1. The lock of the guard is held for the read of the token only, never during a block of `withToken`: operations run in parallel, and a guard waits for no request, because it cancels it.
2. An operation asked during a guard waits, then reads the stored session. After a logout it throws `SessionException.NotConnected` without a call of its block. After a login it gets the new token: this is how the `Automatic` synchronisation that the new session starts is not lost. After a guard that failed it goes on with the old session.
3. A stopped operation throws `SessionException.NotConnected`, an `ExpectedFailure`: nothing is reported, and `syncState.failure` keeps its value, because the run itself was cancelled.
4. `VnListRepository.clearList()` keeps its own cancel: it is correct when it is called without the guard too.

### The refresh of the user
```
onRefresh():
    if (!refreshing.compareAndSet(expect = false, update = true)) return
    viewModelScope.launch(exceptionHandler + dispatchers.io) {
        val shown = launch { delay(REFRESH_INDICATOR_MIN) }      // child of this coroutine: io, no handler
        try { syncVnList(VnListSyncTrigger.Manual) }
        finally { withContext(NonCancellable) { shown.join() }; refreshing.update { false } }
    }
```
The indicator of `PullToRefreshBox` stays on the screen when `isRefreshing` goes to true and back to false between two frames; the 500 ms avoid it. An automatic synchronisation never shows the pull indicator.

### The time of the last synchronisation
`Instant.formatTimeOrDateTime(now, zone)`, an extension of `:core:common`, compares the two dates in `zone`. The same date gives the pattern `HH:mm`; any other date, past or future, gives `d MMM yyyy, HH:mm`. Both use `DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)`. Examples: "14:32", "3 Dec 2026, 09:05".
