# Filters and sorting

Purpose: define the filter syntax, the requirements of the typed filter builder, the sort keys of each endpoint, what is not filterable or sortable, and the nine local sort orders of My VN list.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). `Live` means a call on 2026-12-10, PC to API.

## Rules
| ID | Rule | Status |
|---|---|---|
| API-FLT-1 | Filters are built by a typed builder written by hand, in `:support:vndbclient` (lot L2, [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)), so that every `:data` module uses the same one. A filter is never assembled by string concatenation: the builder produces a JSON array through the JSON serialiser. | Measured (the limits below); Recommended (the builder) |
| API-FLT-2 | The builder makes a combination that the API rejects impossible to express, or fails at construction. The combinations are listed in "Typed builder requirements". | Recommended |
| API-FLT-3 | The server sorts only for Search (`searchrank`), the rankings, the Releases tab and the synchronisation. Sorting and filtering of My VN list are local (`PROD-1`, [data layer](../architecture/data-layer.md)). | Recommended |
| API-FLT-4 | A request never has more than 1000 predicates in its filter, and an `or` of identifiers never more than 100. | VNDB docs |
| API-FLT-5 | The app sends the JSON form of filters. The compact string form that the website uses is accepted by the API and is not used. | Recommended |

## Syntax (VNDB docs)
- A simple predicate is a three-element array: `["id", "=", "v17"]`. Name, operator, value. Every filter accepts `=` and `!=`. A filter with ordering also accepts `>=`, `>`, `<=` and `<`.
- Predicates combine with `["and", p1, p2, ...]` and `["or", p1, p2, ...]`, with two or more operands.
- A filter can take another filter as its value, to match related entries: `["release", "=", ["and", ["released", ">=", "2020-01-01"], ["producer", "=", ["id", "=", "p30"]]]]`. Measured: `["vn", "=", ["id", "=", "<vid>"]]` selects the characters or releases of a VN on `/character` and `/release`, and `["developer", "=", ["id", "=", "<pid>"]]` or `["staff", "=", ["id", "=", "<sid>"]]` selects the works of a producer or a staff member on `/vn`.
- Filter flags in the documentation: `o` (ordering operators allowed), `n` (accepts `null`), `m` (an entry can match several values, for example a VN available in English and in Japanese), `i` (negating the filter is not always the same as inverting the selection: the filter often implies that the information is known). Be careful with boolean algebra on `m` and `i` filters: `["or", ["minage","=",0], ["minage","!=",0]]` does not match all releases, only those whose `minage` is known.
- The value `null` is accepted only by filters with the `n` flag (for example `released`).
- Tag filters (`tag` and `dtag`) take a plain tag id, or a three-element array `[tag id, maximum spoiler level (0, 1 or 2), minimum tag level (0 to 3)]`. `["tag","=","g505"]` is `["tag","=",["g505",0,0]]`. `tag` also matches parent tags, `dtag` only the tags applied directly.
- Release dates: `"2022"` sorts after `"2022-12"`, which sorts after `"2022-12-31"`. `["released","<","2022-01"]` also matches the complete dates of January 2022, and `["released","=","2022"]` matches only items whose date is exactly `"2022"`. The values `"unknown"` and `"today"` are accepted.

## Filters verified on `/vn` (Live, HTTP 200)
| Filter | Example | Note |
|---|---|---|
| `search` | `["search","=","clannad"]` | Matches titles, aliases and release titles. A Japanese query works |
| `id` | `["id","=","v4"]` | |
| `lang`, `olang` | `["lang","=","en"]`, `["olang","=","ko"]` | Chinese is `zh-Hans` or `zh-Hant`, not `zh` |
| `platform` | `["platform","=","and"]` | |
| `tag` | `["tag","=","g505"]`, `["tag","=",["g505",0,1.0]]` | |
| `length` | `["length","=",3]` | Category 1 (very short) to 5 (very long). Only `=` and `!=` |
| `released` | `["released",">=","2020-01-01"]` | With `and` |
| `rating` | `["rating",">=",80]` | Integer 10 to 100 |
| `votecount` | `["votecount",">=",100]` | |
| `devstatus` | `["devstatus","=",0]` | |
| `has_anime` | `["has_anime","=",1]` | True for v4. Only a boolean is available |
| `anime_id` | `["anime_id","=",1]` | AniDB id. A filter only |
| `developer`, `staff`, `release`, `character` | nested filters | |
| `and` of five terms | | Works |

## Filters verified on `/ulist` (Live)
| Spec filter | Body `filters` | Result |
|---|---|---|
| One status | `["label","=",1]` (Playing), 2 Finished, 3 Stalled, 4 Dropped | OK |
| Wishlist | `["label","=",5]` | OK |
| Blacklist | `["label","=",6]`, hide: `["label","!=",6]` | OK |
| Voted | `["label","=",7]` | OK |
| No label | `["label","=",0]` | OK, 22 entries on the test account |
| Combination | `["or",["label","=",1],["label","=",2]]`, `["and",["label","=",2],["label","!=",6]]` | OK |
| Title search | `["search","=","clannad"]` (a VN-level filter) | OK, 3 rows |
| VN-level filters | `["lang","=","en"]`, `["rating",">=",80]`, `["length","=",3]` | OK |
| Entries after an id | `["id",">","v123"]` | OK. `v0` is refused with a 400 |
| Vote range, has a vote | `["vote",">=",80]`, `["vote","=",null]` | Error `Invalid 'vote' filter: Unknown field`. Use label 7 for "has a vote", or filter locally |
| Entries changed since a time | `["lastmod",">",T]` | Error: unknown field. The same for `added` |

## Sort keys per endpoint
| Endpoint | Accepted keys (VNDB docs) | Notes |
|---|---|---|
| `/vn` | `id`, `title`, `released`, `rating`, `votecount`, `searchrank` | `popularity` is deprecated and still accepted |
| `/ulist` | `id`, `title`, `released`, `rating`, `votecount`, `voted`, `vote`, `added`, `lastmod`, `started`, `finished`, `searchrank` | Live results below |
| `/release` | `id`, `title`, `released`, `searchrank` | |
| `/character` | `id`, `name`, `searchrank` | |
| `/producer`, `/tag`, `/trait`, `/quote` | see the VNDB docs | To specify in lots L17 (`/quote`), L18 (`/producer`) and L19 (`/tag`, `/trait`) |
| `/staff` | see the VNDB docs | To specify in lot L18, with the page of a person |

`/ulist` sorts, Live:
| Key | Result |
|---|---|
| `id` | 200 |
| `title` | 200, but the ordering key was not verified |
| `released` | Monotonic. Entries with an unknown date come first ascending and last descending. In `/vn` the string `"TBA"` sorts as the largest value |
| `popularity` | Accepted, same order as `votecount` |
| `votecount`, `rating` | Monotonic |
| `vote` | Monotonic, but NULL votes are the largest: `reverse: true` returns the unvoted entries first (100 NULLs on the first page). With `["label","=",7]` and `reverse: true`, 0 NULLs |
| `voted`, `added`, `lastmod` | Monotonic. `started` and `finished` were null for every entry of the test account, so they were not checked |
| `length`, `length_minutes`, a status, a priority | Error `Invalid 'sort' member` |
| `searchrank` | Only with a top-level `search` filter (or an `and` with at most one search). Error 400 otherwise |

## What is not filterable and not sortable
| Not possible | Where | What to do |
|---|---|---|
| Filter on `vote`, `added`, `lastmod` | `/ulist` | Filter locally, or use label 7 for "voted" |
| Filter on `length_minutes` | `/vn` | Only the category `length` is a filter, and only with `=` and `!=` |
| A `lastmod` filter | `/ulist` | Incremental synchronisation sorts by `lastmod` and stops, see [sync](sync.md) |
| Sort on length, status, priority | `/ulist` | Local sort |
| A sort key listed in `/schema` | all | `/schema` carries no sort and no filter information: the keys come from the documentation text |
| Anime data | `/vn` | No `anime` field exists. Only the filters `has_anime` and `anime_id` |

## Typed builder requirements
Status: Recommended, derived from the measured limits.
1. One type per filter name, with its allowed operators: ordering operators only where the flag `o` is documented. `length` accepts only `=` and `!=`.
2. One value type per filter: a VN id is a `VnId` and is written as the `v<number>` string; dates are a dedicated type that writes `YYYY-MM-DD`, `YYYY-MM`, `YYYY`, `"today"` or `"unknown"`; `null` exists only for the `n` filters.
3. `and` and `or` take at least two operands. The builder counts predicates and fails above 1000, and fails above 100 identifiers in one `or` of ids.
4. A `/ulist` filter type does not offer `vote`, `added` or `lastmod`.
5. A sort type per endpoint with only the keys of the table above. `searchrank` exists only on a query that has a `search` filter.
6. The label filter on `/ulist` takes a label id (integer). Custom label ids are per user, so a custom label is chosen by its id from the synchronised labels, not by a constant.
7. The builder is covered by unit tests that compare the produced JSON with expected JSON documents (see [fixtures and tests](fixtures-and-tests.md)).

## The nine local sort orders of My VN list
Status: Decided ([ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md), lot L3). Room reads the list with one fixed query, and the sort and the filters are Kotlin functions on that list, in memory, ascending or descending, see [data layer](../architecture/data-layer.md) (`ARCH-DATA-8`). Ties are broken by `id` ascending, except those of the status, which are broken by the last change first (`lastmod` descending, in both directions), then by `id` ascending (ADR 0033). A null key is last in both directions.

| Sort | Source value | Notes |
|---|---|---|
| Id | The number of the VN id | Sort on the number: `v97` is after `v4`. No tie exists |
| Title (romanised) | `title`, normalised | The server never sorts the user's list by title |
| Title (original) | `alttitle`, otherwise `title`, normalised | Which of the two title sorts a screen uses depends on the "Language of titles" preference |
| Release date | `released`, as a sort key computed in memory (`ARCH-DATA-13`) | Ascending: the dated entries, a partial date after the complete dates of its period, then `TBA`, then the entries without a date. Descending: `TBA`, then the dated entries from the newest, then the entries without a date |
| Length | A band from 1 to 5, then the known minutes | The band comes from `length_minutes` when known, so above 0 (below 120 minutes: 1; 120 to 599: 2; 600 to 1799: 3; 1800 to 2999: 4; 3000 and above: 5), otherwise from the category `length`. Within a band, the entries with known minutes come before the others, whatever the direction. An entry with no band is last. The thresholds are project constants: the documents of VNDB give no hour ranges |
| Popularity | `votecount` | `popularity` is deprecated and orders like `votecount` |
| Rating | `rating` | |
| Status | The lowest label id among Playing, Finished, Stalled, Dropped | No server sort exists. An entry with none of the four labels is last. When an entry has more than one of the four labels, the lowest id counts. |
| Vote | `vote` | Unvoted entries are last in both directions, unlike the server, which puts them first when reversed |

Strings are compared by the UTF-16 code units of a normalised key (the text without the combining marks `U+0300` to `U+036F`, in lower case with `Locale.ROOT`), never with a `Collator`, so that the order does not depend on the locale of the device.

The default sort of My VN list is the status, ascending: Playing first. Changing the sort keeps the direction.

### Filters of the panel
The groups are Status (Playing, Finished, Stalled, Dropped), Wishlist (Wishlist, Blacklist), Vote (the chips 1 to 10, Any vote, No vote) and the custom labels. The groups combine with AND. Inside Vote and inside the custom labels the values combine with OR. Status and Wishlist hold one value at a time. The chip of a vote selects the raw votes with the same first number: 8 is 80 to 89, and 10 is 100 only. The text filter is separate: it matches `title` and `alttitle`, in memory, and does not use FTS5. See [navigation and screens](../product/navigation-and-screens.md).

## Open points
- The ordering key of `sort=title` on the server: not verified, not needed (the list is sorted locally).
- The behaviour of `released <= today` with partial dates near today was not isolated.
- Whether the `normalized_filters` member of the API is useful to check a built filter in a contract test: not verified.
