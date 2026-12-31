# The addresses of VNDB

Purpose: say which addresses of VNDB open in the app, in which lot, and which ones never do.
Status: draft for 5.0.0, last reviewed 2026-12-31

Every address that the code of VNDB serves ([sources](../specs/LP/references.md#sources), read on 2026-12-31), with what the app does of it. `<id>` is a number.

The rule: a lot that opens an address in the app updates its line here, in the same pull request. An address goes to the intent filter only in the pull request that opens it in the app (`ARCH-NAV-15` in [navigation and adaptive](../architecture/navigation-and-adaptive.md), [ADR 0039](../decisions/0039-formatted-descriptions-and-vndb-links.md)).

## Lot LP
Done: these addresses open the page of the visual novel, on Summary ([specification](../specs/LP/behaviour.md#opening-a-link-of-the-app)): `/v<id>` and `/v<id>/`, with any query and any fragment. The fragment (`#main`, `#staff`, `#stats`, `#screenshots`) is ignored until lot L9.

## Lot L9
Each one with its tab:

| Address | In the app |
|---|---|
| `/v<id>/chars`, `/v<id>/chars#chars` | the tab Characters |
| `/v<id>/tags` | the tab Tags |
| `/v<id>/releases` | the tab Releases |
| `/v<id>/staff`, which VNDB redirects to `/v<id>#staff` | the tab Staff |
| `/v<id>#staff`, `/v<id>/scr` and `/v<id>#screenshots`, `/v<id>/rg` (relations), `/v<id>/cv` (covers) | a question of the lot: a tab, the gallery, or the browser |
| `/c<id>`, `/r<id>`, `/s<id>` | a question of the lot: which ones have a page in the app |

## Lot L11
A question of the lot: the search of visual novels `/v?q=<text>&f=<filters>`, and the lists `/v`, `/v/all` and `/v/<letter>`.

## Lots L17, L18 and L19
Each lot specifies its pages and opens their addresses ([lots](../process/lots.md)):

| Address | Content | API | Lot |
|---|---|---|---|
| `/v<id>/quotes`, `/v/quotes` | the quotes of a visual novel, and all of them | `POST /quote`, which answers with the quotes of v17 (measured) | L17 |
| `/p<id>`, `/p<id>/vn`, `/p<id>/rel`, `/p<id>/rg` | a producer, its visual novels, its releases, its relations | `POST /producer` | L18 |
| `/g<id>` | a tag and its visual novels | `POST /tag` | L19 |
| `/i<id>` | a trait and its characters | `POST /trait` | L19 |
| `/u<id>/ulist`, with `/u<id>/votes`, `/u<id>/list` and `/u<id>/wish`, which redirect to it | the list of a user: My VN list when it is the user of the app | `POST /ulist` | L19 |

## Never in the app
Because the API does not give them or because they are tasks of the site:

| Group | Addresses |
|---|---|
| Below a visual novel | `/v<id>/reviews`, `/v<id>/minireviews`, `/v<id>/fullreviews`, `/v<id>/votes`, `/v<id>/stats`, `/v<id>/lengthvotes`, `/v<id>/lengthvote`, `/v<id>/rgi`, `/v<id>/tagmod`, `/v<id>/addreview`, `/v<id>/addquote`, `/v<id>/addchar`, `/v<id>/add` |
| History and edition of an entry | `/<letter><id>.<revision>`, `/<letter><id>/hist`, `/<letter><id>/edit`, `/<letter><id>/copy`, `/v/add` and the same page of the other types |
| Lists of the site | `/c`, `/r`, `/p`, `/s`, `/g`, `/i`, `/w`, `/v/rand`, `/r/engines`, `/r/drm`, `/g/links`, `/g/list`, `/i/list` |
| Users, reviews, discussions, documents | `/u<id>` and its pages other than the list, `/u/<page>`, `/w<id>`, `/t`, `/t<id>`, `/t/<board>`, `/t/search`, `/d<id>` |
| Images | `/cv<id>`, `/ch<id>`, `/sf<id>`, `/img/<page>` |
| Site and tools | `/`, `/changes`, `/faq`, `/notes`, `/report/<page>`, `/feeds/<name>`, `/lockdown`, `/opensearch.xml`, `/api/<path>`, `/js/<path>`, the internal calls `/el<name>` |
