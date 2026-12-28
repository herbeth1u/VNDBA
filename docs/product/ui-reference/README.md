# UI reference: screenshots of the 3.x UI

Purpose: show the previous UI, screen by screen, to whoever designs or specifies a UI lot, and say what 5.0.0 keeps, changes or leaves open.
Status: draft for 5.0.0, last reviewed 2026-12-28

## How to use this reference
- The screenshots are inspiration and a behaviour reference, **not a pixel specification**. Do not copy them strictly when something better exists; keep the general ideas. Status: Decided (owner).
- Order of authority: the specification of the lot, then the decision records, then the product documents ([navigation and screens](../navigation-and-screens.md), [UI principles](../ui-principles.md)), then this reference. What a screenshot shows is never a decision by itself: if no document settles the point, it is an open point (`PROC-6`).
- Before you design a UI lot, read the row of the lot in "By lot", then **open the images** it names: the text does not replace them.
- Do not reproduce what is listed in "What 5.0.0 does differently".

## By lot
| Lot | Images to open |
|---|---|
| L7, My VN list | [01](images/01-my-vn-list.webp), [02](images/02-my-vn-list-filter-typed.webp), [03](images/03-my-vn-list-advanced-filters-open.webp) |
| L8, VN details: core | [04](images/04-vn-details-summary.webp), [05](images/05-vn-details-edit-lists-open.webp) (read mode), [10](images/10-vn-details-header-carousel.webp), [11](images/11-fullscreen-gallery.webp) |
| L9, VN details: tabs | [06](images/06-vn-details-tags.webp), [07](images/07-vn-details-tags-scrolled.webp), [08](images/08-vn-details-relations.webp) |
| L10, List editing | [05](images/05-vn-details-edit-lists-open.webp) |
| L11, Search | [09](images/09-search-all-vns.webp) |

There is no screenshot of: the Characters, Releases and Staff tabs, the filters of Search, the end of the "Advanced filters" panel (below the votes 1 to 8), Rankings, Statistics, Explore, Recommendations, any layout from 600 dp, the light theme, and the loading, empty, error and offline states. For these, the 3.x UI gives no reference.

## Screens

### 01 - My VN list
![My VN list](images/01-my-vn-list.webp)

- A floating search bar over the list: menu icon, filter icon, hint "Filter your VN list…", search icon.
- Cards: cover on the left over the full height; title centred, on one or two lines (one long title is cut with an ellipsis after one line, another wraps on two: the rule is not visible); a line "year • length label (range)", for example "2003 • Medium (10 - 30 hours)"; a thin divider; then centred chips: status, Wishlist or Blacklist, custom labels.
- The vote is a round badge cut by the bottom-right corner of the card. A VN without a vote has no badge.
- A blue panel closed at the bottom: chevron, "Advanced filters", and the count at the end, with the number emphasised ("527 visual novels found").
- Flaw: the card at the top scrolls under the status bar and the search bar, and its title stays readable behind them.

### 02 - My VN list, text typed in the filter
![My VN list with a text filter](images/02-my-vn-list-filter-typed.webp)

- A clear button (X) appears beside the search icon. The list and the count of the panel follow the text.
- Flaw: "1 visual novels found".

### 03 - Advanced filters, open
![Advanced filters panel](images/03-my-vn-list-advanced-filters-open.webp)

- The panel opens as a sheet over the list. Its header keeps the count, so the effect of a filter is visible while it is chosen, and the first card stays visible above.
- Two collapsible sections. "Sort my VNs by…": a switch "Reverse order", then single-choice chips ID, Title, Release date, Length, Popularity, Rating, Status, Vote, Priority. The selected chip is filled, the others are outlined.
- "Filter my VNs by…": a red outlined button "Clear all filters"; then groups with an icon and a title: "Status" (Playing, Finished, Stalled, Dropped), "Wishlist" (Wishlist, Blacklist), "Votes" (round chips 1 to 8 visible, the rest is below the screen).
- A chip has the same colour here as on a card.

### 04 - VN details, Summary tab
![VN details, Summary tab](images/04-vn-details-summary.webp)

- Header: the image behind a back arrow, the title and the tab row, each over a translucent band. Tabs: Summary, Tags, Relations, Characters, Releases, then Staff after a horizontal scroll.
- Content: title, romanised title, other titles in their original script; platform chips coloured by family; round language flags; round bubbles: release date, length, popularity in percent, number of votes with the average.
- A blue panel closed at the bottom: chevron, "Edit your lists", the current status, and the vote of the user in a round badge.
- Flaw: the selected tab (blue text) is hard to read over the image.

### 05 - "Edit your lists", open
![Edit your lists panel](images/05-vn-details-edit-lists-open.webp)

- The header keeps the status and the vote. Then, from top to bottom: the field "Add notes"; "Status" chips (Finished selected: filled); "Wishlist" chips (Wishlist, Blacklist); "Votes": round chips 1 to 10, then an inline field for a decimal vote (here "8,7", with no round chip selected); "My labels": every custom label of the user, multi-select.

### 06 - VN details, Tags tab
![VN details, Tags tab](images/06-vn-details-tags.webp)

- Collapsible categories with a centred, underlined title: Genres, Popular, Content, Technical. The tags are outlined chips, centred in wrapping rows.
- 3.x showed the same tag in more than one category: "Romance" is in Genres, Popular and Content. Whether 5.0.0 does the same is a question of lot L9.

### 07 - VN details, Tags tab, scrolled
![VN details, Tags tab, scrolled](images/07-vn-details-tags-scrolled.webp)

- The header is collapsed: the image is gone, the title bar and the tab row stay pinned.
- The colour of the text and of the border goes from green (accurate) to lime, yellow, then orange. In a category, the tags are in decreasing order of accuracy.

### 08 - VN details, Relations tab
![VN details, Relations tab](images/08-vn-details-relations.webp)

- Cards with a cover, a title, and a second line "type • year".
- The items shown are anime adaptations, which the API does not have. Only the form of the card is a reference.

### 09 - Search over all VNs
![Search over all VNs](images/09-search-all-vns.webp)

- A search bar with a back arrow, a clear button and a filters icon (sliders).
- Result cards like those of My VN list. In place of the chips: "No labels" (in the list, without a label) or "Not in your list". The vote badge is shown when the user voted.

### 10 - VN details, header carousel
![VN details, header carousel](images/10-vn-details-header-carousel.webp)

- The header shows a screenshot of the VN instead of the cover. At its bottom-right, above the tab row, a gallery icon with the number of images ("x11").

### 11 - Full-screen gallery
![Full-screen gallery](images/11-fullscreen-gallery.webp)

- Black background, image centred on its full width. A bar at the bottom: back arrow, position "2/11", download and share. Zoom and pan are decided for 5.0.0; a still image cannot show them.

## Colours of the 3.x UI
Status: Measured on the images (2026-12-28), after conversion to sRGB; precision of 2 units per channel. They describe the 3.x dark theme and are **not** the tokens of 5.0.0: those are in [UI principles](../ui-principles.md#colour-tokens). The colours that 5.0.0 gives to statuses, votes, tags and platforms, in its light and dark schemes, are to specify in the lot that builds each component.

| Role | Colour |
|---|---|
| Screen background; card and open panel | `#303030`; `#424242` |
| Accent, floating panel, Finished | `#2979FF` |
| Playing, Wishlist | `#00C853` |
| Stalled | `#FFC400` |
| Dropped, "Clear all filters" | `#DD2C00` |
| Blacklist | `#9E9E9E` |
| Custom label | White text on `#606060` |
| Vote badge | `#FFAB00` for 4 and 5, `#00C853` for 8.7 and 10. The other votes and the thresholds are not visible |
| Tags, from the most to the least accurate | `#00C853`, `#AEEA00`, `#FFC400`, `#FF6D00`. The thresholds are not visible |
| Platforms | Android `#7DCC4E`, iOS `#B2B7BC`, PlayStation family from `#0099FF` to `#29A6FF`, Switch `#E63834`, PC `#C2C2C2`, Xbox 360 `#A1E65D` |

On a card, a status chip is text in its colour over a dimmed tint of the same colour. In a panel, a chip is outlined, and filled when it is selected.

## What 5.0.0 does differently
| In the screenshots | In 5.0.0 |
|---|---|
| Menu icon in the search bar (navigation drawer) | Four destinations in a bottom bar or a rail (`UI-4`, [navigation and screens](../navigation-and-screens.md)) |
| Sort by "Priority" | No notion of priority ([ADR 0011](../../decisions/0011-offline-first-one-way-sync.md)). "Wishlist-High", "Wishlist-Medium" and "Wishlist-Low" are ordinary custom labels |
| Popularity in percent | The field `popularity` is deprecated; the sort by popularity uses `votecount`. The bubble is a question of lot L8 |
| Anime in the Relations tab | VN relations only |
| Dark theme only | Light, dark and dynamic schemes |
| Content readable under the system bars and the search bar | Insets handled on every screen (`UI-1`) |
| "1 visual novels found" | Android plural resources |

## The images
- Source: the owner's own build of version 3, which was never published, on a phone, from 2026-12-06 to 2026-12-09. The list shown is the one of the test account.
- 1080 by 2400 px, converted from PNG in Display P3 to WebP in sRGB, without metadata. A colour read on an image is therefore an sRGB value.
- The covers and the game images visible in the screenshots belong to their respective owners. They are not covered by the licence of the repository. Recommended: do not reuse them in the app, in a test or in the store listing.

## Open points
| Open point | Lot |
|---|---|
| Where the closed "Advanced filters" panel sits relative to the bottom bar, and to the rail and the two panes from 600 dp: 3.x had neither | L7 |
| The same question for the "Edit your lists" panel | L8 |
