# Rankings and statistics

Purpose: give the exact requests of the four rankings and of the statistics screen, the rule that keeps "TBA" out of "Newly released", and the cache rules.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). `Live` is a call on 2026-12-10, PC to API. The product description is in [scope](../product/scope.md); the screens are specified at lots L12 and L13.

## Rules
| ID | Rule | Status |
|---|---|---|
| API-RNK-1 | There are four rankings: Top, Most voted, Newly added, Newly released. Each is a `POST /vn` with 25 results per page and paging with `more`. | Decided |
| API-RNK-2 | Every ranking uses the `RANK_CARD` field set of [field sets](field-sets.md). | Decided |
| API-RNK-3 | Newly released sorts by `released` descending and filters `released <= today`. Without the filter, the first page is all "TBA". | Decided; Measured |
| API-RNK-4 | Top has no minimum vote count. "Popular" and "Most voted" are one ranking, sorted by `votecount`. | Decided; Measured |
| API-RNK-5 | An "Upcoming" ranking is not retained. | Decided |
| API-RNK-6 | A ranking page and the statistics are cached for 72 hours, with a targeted pull-to-refresh on each screen. | Decided |
| API-RNK-7 | `/stats` supplies seven global counters. Nothing about the user's list is computed from it, and the Statistics screen does not compute list statistics. | Decided |

## Request bodies
`<RANK_CARD>` is the field set `id,title,alttitle,olang,image.thumbnail,image.sexual,image.violence,released,rating,votecount,length_minutes,length`. `N` is the page number, starting at 1. All four requests are `POST /vn` and need no token.

| Ranking | Body |
|---|---|
| Top | `{"filters":[],"fields":"<RANK_CARD>","sort":"rating","reverse":true,"results":25,"page":N}` |
| Most voted | `{"filters":[],"fields":"<RANK_CARD>","sort":"votecount","reverse":true,"results":25,"page":N}` |
| Newly added | `{"filters":[],"fields":"<RANK_CARD>","sort":"id","reverse":true,"results":25,"page":N}` |
| Newly released | `{"filters":["released","<=","<today>"],"fields":"<RANK_CARD>","sort":"released","reverse":true,"results":25,"page":N}` |

`<today>` is a date written `yyyy-MM-dd`. The next page exists while the response has `"more": true`.

## Evidence per ranking (Live)
| Ranking | What was observed |
|---|---|
| Top | The top of the list has ratings from 90.7 down to 86.7, with 1.3 thousand to 2.8 thousand votes each. `["votecount",">=",50]` and `["votecount",">=",100]` return the identical 25 rows, because `rating` is already a Bayesian (vote-weighted) score. `>= 500` changes only the tail. No minimum vote count is needed |
| Most voted | The first VN has 24,923 votes. `sort=popularity` gives the identical order, which is why "Popular" and "Most voted" are merged |
| Newly added | The newest ids come first. `/vn` has no `added` sort, and ids grow with creation |
| Newly released | The first result is released today. Without the filter, `sort=released` with `reverse: true` returned 25 of 25 results with `"TBA"`. `released <= today` already removes `"TBA"`: adding `["released","!=","TBA"]` changes nothing |
| Upcoming (not retained) | `["released",">","<today>"]` sorted by `released` ascending worked (2026-12-11 to 2026-12-24 on the day of the test) |
Each ranking page was 6.2 to 6.9 KB (Top 6.9, Most voted 6.8, Newly added 6.8, Newly released 6.2, Upcoming 6.7), and took 92 to 152 ms (Top: median 105 ms over 6 runs, one outlier at 297 ms).

## Why the rule `released <= today`
- The `released` field also holds `"TBA"` for unspecified future dates, and the API sorts `"TBA"` as the largest value (see [pitfalls](pitfalls.md), `API-PIT-11`). A descending sort therefore starts with "TBA" entries.
- The project owner validated the rule after the measurement. The filter also excludes entries with a future date: the ranking shows what has already been released.
- Partial dates (`YYYY`, `YYYY-MM`) sort after complete dates of the same period, so how they behave near today was not isolated.

## Cache
| What | Lifetime | Notes |
|---|---|---|
| A ranking page | 72 hours | Owned by `:data:vncards`, which also serves Search (the module was named `:data:rankings` before lot L2) |
| `/stats` | 72 hours | Owned by `:data:stats` |
- Pull-to-refresh on a ranking or on the statistics forces the refresh of that screen's own data (`API-CLI-10`).
- Offline, the cached copy is shown and the last ranking page stays available (see [data layer](../architecture/data-layer.md)).
- A "Newly released" page can therefore be up to 72 hours old, and the date used in its filter is the date of the request that filled the cache. This follows from the 72-hour decision.

## Statistics (`GET /stats`)
- No token. Response, measured: `{"chars":175330,"producers":31391,"releases":163612,"staff":56334,"tags":3020,"traits":3337,"vn":68878}`, 103 bytes, median 37 ms.
- The seven counters are `vn`, `chars`, `producers`, `releases`, `staff`, `tags` and `traits`.
- They are global counts of the VNDB database, not statistics of the user's list.

### User play-time statistics (specified for 5.0.0)
Status: Decided (project owner, pull request review): the statistics screen of 5.0.0 includes the user's play-time statistics. Request details are Measured; the display is Open.
- Request: `GET /user?q=<id or name>&fields=lengthvotes,lengthvotes_sum`, measured to work (73 bytes). It returns the play-time votes of a user.
- It needs the user id or name: both come from `/authinfo`. Without a login there is nothing to show, so the block is hidden (see [navigation and screens](../product/navigation-and-screens.md)).
- It is cached with the statistics (72 hours) and refreshed by the same pull-to-refresh (`API-CLI-10`).
- Open: the exact fields of the response and their meaning (count of votes, total length, units), what the screen shows, and whether the data is read live or from the local list. To specify in lot L13.

## Open points
- Whether the client computes `<today>` itself or sends the value `"today"` that the documentation accepts in filters: the measured requests used an explicit date. The time zone that the server uses for `"today"` is not documented and was not tested. To verify in lot L12.
- What a ranking caches (every loaded page, or only the last one) and the cache key per ranking and page: lot L12.
- The Rankings screen, the Statistics screen (global counters and user play-time statistics) and the Explore previews: lots L12, L13 and L14.
- The behaviour of the date filter with partial dates near today: not isolated.
