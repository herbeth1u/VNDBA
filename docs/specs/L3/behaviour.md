# Lot L3 - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-21

## Behaviour
Lot L3 builds the local database and the code that reads and writes it. It has no screen. The product rules that it implements are in [navigation and screens](../../product/navigation-and-screens.md#my-vn-list-advanced-filters-panel) and [data layer](../../architecture/data-layer.md#cache-lifetimes); the rules decided in this lot are in the Specification below.

1. **Writing the list.** Two functions fetch and save in one call, because nothing happens between the two: `refreshLabels(token)` (the labels, read at every synchronisation) and `refreshAllEntries(token)` (the first synchronisation: every page of `/ulist`, one `saveEntries` transaction per page). Lot L5 calls `recentEntryPages` and `sweepPages`, decides where to stop and what to keep, then calls `saveEntries` and `deleteEntries` with the ids that the deletion sweep found missing ([sync](../../api/sync.md)). An edit calls `saveEntries` or `deleteEntries` without any fetch. Each save is one transaction. Lot L3 contains no other synchronisation logic. Whether the visibility of these functions can be narrowed further is a question of lot L5.
2. **Reading the list.** Lot L7 collects `VnListRepository.observeCards()` and `observeLabels()`, and computes the visible list in its ViewModel with `applyCriteria` then `filterByText`. The database is read once per change of the database, never once per keystroke or per change of sort or filter: both functions run on the list already in memory.
3. **Reading the details.** Lots L8 and L9 call `cachedDetails`, `cachedCharacters` or `cachedReleases` first. On a miss, or when `fetchedAt` is older than the Time To Live of the data ([data layer](../../architecture/data-layer.md#cache-lifetimes)), or on a pull-to-refresh, they call `refreshDetails`, `refreshCharacters` or `refreshReleases`. Offline, they show the cached value when there is one.
4. **Logout.** Lot L4 calls `clearList()`. Whether it also calls `clearDetailsCache()` is the decision recorded in [README](README.md#open-points).
5. **Schema version.** The schema of `vndba.db` stays at version 1 until the release 5.0.0. A change of schema is made in the entities and the build regenerates `1.json`. A debug build that already holds a database of another layout under version 1 does not open it: the developer clears the application data of the emulator (see Migration of the database).

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `DELETE_CHUNK_SIZE` | 500 | ids | Ids in one `IN (...)` list of a delete | constant in `VnListDao.kt` |
| `DETAILS_CACHE_CEILING` | 100 | VNs | VNs whose details are kept (any VN visited, in the list or not) | constant at the top of `VnDetailsDatabaseDataSource.kt` |
| `DETAILS_BLOB_FORMAT` | 1 | version | Layout of the stored bytes: gzip of the compact UTF-8 JSON text of the records | constant at the top of `VnDetailsDatabaseDataSource.kt` |
| `LAYOUT_HASH_LENGTH` | 16 | hexadecimal characters | Length of the prefix of the SHA-256 digest of the layout of a section | constant at the top of `VnDetailsDatabaseDataSource.kt` |
| `LENGTH_BAND_2_MINUTES` | 120 | minutes | Lower bound, included, of band 2 | constant in `VnListSelection.kt` |
| `LENGTH_BAND_3_MINUTES` | 600 | minutes | Lower bound, included, of band 3 | constant in `VnListSelection.kt` |
| `LENGTH_BAND_4_MINUTES` | 1800 | minutes | Lower bound, included, of band 4 | constant in `VnListSelection.kt` |
| `LENGTH_BAND_5_MINUTES` | 3000 | minutes | Lower bound, included, of band 5 | constant in `VnListSelection.kt` |
| `RELEASED_KEY_TBA` | 100000000 | sort key | Key of `Tba`, larger than the largest dated key 99999999 | constant in `VnListSelection.kt` |
| `RELEASED_KEY_MONTH_FILL` | 99 | day | Day written into the key of a `YearAndMonth` | constant in `VnListSelection.kt` |
| `RELEASED_KEY_YEAR_FILL` | 9999 | month and day | Month and day written into the key of a `YearOnly` | constant in `VnListSelection.kt` |
| `VOTE_MIN`, `VOTE_MAX` | 10, 100 | raw vote | Bounds, both included, of a `VoteSelection.Range` | constants in `VnListCriteria.kt` |
| `CUSTOM_LABEL_MIN_ID` | 10 | label id | Smallest id of a custom label (`API-PIT-27`) | constant in `VnListCriteria.kt` |
| Diacritic range | `0x0300` to `0x036F` | code points | Characters removed by `normaliseKey`, both bounds included | constants in `TextFilter.kt` |
| Query dispatcher | `AppDispatchers.io` | dispatcher | Context of the Room queries | `buildAppDatabase`, argument `queryContext` |

The status label ids (1 to 4) and the wishlist label ids (5 and 6) are the `labelId` of the enums of [contracts](contracts.md#exposes), block 3.

## States
| State | Behaviour |
|---|---|
| Loading | Not applicable: lot L3 has no screen. `observeCards()` emits its first list once the query ran; before that, the collector waits |
| Empty | An empty list: `observeCards()` emits an empty list, `observeLabels()` an empty list, `highestLastmod()` returns null, `entryCount()` returns 0, `applyCriteria` and `filterByText` return an empty list |
| Error | A database failure is thrown by the `suspend` function or by the flow. Lot L3 does not catch it: the caller (a ViewModel, ARCH-STATE-19) reports it once. The one failure that lot L3 handles is a corrupt cached blob (see Specification, "Reading a cached section") |
| Offline | Every function of this lot except `refreshDetails`, `refreshCharacters` and `refreshReleases` runs without network. A `refresh*` call fails with the `NetworkException` of lot L2 and leaves the stored sections unchanged |
| Read-only | Not applicable: lot L3 sends no request that writes to VNDB, and a read-only token changes nothing in the local database |
| First run | Every table is empty. A first `saveLabels` and `saveEntries` fill the list tables. `cachedDetails(id)` returns null |

## Data and API
**Tables of `:data:vnlist`.** Columns are listed as name type, `?` meaning nullable. Every other column is `NOT NULL`.
| Table | Columns | Primary key | Index | Written by |
|---|---|---|---|---|
| `vn` | `id` INTEGER, `title` TEXT, `alttitle` TEXT?, `olang` TEXT?, `image_thumbnail` TEXT?, `image_width` INTEGER?, `image_height` INTEGER?, `image_sexual` REAL?, `image_violence` REAL?, `released` TEXT?, `length` INTEGER?, `length_minutes` INTEGER?, `length_votes` INTEGER?, `rating` REAL?, `votecount` INTEGER? | `id` | none | `saveEntries`; deleted by `deleteEntries`, `clearList` |
| `ulist` | `vn_id` INTEGER, `added` INTEGER, `lastmod` INTEGER, `voted` INTEGER?, `vote` INTEGER?, `notes` TEXT? | `vn_id` | none | `saveEntries`; deleted by `deleteEntries`, `clearList` |
| `label` | `id` INTEGER, `is_private` INTEGER, `label` TEXT | `id` | none | `replaceLabels`; deleted by `clearList` |
| `ulist_label` | `vn_id` INTEGER, `label_id` INTEGER | `(vn_id, label_id)`, `WITHOUT ROWID` | `label_id` | `saveEntries`; deleted by `deleteEntries`, `clearList` |

**Tables of `:data:vndetails`.**
| Table | Columns | Primary key | Index | Written by |
|---|---|---|---|---|
| `vn_details_blob` | `vn_id` INTEGER, `section` INTEGER, `format` INTEGER, `layout_hash` TEXT, `fetched_at` INTEGER, `body` BLOB | `(vn_id, section)`, with rowid | the primary key only | `store`; deleted by `discard`, eviction, `clearAll` |
| `vn_details_access` | `vn_id` INTEGER, `last_accessed_at` INTEGER | `vn_id` | none | `store`, `touch`; deleted by `discard`, eviction, `clearAll` |

**Cached and not cached.** The list (four tables), the labels, and the details, characters and releases of a visited VN are cached by this lot. The rankings are cached by lot L12 in `:data:vncards`, the statistics by lot L13 in `:data:stats`, and Search results are not cached. Nothing in lot L3 stores the tags of the VNs of the list: the recommendations lot L15 decides where they go.

**Requests.** Lot L3 adds no endpoint, no field set and no filter. `refresh*` sends the requests of lot L2 (`POST /vn` with `VN_DETAILS`, `POST /character` with `CHARACTER_DETAILS`, `POST /release` with `RELEASE_DETAILS`) without a token, and keeps their errors: `NetworkException` types propagate to the caller, and `Malformed` and `Unknown` are reported by the client, once (`L2-I14`).

**Migration of the database.**
| Item | Before | After | Unexpected form |
|---|---|---|---|
| Schema of `vndba.db` | Version 1: the three `sample_*` tables of the skeleton, `1.json` | Version 1 still: the tables of `:data:vnlist` and `:data:vndetails` replace the `sample_*` tables, with no `Migration` (Q8) | Room opens an existing file whose version is 1 and whose layout differs from the entities with an `IllegalStateException` ("Room cannot verify the data integrity"): the developer runs `adb -s emulator-5554 shell pm clear org.vndba.app`. No code deletes the file. `fallbackToDestructiveMigration(dropAllTables = true)` stays in the debug builder and acts only when the stored version differs from the declared version, which cannot happen before 5.0.0 |
| Schema files | `app/schemas/org.vndba.app.AppDatabase/1.json` | `1.json` regenerated by the build, no `2.json`, no `3.json` | A schema file missing or stale fails `AppDatabaseSchemaTest` |
| First tested migration | none | none in this lot: the first `Migration` and its test on the real `AppDatabase` come with the first schema change after 5.0.0 (errata E8) | none |

## Specification
### Normalising a text (`normaliseKey`)
1. Convert the text to the normalisation form `NFD`.
2. Remove every character whose code is between `0x0300` and `0x036F`, both included.
3. Convert the result to the form `NFC`.
4. Convert it to lower case with `Locale.ROOT`.
The marks of the kana (`U+3099`, `U+309A`) are outside the range, so `ガ` stays `ガ`. A string with no character to change is returned as an equal string.

### Release date key (`releasedSortKey`)
```
Tba                  -> 100000000
FullDate(y, m, d)    -> y * 10000 + m * 100 + d
YearAndMonth(y, m)   -> y * 10000 + m * 100 + 99
YearOnly(y)          -> y * 10000 + 9999
Unrecognised, null   -> null
```
The year has four digits, so a dated key is at most 99999999. Examples: `2022-12-31` gives 20221231, `2022-12` gives 20221299, `2022` gives 20229999, so ascending order is `2022-12-31`, `2022-12`, `2022`, then `TBA`.

### Length band (`lengthBand`)
1. When `lengthMinutes` is not null: below 120 gives 1; 120 to 599 gives 2; 600 to 1799 gives 3; 1800 to 2999 gives 4; 3000 and above gives 5. A negative value gives 1.
2. Otherwise, when `length` is not null, the band is `length`.
3. Otherwise the band is null.
The thresholds are project constants. The documents of VNDB give no hour ranges (`Confirm at implementation` is recorded in [README](README.md#open-points)).

### Which cards match (`applyCriteria`, first part)
A card is kept when all four groups that are present accept it. A group that is absent (null, or an empty set) accepts every card.
```
accepts(status)      = criteria.status == null   || criteria.status.labelId in card.labelIds
accepts(wishlist)    = criteria.wishlist == null || criteria.wishlist.labelId in card.labelIds
accepts(votes)       = criteria.votes.isEmpty()  || criteria.votes.any { selects(it, card.vote) }
accepts(customLabels)= criteria.customLabelIds.isEmpty() || card.labelIds.any { it in criteria.customLabelIds }

selects(AnyVote, vote)       = vote != null
selects(NoVote, vote)        = vote == null
selects(Range(min, max), vote) = vote != null && vote >= min && vote <= max
```
`status` and `wishlist` hold one value at most, so within those two groups the values are exclusive. `votes` and `customLabelIds` combine their values with OR.

### How the kept cards are ordered (`applyCriteria`, second part)
Let `dir` be 1 for `Ascending` and -1 for `Descending`. `compare` is the natural order of `compareTo`: numbers by value, strings by the order of their UTF-16 code units. `idAscending(a, b)` is `compare(a.id.number, b.id.number)`.
```
orderBy(key):   // key may be null
    if key(a) == null && key(b) == null: return idAscending(a, b)
    if key(a) == null: return 1            // null last, whatever dir is
    if key(b) == null: return -1
    c = compare(key(a), key(b))
    return if c != 0 then c * dir else idAscending(a, b)
```
| Sort | Key | Rule |
|---|---|---|
| `Id` | `id.number` | `compare(a.id.number, b.id.number) * dir`; no tie exists |
| `TitleRomanized` | `titleKey` | `orderBy`; the key is never null |
| `TitleOriginal` | `originalKey` | `orderBy`; the key is never null |
| `ReleaseDate` | `releasedKey` | `orderBy` |
| `Length` | band, then minutes | see below |
| `Popularity` | `votecount` | `orderBy` |
| `Rating` | `rating` | `orderBy` |
| `Status` | `statusKey` | `orderBy`; ascending is Playing, Finished, Stalled, Dropped |
| `Vote` | `vote` | `orderBy` |

The `Length` rule:
```
if a.lengthBand == null && b.lengthBand == null: return idAscending(a, b)
if a.lengthBand == null: return 1
if b.lengthBand == null: return -1
if bands differ: return compare(a.lengthBand, b.lengthBand) * dir
// same band
if a.lengthMinutes == null && b.lengthMinutes == null: return idAscending(a, b)
if a.lengthMinutes == null: return 1          // known minutes before unknown, whatever dir is
if b.lengthMinutes == null: return -1
if minutes differ: return compare(a.lengthMinutes, b.lengthMinutes) * dir
return idAscending(a, b)
```
Consequences that the tests pin: ascending release date lists the dated entries from the oldest, then `TBA`, then the entries without a date; descending lists `TBA` first, then the dated entries from the newest, then the entries without a date. An entry with no vote, no rating, no `votecount`, no status label or no band is always last. `Status` uses `statusKey`, the lowest label id among 1 to 4 (decision of lot L7 pending, see [README](README.md#open-points)).

### Text filter (`filterByText`)
1. `TextFilter.of(text)` trims the text with `String.trim()`, then applies `normaliseKey`. Spaces inside the text stay.
2. A filter whose query is empty returns the receiver itself.
3. Otherwise a card is kept when `titleKey.contains(query)` or `alternateKey` is not null and `alternateKey.contains(query)`. The two keys are tested separately, so a query never matches across the end of the title and the start of the alternate title.
4. The order of the receiver is kept. `notes` and the titles other than `title` and `alttitle` are not searched.

### Writing entries (`saveEntries(entries)`)
1. For each `UlistEntry`, `toEntities()` builds the three kinds of rows: `VnEntity` from `entry.id.number` and the `UlistVn` values (`alttitle` as given, `released` as `released.toRaw()` of `:support:vndbmodel` ([contracts](contracts.md#exposes) block 7), `lengthMinutes`, `lengthVotes`, `rating`, `votecount` as given, the image as in [contracts](contracts.md#exposes) block 4); `UlistEntity` from `entry.id.number`, `added.epochSecond`, `lastmod.epochSecond`, `voted?.epochSecond`, `vote`, `notes`; one `UlistLabelEntity` per distinct id of `entry.labels`.
2. In one transaction, upsert every `VnEntity`, upsert every `UlistEntity`, delete the label links of every id of the call (chunks of 500), insert the new links. An entry that is written again replaces all its old values and all its old links.
3. When the list holds two entries with the same id, the later one wins.

### Replacing the labels (`saveLabels(labels)`)
Convert each `UlistLabel` to `LabelEntity(id, isPrivate, label)` and call `replaceLabels`: upsert the given rows, then delete every row whose id is not in the call. An empty call empties the table. The `count` of the model is ignored; the count shown to the user is the number of `ulist_label` rows of the label.

### Deleting entries (`deleteEntries(ids)`)
In one transaction, for each chunk of 500 numbers: delete the `ulist_label` rows, the `ulist` rows and the `vn` rows of the chunk. A number that is not in the list is ignored.

### The database models of the details (records)
The details cache stores records, not the JSON of the API. The 27 record classes, their types and their mappers are defined in [contracts](contracts.md#6-datasource-codec-models-and-repository-of-datavndetails). The chain of a write is `model -> record -> JSON text -> UTF-8 bytes -> gzip bytes -> VnDetailsBlobEntity`, and the chain of a read is its inverse. Only `VnDetailsDatabaseDataSource` knows these formats.

The layout hash of a section is computed from the serial descriptor of its root record:
```
describeSerialLayout(d) = d.serialName + "(" + join(",", for i in 0 until d.elementsCount:
                              d.getElementName(i) + ":" + describeSerialLayout(d.getElementDescriptor(i))) + ")"
layoutHash(section) = serialLayoutHash(rootDescriptor(section), 16)
                    = first 16 characters, lower case hexadecimal, of SHA-256(describeSerialLayout(rootDescriptor(section)) in UTF-8)
// describeSerialLayout and serialLayoutHash are generic and live in :core:common (contracts block 8)
rootDescriptor(Details)    = descriptor of VnDetailsRecord
rootDescriptor(Characters) = descriptor of List<VnCharacterRecord>
rootDescriptor(Releases)   = descriptor of List<VnReleaseRecord>
```
A record that gains, loses, renames or retypes a property changes the hash of every section that contains it. The rows written before the change are misses (the hash differs), are not reported, and are replaced by the next refresh.

### Writing a cached section (`refresh*`)
```
refreshDetails(id):
    details = fetchDetails(id) ?: return null                     // L2: remote DTO -> model; nothing stored, nothing deleted
    fetchedAt = local.writeDetails(id, details)
    return Cached(details, fetchedAt)

refreshCharacters(id):
    characters = characterPages(id).toList().flatMap { it.items }   // L2: remote DTO -> model; every page, in order
    fetchedAt = local.writeCharacters(id, characters)
    return Cached(characters, fetchedAt)
// refreshReleases is the same with releasePages and writeReleases
```
`writeDetails`, `writeCharacters` and `writeReleases` take `now = clock.instant()`, convert the model to a record, encode the JSON text, compress it, build the `VnDetailsBlobEntity` with `format = DETAILS_BLOB_FORMAT`, `layout_hash = layoutHash(section)` and `fetched_at = now.epochSecond`, then call `dao.store(blob, now.toEpochMilli(), DETAILS_CACHE_CEILING)` and return `Instant.ofEpochSecond(now.epochSecond)`. A VN with no characters stores the array `[]`: an empty section is a valid hit.

### Reading a cached section (`cached*`)
```
// VnDetailsDatabaseDataSource
read(id, section, decode):
    row = dao.blob(id.number, section.code) ?: return null
    if row.format != DETAILS_BLOB_FORMAT || row.layoutHash != layoutHash(section): return null   // stale, kept until the next refresh
    value = try { decode(VnDetailsBlobCodec.decode(row.body)) }       // text -> record -> model
            catch (IOException | IllegalArgumentException) { throw CorruptDetailsCacheException(id, section) }   // SerializationException is an IllegalArgumentException
    return Cached(value, Instant.ofEpochSecond(row.fetchedAt))

// VnDetailsRepository
cachedDetails(id) = cached(id, Details) { local.readDetails(id) }
cached(id, section, read):
    try { cached = read() ?: return null; local.touch(id); return cached }
    catch (CorruptDetailsCacheException e) { errorReporter.capture(e); local.discard(id, section); return null }
```
The second read after a corrupt row finds no row, so the failure is reported once.

### Evicting (`store`)
1. Write the blob and the access row of the VN with the time `now`.
2. `excess = accessCount() - ceiling`. When it is greater than 0, select the `excess` VNs other than the one just written, ordered by `last_accessed_at` ascending then `vn_id` ascending, and delete their blobs and their access rows.
3. A `touch` on a hit sets `last_accessed_at` to `clock.millis()`. A VN that is read often stays; a VN that is written counts as accessed.

### Building the database (`buildAppDatabase`)
```
Room.databaseBuilder<AppDatabase>(context, "vndba.db")
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(queryContext)
    .apply { if (isDebug) fallbackToDestructiveMigration(dropAllTables = true) }
    .build()
```
