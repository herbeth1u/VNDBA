# Scope of 5.0.0

Purpose: list every feature of 5.0.0 with its specification status, and the explicit non-goals.
Status: draft for 5.0.0, last reviewed 2026-12-14

Status vocabulary for this table: `Specified` (product rules written in this repository), `To specify at lot Lx` (the screen or rule is decided in principle but not specified), `Optional / cut candidate` (may be dropped).

## Features
| Feature | Content | Status |
|---|---|---|
| My VN list | The user's list as cards, local filter field, "Advanced filters" panel, 9 local sorts, status / wishlist / blacklist / vote filters, custom labels as chips, fast scroller, pull-to-refresh. | Specified by [lot L7](../specs/L7/README.md) |
| VN details | Collapsing header with a carousel (cover, then screenshots), full-screen gallery (zoom, pan, back, download, share), tabs Summary, Tags, Relations, Characters, Releases, Covers, Staff, a page for a character and for a release, "Edit your lists" panel, cache with pull-to-refresh. Formatted description, and links to visual novels, characters and releases that open in the app, from another app from Android 12. | Core and Summary [specified by lot L8](../specs/L8/README.md); the formatted description and the links [specified by lot LP](../specs/LP/README.md); the other tabs and the two pages [specified by lot L9](../specs/L9/README.md); the edit of the panel at lot L10 |
| Search | Search of all VNs (`search` filter, sorted by `searchrank`), filters, result cards with the list state. | To specify at lot L11 (filters) |
| Login | Token entry in Settings, validation through `/authinfo`, permissions, read-only mode, logout. | Specified by [lot L4](../specs/L4/README.md) |
| Welcome and crash reports | The first screen, the consent, the switch in Preferences, the privacy policy page, the crash reports and the remote configuration. | [LT specification](../specs/LT/README.md) |
| Explore hub | A hub of previews (carousels with "see all") leading to Rankings, Statistics and Recommendations. | To specify at lot L14 |
| Rankings | Four rankings, see below. | Queries Decided; screen to specify at lot L12 |
| Statistics | Seven global counters from `GET /stats`. | To specify at lot L13 |
| Recommendations | Idea only: votes combined with tags. | Optional / cut candidate (lot L15) |
| Quotes | The quotes of a visual novel, and of all of them. | To specify at lot L17 |
| Producer and staff pages | A producer or a person: the visual novels, the releases and the relations of a producer, the visual novels and the voices of a person. | To specify at lot L18 |
| Tag and trait pages | A tag and its visual novels, a trait and its characters, and the VNDB link to the user's list, which opens My VN list. | To specify at lot L19 |
| Preferences | Theme, dynamic colours, titles language, default spoiler level, "Spoil me if finished", sexual and violent content of images, "Reset filters at startup". Values and defaults are in [preferences](preferences.md). | [L6 specification](../specs/L6/README.md) |
| Settings | Hub holding Preferences and Login. | [L6 specification](../specs/L6/README.md) |

## Rankings
Four rankings, each a `POST /vn` query with 25 results per page and paging through `more`. Status: Decided (queries), Measured (the "newly released" problem).

| Ranking | Sort | Filter |
|---|---|---|
| Top | `rating`, descending | none, no vote threshold |
| Most voted | `votecount`, descending | none. This replaces both the former "Popular" and "Most voted" rankings, because `popularity` is deprecated and equals `votecount`. |
| Newly added | `id`, descending | none |
| Newly released | `released`, descending | `released <= today` |

Why the `released <= today` rule: without it, the 25 first results of a `released` descending query were all "TBA" (25 out of 25 in the measurement). The user validated the rule. An "Upcoming" ranking is not retained.
Request bodies and field sets are documented in [API rankings and stats](../api/rankings-and-stats.md) and [API field sets](../api/field-sets.md). Cache lifetime of rankings: 72 hours, with pull-to-refresh. See [data layer](../architecture/data-layer.md).

## Statistics
The seven counters of `GET /stats`: `vn`, `chars`, `producers`, `releases`, `staff`, `tags`, `traits`. They are global VNDB counters, not computed from the user's list. Cache lifetime: 72 hours, with pull-to-refresh. Screen design: to specify at lot L13.

## External links in Summary
The Summary tab shows an "External links" block built from `extlinks`. AniDB appears there only if VNDB provides it.

## Non-goals of 5.0.0
| Non-goal | Reason |
|---|---|
| Anime | The kana API has no anime field. The former anime relations of the previous UI do not exist in the API. |
| Tag and trait tables, tag closure | Out of scope. A VN's tags arrive online with the details (`category`: `cont`, `ero`, `tech`), and the pages of lot L19 are read online. |
| Database dumps | Out of scope. |
| Collaborative recommender | Out of scope. |
| Background synchronisation (WorkManager) | Out of scope. Sync triggers are foreground only. |
| Local-only data | No column or table holds data the VNDB account does not hold. |
| Offline edit queue | Edits are online only. |
| Splitting the APK by ABI | One universal APK. |

## Open points
- FTS5 is not used in 5.0.0 ([ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md)): the text filter of My VN list works in memory.
- Whether Recommendations is cut: decided after its prototype at lot L15.
- Which missing features enter 5.0.0, and which come later: lot [L21](../process/lots.md#l21---analysis-of-the-missing-features).
