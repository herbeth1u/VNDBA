# API pitfalls

Purpose: list every measured pitfall of the VNDB kana API, with its evidence and what the client must do.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). `Live` is a call on 2026-12-10, PC to API, on a test account with 527 list entries. `VNDB docs` is the official documentation, not re-checked by a call. Each row has a stable ID (`API-PIT-n`); rows are never renumbered.

## Data shape
| ID | Pitfall | Evidence | What the client must do |
|---|---|---|---|
| API-PIT-1 | `latin` can be an empty string instead of null, and `alttitle` is null for a Latin-script original. | Live: `latin` empty seen in the deserialiser view; `alttitle` null for 21 of 47 VNs | Treat a blank `latin` or `alttitle` as null. Romanized = `title`, original = `alttitle ?: title` (see [field sets](field-sets.md)) |
| API-PIT-2 | `sex` and `gender` of a character are arrays, with one element in the samples (`f`, `m`; `n` for sexless exists since 2024-07-06). | Live (characters of three VNs); VNDB docs (change log) | Decode them as lists, not as strings. An element can be `null` (`"gender":["m",null]`, `"sex":[null,"b"]`: the positions carry the meaning), so the type is `List<String?>`. Show the first element, the apparent value. At the spoiler level "Spoil me!", show the second one when it is there ([L9](../specs/L9/behaviour.md#the-page-of-a-character)) |
| API-PIT-3 | `released` has five states in one field: a full date, `YYYY-MM`, `YYYY`, the string `"TBA"`, and null. | Live: of 527 entries, 516 full dates, 6 `YYYY-MM`, 1 `YYYY`, 4 null | Decode it as a string or null. Store the canonical raw string; the sort key is computed in memory (`ARCH-DATA-13`). Never parse it as a date without handling the four other states |
| API-PIT-4 | `length_minutes` is missing for most entries, and the 1 to 5 category `length` is missing for others. | Live: of 527 entries, `length_minutes` missing for 321 (61 %), `length` missing for 148 (28 %), both present for 179, only the category for 200, only the minutes for 27 | Display `length_minutes ?: length`. Both can be absent: show nothing |
| API-PIT-5 | An image can be null, and an entry can have no thumbnail. | Live: 2 entries of 527 had `vn.image = null` | Make the cover nullable and show a placeholder |
| API-PIT-6 | The characters' images have no `thumbnail`, only `url`. | Live: `Field 'thumbnail' not found` | Use `image.url` for characters. Screenshots and VN covers do have `thumbnail` |
| API-PIT-7 | `vns[]` of a character lists every VN the character appears in, not only the filtered VN. | Live | Pick the entry whose id is the current VN to read `role` and `spoiler` |
| API-PIT-8 | A VN can have a vote of null, notes of null, and an empty `labels` array. | Live: 362 of 527 entries voted, 9 non-empty notes (at most 40 characters), 9 entries without any label | Every such field is nullable. An entry with no label is shown as "No label" |
| API-PIT-9 | Relation types beyond those seen are possible: the documentation says only "String, relation type". | Live: `seq`, `preq`, `set`, `char`, `side` seen on one VN | Decode `relation` as a string, typed by `RelationType` of `:data:vndetails`. The ten types of VNDB are in `RelationType.Known`, and an unknown one is kept and shown under "Other relations". Do not use a closed enum without a fallback |
| API-PIT-10 | Some description text is not markup: literal square brackets, an unclosed `[url=` in a character description, relative links such as `[url=/c200]`. | Live (300 VN descriptions, 100 character descriptions): 19 VN descriptions with literal brackets, 3 of 100 character descriptions with an unclosed `[url=`, 11 VN descriptions with relative links | The description parser never throws, applies an unclosed tag to the end of the text as VNDB does, keeps literal brackets and handles relative links. Specified in lot LP |

## Sorting and filtering
| ID | Pitfall | Evidence | What the client must do |
|---|---|---|---|
| API-PIT-11 | `sort=released` with `reverse: true` returns the `"TBA"` entries first. | Live: 25 of 25 results were `"TBA"` | The Newly released ranking filters `released <= today` (see [rankings and stats](rankings-and-stats.md)) |
| API-PIT-12 | Partial dates sort after complete dates of the same period, and a filter on a partial date matches the complete dates of the period. | VNDB docs. The behaviour of `released <= today` near today with partial dates was not isolated | Do not write date filters by intuition. Test any new date filter against the API |
| API-PIT-13 | `reverse: true` on `vote` puts the unvoted entries first, because NULL is the largest value. | Live: 100 NULLs on the first page. With `["label","=",7]` and `reverse: true`: 0 NULLs | The user's list is sorted locally, in memory, with unknown values last in both directions |
| API-PIT-14 | `/ulist` cannot be sorted by length, by status or by a priority. | Live: `Invalid 'sort' member` | Local sort, see [filters and sorting](filters-and-sorting.md) |
| API-PIT-15 | `vote`, `added` and `lastmod` are not filter fields on `/ulist`. | Live: `Invalid 'vote' filter: Unknown field` | Filter locally. There is no server filter for "changed since" |
| API-PIT-16 | The `length` filter accepts only `=` and `!=`, and `length_minutes` is not a filter. | Live: `>=` and `<=` give `Invalid operator` | The Search filter for length is a set of category values, not a range |
| API-PIT-17 | `sort=searchrank` works only when the query has a top-level `search` filter (or an `and` with at most one search). | Live: 400 otherwise | The sort type exists only with a `search` filter |
| API-PIT-18 | The ordering key of `sort=title` was not verified. | Live: the call returns 200 | Do not rely on the server title order. Sort locally |
| API-PIT-19 | `popularity` is deprecated: it is accepted, and it orders exactly like `votecount`. The field still returns a number. That number is `min(100, votecount / 150)`: 855 VNs read on 2026-12-29, 0 difference. | VNDB docs (deprecated 2023-07-11, "equivalent to the reverse of votecount"); Live: identical order on `/vn` and `/ulist` | Use `votecount`. The local "Popularity" sort is `votecount` |
| API-PIT-20 | Chinese is `zh-Hans` and `zh-Hant`, not `zh`. | Live | Use the two codes in language filters and in language display |
| API-PIT-21 | Filters with the flags `m` or `i` do not follow plain boolean algebra. | VNDB docs | Do not negate a filter by flipping its operator without checking the documentation of that filter |

## Counts, labels and the list
| ID | Pitfall | Evidence | What the client must do |
|---|---|---|---|
| API-PIT-22 | `count: true` on `/ulist` fails with `Missing "user" parameter and not authenticated`, with or without `user`. | Live: HTTP 400. On `/vn`, `count` works (for example 192 for `lang=en` and `rating>=80`, 105 ms) | Never use `count` on `/ulist`. Count rows locally, and use `GET /ulist_labels?fields=count` only for what the API owns |
| API-PIT-23 | The counts of `/ulist_labels` exceed the rows that `/ulist` returns by 1 or 2. | Live: Voted 364 against 362 rows, Finished 150 against 149, Wishlist-Medium 45 against 44. The documentation says entries whose VN was deleted from the database are not returned by `/ulist`. The label 0 counts the entries whose only label, if any, is 7: 9 rows with none and 13 with 7 only gave 22 | Compute the displayed label counts from the local rows (`ARCH-DATA-12`) |
| API-PIT-24 | `count` of a label appears only when `fields=count` is requested. | Live | Always send `fields=count` when counts are wanted |
| API-PIT-25 | Entries whose VN was deleted from the database are not returned by `/ulist`, although they are on the website. They look like entries removed by the user. | VNDB docs | The full read removes them locally. This is accepted (see [sync](sync.md)) |
| API-PIT-26 | Labels 0 ("No label") and 7 ("Voted") are virtual. Label 7 is always included, even when private. Ids 8 and 9 are not used. | Live (ids 0 to 7 and 10 to 62 seen); VNDB docs | Never offer labels 0 and 7 for editing. Predefined ids below 10 are the same for everyone |
| API-PIT-27 | Custom labels have ids of 10 and more, and these ids are per user. The test account had labels named Wishlist-High, Wishlist-Medium and Wishlist-Low with ids 10, 11 and 12. | Live | Never hard-code an id of 10 or more. A custom label is a label like any other: the app has no notion of priority (`ARCH-DATA-1`) |
| API-PIT-28 | Private labels are returned only when the request is authenticated with `listread`. Without `listread`, `/ulist` answers 200 with the public entries only, and the label 0 is absent. | VNDB docs; VNDB source code (without `listread`) | Read the labels with the token |

## The API surface
| ID | Pitfall | Evidence | What the client must do |
|---|---|---|---|
| API-PIT-29 | There is no anime data: no `anime` field, no sub-field, not under `relations` either. Only the filters `has_anime` and `anime_id` (an AniDB id) exist. | Live: `Field 'anime' not found` for three probes. VNDB docs: anime is filter-only | The Relations tab shows VN relations only. The External links block shows an AniDB link if VNDB provides one (`extlinks`) |
| API-PIT-30 | `/stats` returns global database counts, not statistics of the user's list. | Live: 103 bytes, 37 ms | The Statistics screen shows the seven counters (`vn`, `chars`, `producers`, `releases`, `staff`, `tags`, `traits`). Nothing is computed from the list |
| API-PIT-31 | `/schema` carries no sort and no filter information. | Live: 17 KB, with `api_fields`, enumerations and external links only | Keep sort and filter keys in the typed builder, written from the documentation and the measurements |
| API-PIT-32 | The API sends no cache header, no rate-limit header and no `Retry-After` (never seen, because no `429` occurred). | Live | The client throttles itself and keeps its own lifetimes, see [client rules](client-rules.md) |
| API-PIT-33 | The documentation says the token needed is `listread`; the token of the test account also carried `listwrite`. | Live: `/authinfo` returned both | The app reads the permissions from `/authinfo` and does not assume them |
| API-PIT-34 | A request can fail with `Too much data selected` when it nests entities of related entities. | Live: estimates of 124,100 and 335,400 fields | See [client rules](client-rules.md), `API-CLI-7` |
| API-PIT-35 | The API accepts a `PATCH` that adds a VN to the list even when the intent is only to remove a vote, accepts label ids that do not exist, and does not enforce that only one of Playing, Finished, Stalled and Dropped is set. | VNDB docs. Not run live | See [list editing](list-editing.md) |
| API-PIT-36 | The ids of the entries grow with creation, but there is no `added` sort on `/vn`. | Live: sort by `id` descending gives the newest | The Newly added ranking sorts by `id` descending |
| API-PIT-37 | A `released` filter with a value must match the type of the date: a full date string. The value `"today"` exists in the documentation. | VNDB docs. Live requests used an explicit date string | See [rankings and stats](rankings-and-stats.md) for the open point |
| API-PIT-38 | `lastmod` does not change when a label is added to a VN from its page on the website, nor when a label is deleted. | VNDB source code | The full read corrects the labels |
| API-PIT-39 | The filter `id` of `/ulist` refuses `v0` with a 400. | Live | The first page of a read by id has no filter |

## Open points
- Whether `Retry-After` is sent on a `429`: not observed.
- Relation types other than the five seen: not verified.
- The behaviour of date filters with partial dates close to today: not isolated.
