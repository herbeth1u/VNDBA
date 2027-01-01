# Field sets

Purpose: list the field sets each screen asks for, with the measured payload sizes, and state the title rule.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). All sizes are uncompressed JSON, measured on 2026-12-10, PC to API. Times are medians of 6 warm runs unless marked "1x" (a single run).

## Rules
| ID | Rule | Status |
|---|---|---|
| API-FLD-1 | Field sets are centralised: each set is one constant of the `:data` module that makes the query, next to its DTO, `internal` in the package `remote`. A screen never builds a `fields` string by hand. Lot L2 has no shared constant: no set is shared by two `:data` modules (see [modules](../architecture/modules.md), `ARCH-MOD-6`, and [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)). | Decided |
| API-FLD-2 | One DTO per field set. DTOs are lenient: unknown keys are ignored and every field that can be absent is nullable with a default. | Decided (lenient serialisation); Recommended (one DTO per set) |
| API-FLD-3 | The title rule: the romanized title is `title`, the original title is `alttitle ?: title`. A blank `alttitle` or `latin` is treated as null. | Measured |
| API-FLD-4 | The length shown is `length_minutes ?: length`: the minutes when present and above 0, otherwise the 1 to 5 category. | Recommended |
| API-FLD-5 | A query never selects `vns` or `tags` of related entities (see [client rules](client-rules.md), `API-CLI-7`). | Measured |
| API-FLD-6 | The image fields `sexual` and `violence` are selected with every image, because the blur of an image needs them (PREF-4, see [preferences](../product/preferences.md)). | Decided (ADR 0031) |
| API-FLD-7 | `popularity` is not selected by the list sets and rankings: it is deprecated and orders like `votecount`. The details summary does not select it either ([ADR 0036](../decisions/0036-details-page-gallery-and-shared-components.md)). | Measured |

## Notation
The sets below are written as the dotted names that the measurements used, separated by commas. The API accepts the equivalent brace form (`image{url,dims}`).

## The title rule
Measured on 47 VNs in 12 original languages (ja 14, en 6, ko 5, zh-Hans 4, zh-Hant 4, ru 3, de 2, es 2, fr 2, th 2, vi 2, uk 1): 0 violations.
- `titles[]` has exactly one entry with `main = true`, and its `lang` equals `olang` (47 of 47).
- Romanized title = the API `title`. It equals `main.latin ?: main.title` (0 violations).
- Original title = `alttitle ?: title`. `alttitle` equals `main.title` when `main.latin` exists, and is null otherwise (0 violations). `alttitle` was null for 21 of 47 VNs: the Latin-script originals.
- No failure case: every non-Latin original (ja, ko, zh, ru, th) had a `latin` form. If a future entry has a non-Latin `title` and no `latin`, romanized and original are the same string.
- Other official titles live in `titles[]` (30 of 47 VNs had an extra non-main English title). The two-way preference does not need them.
- A `latin` value can be an empty string in the deserialiser view: treat it as null.
- Which of the two titles is shown is the "Language of titles" preference, see [preferences](../product/preferences.md).

## My VN list (`POST /ulist`)
### `LIST_CARD`: the card set of the synchronisation
```
id,added,lastmod,voted,vote,labels.id,labels.label,notes,
vn.title,vn.alttitle,vn.titles.lang,vn.titles.title,vn.titles.latin,vn.titles.official,vn.titles.main,
vn.olang,vn.image.thumbnail,vn.image.sexual,vn.image.violence,vn.image.dims,
vn.released,vn.length,vn.length_minutes,vn.length_votes,vn.rating,vn.votecount
```
(One line in the request: no line break, no space.)
- The top-level `id` of an entry is the VN id. The measurement also selected `vn.id`, which is not needed; the sizes below include it.
- Request body of a page: `{"fields": "<LIST_CARD>", "results": 100, "page": N, "sort": "id"}`. The `user` member is optional when authenticated.
- Measured: 61.1 KB per page, median 89 ms (86 to 95 ms), first page 252 ms. The full list of 527 entries is 6 pages, 331 KB, 780 ms in total.

### Other `/ulist` sets
| Set | Fields | Measured |
|---|---|---|
| `LIST_REDUCED` | `id,lastmod,vote,labels.id,vn.title,vn.alttitle,vn.image.thumbnail,vn.image.sexual,vn.image.violence,vn.released,vn.length_minutes,vn.rating` | 30 KB per page, 508 ms for the 6 pages, 160 KB in total. Not used: the card set is the decided one |

### Labels (`GET /ulist_labels?fields=count`)
- Returns `{"labels": [{"id", "private", "label", "count"}]}`. `count` is returned only when `fields=count` is requested.
- Measured: 3.2 KB, median 41 ms, about 60 labels on the test account (ids 0 to 7 and 10 to 62; ids 8 and 9 are absent).
- The counts are not shown as returned: see [pitfalls](pitfalls.md) (they exceed the rows by 1 or 2).

## Search and rankings (`POST /vn`)
### `RANK_CARD`: the card set of Search and of the four rankings
```
id,title,alttitle,olang,image.thumbnail,image.sexual,image.violence,released,rating,votecount,length_minutes,length
```
| Call | Request | Measured |
|---|---|---|
| Search | `{"filters":["search","=",q],"fields":"<RANK_CARD>","sort":"searchrank","results":20}` | 2.3 KB, median 81 ms (first call 430 ms), 9 matches for the test query, best match first. A Japanese query works |
| A ranking page | 25 results, see [rankings and stats](rankings-and-stats.md) | 6.2 to 6.9 KB, 92 to 152 ms (top ranking median 105 ms) |
Search filters beyond `search` are to specify in lot L11. The vote and the labels of a result are composed in memory with `:data:vnlist`, not requested. The card of a visual novel without a label, or outside the list, is shown as usual: no chip and no text says so.

## VN details (`POST /vn`, filter `["id","=","<vid>"]`, one call)
Six sets of `:data:vndetails`, measured separately and then all together. Three VNs: v4 (in the test list, 130 tags, 30 characters, 68 releases), v97 (the most voted) and v71586 (almost empty, 0 votes).

| Set | Fields | v4 KB, ms | v97 KB, ms | v71586 KB, ms |
|---|---|---|---|---|
| `VN_SUMMARY` | `title,alttitle,titles.lang,titles.title,titles.latin,titles.official,titles.main,olang,aliases,description,image.id,image.url,image.thumbnail,image.dims,image.thumbnail_dims,image.sexual,image.violence,image.votecount,released,languages,platforms,devstatus,length,length_minutes,length_votes,rating,votecount,average,popularity,developers.id,developers.name,developers.original,developers.type` | 2.3, 229 (cold) | 2.9, 75 | 0.6, 76 |
| `VN_TAGS` | `tags.id,tags.name,tags.rating,tags.spoiler,tags.lie,tags.category` | 13.8, 77 (130 tags) | 13.5, 75 (128) | 0.1, 79 |
| `VN_SCREENSHOTS` | `screenshots.id,screenshots.url,screenshots.thumbnail,screenshots.dims,screenshots.thumbnail_dims,screenshots.sexual,screenshots.violence,screenshots.votecount,screenshots.release.id,screenshots.release.title` | 2.4, 79 (10) | 2.6, 76 (10) | 0.1, 84 |
| `VN_STAFF` | `staff.id,staff.aid,staff.eid,staff.name,staff.original,staff.role,staff.note,va.note,va.character.id,va.character.name,va.character.original,va.character.image.url,va.character.image.sexual,va.character.image.violence,va.staff.id,va.staff.aid,va.staff.name,va.staff.original` | 23.8, 247 (168 staff, 23 va) | 9.7, 92 (71, 7) | 0.1, 84 |
| `VN_RELATIONS` | `relations.id,relations.title,relations.alttitle,relations.relation,relations.relation_official,relations.released,relations.rating,relations.olang,relations.devstatus,relations.image.thumbnail,relations.image.sexual,relations.image.violence,relations.length,relations.length_minutes` | 5.1, 76 (19) | 0.9, 76 (3) | 0.1, 75 |
| `VN_LINKS` | `extlinks.url,extlinks.label,extlinks.name,extlinks.id,editions.eid,editions.lang,editions.name,editions.official` | 2.2, 74 (16 links, 6 editions) | 2.0, 74 (12, 8) | 0.1, 74 |
| All six in one call | the six sets joined with commas | 49.5 KB, median 89 ms (max 94) | 31.4 KB, 89 ms | 0.7 KB, 79 ms |

- The sizes of `VN_RELATIONS` were measured without the two lengths, which lot L9 adds for the cards. A request for the lengths of the relations of v4 alone is 2.1 KB, 144 ms (1x). Each one can be null.
- One call returns everything the five tabs Summary, Tags, Relations, Staff and the screenshots carousel need. The Characters and Releases tabs have their own endpoints below.
- The summary set was measured with `popularity` (deprecated). The `/vn` field `popularity` still returns a number.
- Characters of the VN have `image.url` but no `image.thumbnail` (`Field 'thumbnail' not found`).
- Relations: each relation is a VN-like object. `relation` was `seq`, `preq`, `set`, `char` or `side` on v4; the documentation does not list the values, and the ten types of VNDB are in `RelationType.Known` ([pitfalls](pitfalls.md), `API-PIT-9`). `relation_official` is a boolean (2 true and 17 false on v4). The Relations tab shows VN relations only (no anime, see [pitfalls](pitfalls.md)).
- Tags: `category` is `cont`, `ero` or `tech`. `spoiler` is 0, 1 or 2 and `lie` is a flag. The Genres and Popular rules are in [navigation and screens](../product/navigation-and-screens.md). A tag carries only directly applied tags: parents are not included.
- Staff and voice actors come inline from `/vn`. The pages of a producer and of a person are lot L18. Their requests (`POST /producer` 1.9 KB 232 ms cold, `POST /staff` 1.1 KB 78 ms, works of a developer 28 results 3.9 KB, works of a staff member 43 results 6.3 KB) were measured.

## Characters (`POST /character`, filter `["vn","=",["id","=","<vid>"]]`)
```
id,name,original,aliases,description,image.url,image.dims,image.sexual,image.violence,sex,gender,age,birthday,blood_type,height,weight,bust,waist,hips,cup,traits.id,traits.name,traits.group_id,traits.group_name,traits.spoiler,traits.lie,traits.sexual,vns.id,vns.role,vns.spoiler,vns.release.id
```
- Set `CHARACTER_DETAILS` of `:data:character`. `traits.sexual` comes with lot L9: the sizes below were measured without it.
- Request: `"results": 100`, `"page": N`, paging with `more`.
- Measured: v4 30 characters, 134.5 KB, median 156 ms (151 to 301 ms), about 4.5 KB per character; v97 9 characters, 36.5 KB; v71586 none.
- `role` is `main`, `primary`, `side` or `appears`. `traits[]` has `spoiler` 0 to 2 and `lie`. `vns[]` lists all the VNs the character appears in, not only the filtered one: pick the entry whose id is the current VN for the role and spoiler level. `sex` and `gender` are arrays (see [pitfalls](pitfalls.md)).

## Releases (`POST /release`, filter `["vn","=",["id","=","<vid>"]]`)
```
id,title,alttitle,languages.lang,languages.title,languages.latin,languages.mtl,languages.main,platforms,media.medium,media.qty,released,minage,patch,freeware,uncensored,official,has_ero,voiced,resolution,engine,gtin,catalog,notes,vns.id,vns.rtype,producers.id,producers.name,producers.original,producers.developer,producers.publisher,extlinks.url,extlinks.label,extlinks.name,extlinks.id,images.id,images.url,images.dims,images.thumbnail,images.thumbnail_dims,images.sexual,images.violence,images.votecount,images.type,images.photo,images.vn,images.languages
```
- Set `RELEASE_DETAILS` of `:data:release`. The `images` come with lot L9, for the tab Covers and the page of a release: the sizes below were measured without them. The images of every release of one visual novel, asked alone, are 6 to 44 KB, 76 to 244 ms (8 visual novels, 1x).
- Request: `"sort": "released"`, `"results": 100`, `"page": N`.
- Measured: v4 68 releases, 67.1 KB, 88 to 98 ms (median 91 ms); v97 54 releases, 51 KB; v71586 1 release, 0.7 KB.

## The page of a character and the page of a release
Each page makes two requests at the same time: one for the entity, and one on `POST /vn` for its visual novels, as their cards show them. The voices of a character come with the second one, because `/character` has no field for them.

| Request | Module | Filter | Set |
|---|---|---|---|
| `POST /character`, 1 result | `:data:character` | `["id","=","c<n>"]` | `CHARACTER_DETAILS` |
| `POST /release`, 1 result | `:data:release` | `["id","=","r<n>"]` | `RELEASE_DETAILS` |
| `POST /vn`, the visual novels of a character | `:data:vndetails` | `["character","=",["id","=","c<n>"]]` | `LINKED_VN_VOICES` |
| `POST /vn`, the visual novels of a release | `:data:vndetails` | `["release","=",["id","=","r<n>"]]` | `LINKED_VN` |

`LINKED_VN`, the fields of a card:
```
title,alttitle,released,length,length_minutes,image.id,image.url,image.dims,image.thumbnail,image.thumbnail_dims,image.sexual,image.violence,image.votecount
```
`LINKED_VN_VOICES`, the same with the voices:
```
title,alttitle,released,length,length_minutes,image.id,image.url,image.dims,image.thumbnail,image.thumbnail_dims,image.sexual,image.violence,image.votecount,va.note,va.character.id,va.staff.name,va.staff.original
```
- The two requests on `/vn` have `"sort": "released"`, `"results": 100`, `"page": N`.
- `va` lists every voice of the visual novel: keep the entries whose character is the one of the page.
- Measured (1x): the visual novels of r711, 271 B, 178 ms; those of c190 with `va`, 5.3 KB, 147 ms. An unknown identifier gives an empty list.

## Call matrix
Offline column: what the app does without a network. The lifetimes are Decided (see [client rules](client-rules.md)).

| Screen | Call | Size | Median | Pagination | Lifetime | Offline |
|---|---|---|---|---|---|---|
| Login | `GET /authinfo` | 0.1 KB | 37 ms | no | On login. A `401` during a session calls nothing: it marks the session as expired ([ADR 0025](../decisions/0025-session-token-storage-and-logout.md)). Each synchronisation calls it to refresh the permissions ([ADR 0027](../decisions/0027-list-synchronisation-by-a-full-read.md)) | Trust the stored token |
| Labels | `GET /ulist_labels?fields=count` | 3.2 KB | 41 ms | no | Each synchronisation | Local copy |
| My VN list, incremental | `POST /ulist`, `LIST_CARD`, sort `lastmod` descending | about 61 KB | 89 ms | usually 1 page | See [sync](sync.md) | Local database |
| My VN list, full read | `POST /ulist`, `LIST_CARD`, sort `id`, filter `id` greater than the last one | 339 KB | 1,331 ms for the 6 pages (one run) | 6 requests | See [sync](sync.md) | Skipped |
| VN details | `POST /vn`, the six sets | 49.5 KB (v4), 31.4 KB (v97), 0.7 KB (sparse) | 89 ms | no | 24 hours | Cached copy, otherwise "not available offline" |
| Characters tab | `POST /character` | 134.5 KB for 30 | 156 ms | `page` and `more` | 24 hours | Cached copy |
| Releases and Covers tabs | `POST /release` | 67.1 KB for 68, without the images | 91 ms | `page` and `more` | 72 hours | Cached copy |
| Page of a character | `POST /character`, and `POST /vn` with `LINKED_VN_VOICES` | 5.3 KB for the visual novels of c190 | 147 ms (1x) | `/vn`: `page` and `more` | 24 hours | Cached copy, otherwise the one of the visual novel that opened it |
| Page of a release | `POST /release`, and `POST /vn` with `LINKED_VN` | 271 B for the visual novels of r711 | 178 ms (1x) | `/vn`: `page` and `more` | 72 hours | The same |
| Screenshots | No call: `screenshots[]` of the details call, images from `t.vndb.org` | thumbnail 8 KB, full 361 KB | HEAD 35 ms | - | HTTP cache | Cached images only |
| Search | `POST /vn`, `RANK_CARD`, sort `searchrank` | 2.3 KB | 81 ms | `page` and `more` | Session only | Unavailable (the local list can still be filtered) |
| Search with filters | the same with `and` of the filters | 2 to 7 KB | 80 to 125 ms (1x) | the same | Session only | Unavailable |
| Rankings | `POST /vn`, `RANK_CARD`, 25 results | 6.2 to 6.9 KB | 92 to 152 ms | `page` and `more` | 72 hours | Last cached page |
| Statistics | `GET /stats` | 0.1 KB | 37 ms | no | 72 hours | Cached copy |

## Recommendations set (optional, lot L15)
`id,tags.id,tags.rating,tags.spoiler,tags.lie` for up to 100 VNs per request (an `or` of ids): 292 KB per 100 VNs (54 tags per VN on average, 195 at most), 294 ms (1x). 6 requests and about 1.5 MB for 527 VNs. This is only a measurement for a cut candidate; nothing is decided.

## Open points
- Search filters and their request members: lot L11.
