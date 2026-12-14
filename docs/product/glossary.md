# Glossary

Purpose: define the VNDB terms and the project terms used across the documentation.
Status: draft for 5.0.0, last reviewed 2026-12-14

## VNDB terms
| Term | Meaning |
|---|---|
| VNDB | The visual novel database at vndb.org. |
| kana API | The VNDB HTTP API, version 2, called "kana". Base URL, authentication and queries are in the [API overview](../api/overview.md). |
| VN | A visual novel entry. |
| Release | A specific edition of a VN (platform, language, date). |
| vndbid | VNDB's identifier format: a type prefix followed by a number, for example `v17` for a VN. The top-level `id` of a `/ulist` entry is the VN id. |
| Entry (list entry) | One VN in the user's list, with its labels, vote and notes. |
| Label | A tag-like group of the user's list. Predefined labels have ids 1 to 7, custom labels have ids of 10 and more. |
| Predefined labels | `1` Playing, `2` Finished, `3` Stalled, `4` Dropped, `5` Wishlist, `6` Blacklist, `7` Voted. The same for every user. Ids 8 and 9 are unused. |
| Virtual labels | Label `0` "No label" and label `7` "Voted". They cannot be set through the API: "Voted" follows the vote. |
| Custom labels | Labels with id of 10 or more. Ids are per user, so they are matched by name when needed. A custom label is a label like any other. |
| Wishlist | The official label `5`. A custom label named like a wishlist level (for example "Wishlist-High") is a custom label, not the wishlist. |
| Vote | The user's rating of a VN: an integer from 10 to 100 is likely, shown as 1 to 10 with an optional decimal (for example 8.7). Exact bounds: to verify in lot L10. |
| `listread`, `listwrite` | The token permissions to read and to write the user's list. `GET /authinfo` returns the permissions of the token. |
| Read-only mode | The app state when the token has no `listwrite`: all edits are disabled. |
| `released` | The release date of a VN. It can be a full date, `YYYY-MM`, `YYYY`, the string `TBA`, or null. |
| `votecount`, `rating` | The number of votes of a VN and its average rating. `popularity` is deprecated and equals `votecount`. |
| Test account | The VNDB account used for tests. Its token is the `VNDB_TOKEN` environment variable. |

## Project terms
| Term | Meaning |
|---|---|
| Lot | A unit of work of the roadmap (L0 to L16, LP, LA, LL, T1 to T6). One or more discussions and one or more pull requests per lot. See the [roadmap](../roadmap.md) and [lots](../process/lots.md). |
| Spike | A throwaway prototype made to measure a decision. A spike is never copied into the repository as is. |
| Root | One of the top-level module groups: `:app`, `:feature`, `:domain`, `:data`, `:support`, `:core`. |
| Route | A composable that owns the ViewModel, collects `uiState` and calls a Screen. Named `XxxRoute`. |
| Screen | A stateless composable with a `Scaffold`, that takes a `uiState` and callbacks and has a `@Preview`. Named `XxxScreen`. |
| `uiState` | The single `StateFlow` of a ViewModel that carries everything a Screen displays. Its type ends with `UiState`. |
| Repository / DataSource | The two mandatory classes of every `:data` module: the DataSource talks to one source (network, database, DataStore), the Repository exposes it to the rest of the app. |
| Gate | A checkpoint named G1 to G7 in the [roadmap](../roadmap.md), which a lot must pass. See [quality gates](../architecture/quality-gates.md). |
| ADR | An architecture decision record. They live in [docs/decisions](../decisions/README.md). |
