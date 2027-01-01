# Navigation and screens

Purpose: define the four top-level destinations, inventory every screen with its specification status, and record the product rules already specified.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Destinations
Status: Decided. Four destinations, shown by a bottom bar below 600 dp and a navigation rail from 600 dp. Each destination keeps its own back stack. "My VN list" is the start destination and is what the app shows at startup.

| Destination | Content |
|---|---|
| My VN list | The user's list, with the local filter field and the "Advanced filters" panel. VN details open from here. |
| Search | Search over all VNs of VNDB. VN details open from here. |
| Explore | A hub of previews (carousels with a "see all" action) leading to Rankings, Statistics and Recommendations. The exact form is to specify at lot L14. |
| Settings | Two entries: Preferences and VNDB account. |

Technical rules for navigation (back stacks, list-detail panes, back handling) are in [navigation and adaptive](../architecture/navigation-and-adaptive.md).
Behaviour on taps: the details are stacked. A tap on a VN card, or on a relation inside a detail, pushes a new detail, with one pane and with two. Back returns to the previous one. A detail that is already on top is not pushed again (`ARCH-NAV-5`).

## Screen inventory
`Specified` means that the product rules are written in this repository. Everything else is an open point and is listed in the last section.

| Screen | Purpose | Specified? | Lot |
|---|---|---|---|
| My VN list | The user's list as cards, local filter field | Yes ([L7 specification](../specs/L7/behaviour.md)) | L7 |
| Advanced filters panel | Sort and filter the list | Yes (see below) | L7 |
| VN details: header and carousel | Cover then screenshots, gallery entry point | Yes ([L8 specification](../specs/L8/behaviour.md#the-header)) | L8 |
| Full-screen gallery | Zoom, pan, back, download, share | Yes ([L8 specification](../specs/L8/behaviour.md#the-gallery)) | L8 |
| VN details: Summary tab | Titles, information tiles, formatted description, platforms, languages, External links | Yes ([L8 specification](../specs/L8/behaviour.md#the-summary-tab), description: [LP specification](../specs/LP/behaviour.md#the-description-in-summary)) | L8 and LP |
| VN details: Tags tab | Tags in five sections, coloured by accuracy | Yes (see below, and the [L9 specification](../specs/L9/behaviour.md#tags)) | L9 |
| VN details: Relations tab | Related VNs (VN relations only) by type, with the card of My VN list | Yes ([L9 specification](../specs/L9/behaviour.md#relations)) | L9 |
| VN details: Characters tab | One card per character, by role | Yes ([L9 specification](../specs/L9/behaviour.md#characters)) | L9 |
| VN details: Releases tab | The releases by date, with their filters in the sheet "Release options" | Yes ([L9 specification](../specs/L9/behaviour.md#releases)) | L9 |
| VN details: Covers tab | The covers of the releases, in their own shape | Yes ([L9 specification](../specs/L9/behaviour.md#covers)) | L9 |
| VN details: Staff tab | The staff by role for each edition, and the voice actors | Yes ([L9 specification](../specs/L9/behaviour.md#staff)) | L9 |
| Character | Portrait, facts, description, traits, visual novels by role | Yes ([L9 specification](../specs/L9/behaviour.md#the-page-of-a-character)) | L9 |
| Release | Images, facts, notes, visual novels, links | Yes ([L9 specification](../specs/L9/behaviour.md#the-page-of-a-release)) | L9 |
| "Edit your lists" panel | Read the entry state (lot L8), edit it (lot L10) | Yes (see below; lot L8: [L8 specification](../specs/L8/behaviour.md#the-panel-edit-your-lists)) | L8, L10 |
| Search | Search over all VNs, filters | Partly (result cards decided, filters open) | L11 |
| Rankings | The four rankings | Queries yes; screen no | L12 |
| Statistics | Seven global counters | No | L13 |
| Explore hub | Previews leading to Rankings, Statistics, Recommendations | No | L14 |
| Recommendations | Suggestions from votes and tags | No (cut candidate) | L15 |
| Quotes | The quotes of a visual novel, and of all of them | No | L17 |
| Producer | A producer, its visual novels, its releases, its relations | No | L18 |
| Person | A member of the staff, the visual novels they worked on and the characters they voiced | No | L18 |
| Tag, trait | A tag and its visual novels, a trait and its characters | No | L19 |
| Settings hub | Entry to Preferences and VNDB account | Yes ([L6 specification](../specs/L6/behaviour.md)) | L4 and L6 |
| Preferences | See [preferences](preferences.md). Its last section is "Privacy". Before it, from API 31, a section "Links" | Yes ([L6 specification](../specs/L6/behaviour.md), section "Privacy": [LT specification](../specs/LT/behaviour.md#the-preferences-screen), section "Links": [LP specification](../specs/LP/behaviour.md#the-row-of-the-links)) | L6, LT and LP |
| Login | Token entry, permissions, logout, warnings | Yes ([L4 specification](../specs/L4/behaviour.md)) | L4 |
| Welcome | Shown while the telemetry consent is unknown: presents the app, explains the consent, Accept and Decline | Yes ([LT specification](../specs/LT/behaviour.md#the-welcome-screen)) | LT |
| Empty, error, offline and loading states | Shared states of every screen | No | L1 |
| First run without login | What a user who is not logged in sees | Yes: the business rules; the My VN list message ([L4 specification](../specs/L4/behaviour.md#states)); the banner of a limited session ([L5 specification](../specs/L5/behaviour.md#the-my-vn-list-screen)); the banner of an expired session above the list ([L7 specification](../specs/L7/behaviour.md#the-banners-above-the-list)) | L4, L5 and L7 |

The screenshots of the previous UI for My VN list, VN details and Search are in the [UI reference](ui-reference/README.md).

## Not logged in (first run)
Status: Decided (business rules from the project owner).
- The app never forces authentication at first start. The user can discover the app, with non-blocking visual messages that tell them what they can do more by creating an account.
- Those prompts are watermark-style messages with a login button. For example, My VN list shows such a watermark inviting the user to log in, with a button, when nobody is logged in.
- All other public, read-only content that does not need a VNDB token (for example Search, VN details, Rankings, Statistics) is accessible without being logged in.
- The message of My VN list and its button are specified by lot L4; the banner of a limited session is specified by lot L5, and the banner of an expired session above the list by lot L7 ([L7 specification](../specs/L7/behaviour.md#the-banners-above-the-list)).

## Welcome screen
Status: Decided (existence, own feature module `:feature:welcome`, equal Accept and Decline buttons, texts and visuals).
- Shown instead of the four destinations while the telemetry consent is `Unknown`, which is at first launch. It is outside the four back stacks: no bottom bar, no rail. Back leaves the app and the screen returns at the next start.
- It presents the app in a few lines, explains why a consent is asked and what is sent, then offers two buttons of equal weight. It never asks for a login.
- The choice can be changed at any time in Settings, Preferences. Details: [LT](../specs/LT/behaviour.md#the-welcome-screen) and [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md).

## My VN list: Advanced filters panel
Status: Decided (product rules from the project owner).
- The panel floats over the list. When closed, its header stays visible above the whole screen and shows the label "Advanced filters" and the number of VNs found by the current filters.
- The count text must be grammatically correct for one VN ("1 visual novel found"). The previous UI showed "1 visual novels found": that is a bug to avoid.
- Sort: ascending or descending, with at least these keys: ID, title, release date, length, popularity, rating, status, vote.
- In the previous UI the panel opened as a bottom sheet over the list with a "Reverse order" switch, single-choice chips for the sort key, a "Clear all filters" button, and chip groups. This is an inspiration, not a layout to copy. In 5.0.0 the panel is opened and closed by a tap on its header, by a swipe on it, and by a swipe down in its content when that content is at its top.
- Filters: by status (Playing, Finished, Stalled, Dropped), by wishlist or blacklist presence, by vote (rectangular chips). Custom labels appear as simple chips. There are four groups: Status and Wishlist hold one value at a time, the votes and the custom labels combine their values with OR, and the groups combine with AND.
- Sorting and filtering are 100 % local, in memory. See [data layer](../architecture/data-layer.md) for the nine sort orders.
- The text field "Filter your VN list..." must not take focus at launch and must not open the keyboard. In an earlier build the field took focus at launch on API 26 and the keyboard covered the bottom bar (cause not investigated).
- Card content in the previous UI: cover on the left, centred title, a line "year . length label (range)", a divider, then chips (status in a colour per status, Wishlist, user labels), and a round vote badge at the bottom-right (colour from low to high vote, none when the VN is not voted). The card of 5.0.0 is in the [L7 specification](../specs/L7/behaviour.md#the-card), and its vote in the [L8 specification](../specs/L8/behaviour.md#the-card-of-my-vn-list).
- The cards scroll behind the filter field and the status bar, under a fade in the colour of the background that covers the status bar and lets the cards show through (owner, 2026-12-30). The field is in glass ([ADR 0037](../decisions/0037-shared-glass-for-floating-elements.md)). The field leaves with the scroll and comes back as soon as the list scrolls the other way (owner, 2026-12-28).

## VN details: Tags tab
Status: Decided (product rules from the project owner). The details are in the [L9 specification](../specs/L9/behaviour.md#tags).
- The tags of the VN, in five sections that open and close, all open at first: "Genres", "Popular", "Content", "Technical" and "Sexual". A tag is in one section only, the first that takes it.
- The tags above the spoiler level of the page are left out first, before any section, count or limit.
- Each tag has a progressive colour according to its accuracy (the value comes from VNDB): green for an accurate tag, through yellow and orange, to red for the least accurate tag. In the previous UI, tags were outlined chips centred in wrapping rows with the accuracy colour on the border.
- The header collapses on scroll and the tab row stays pinned.
- Genres: the tags sorted by `rating` descending, kept when their name is in the genres list of the remote configuration (case-insensitive comparison). The default list is in [preferences](preferences.md).
- Popular: the 10 best rated of the other tags, computed locally, the sexual ones included.
- Content, Technical and Sexual: the rest, by category of the API (`cont`, `tech` and `ero`).
- A tag of category `ero` is shown at the level "Explicit" of "Sexual content" only, in every section. It is hidden after Popular has picked its tags, so Popular can show fewer than 10.

## VN details: "Edit your lists" panel
Status: Decided (product rules from the project owner), including the online-only rule.
- A floating panel. When closed, its header stays visible above all tabs, shows the label "Edit your lists", and shows the current status and the user's vote when present (a tile with the vote and its level).
- When open it contains: a free-text notes field, the status selection, the wishlist selection, the vote selection, and the labels selection.
- Vote selection: quick chips for integer votes 1 to 10, and "Exact vote", the vote between a minus and a plus button that change it by 0.1. It always shows the vote, also a whole one: at 8.9, a tap on plus gives 9 and selects the chip 9. It shows "None" only without a vote, and it has no cross that erases the vote. The controls are inactive in lot L8 and active in lot L10 (owner, 2026-12-29). See the [L8 specification](../specs/L8/behaviour.md#the-panel-edit-your-lists).
- Labels selection: all the user's labels as multi-select chips. The virtual labels 0 and 7 are not editable (see the [glossary](glossary.md)).
- Editing is online only. When offline or in read-only mode (no `listwrite` permission), the panel is read-only. Bounds of the vote and the notes: to verify at lot L10.
- Lot L8 delivers the panel in read mode. Lot L10 delivers editing.

## VN details: caching and refresh
Status: Decided (product rule and cache lifetimes).
- Everything fetched for the VN page is cached so that it can be read offline. Expiry is reasonable: at least one day. The detail cache lifetime is 24 hours, revalidated when the page opens. See [data layer](../architecture/data-layer.md).
- The page offers pull-to-refresh to force a manual refresh of the VN's information.

## Search results
Status: Decided (result cards only).
Result cards look like My VN list cards. They show the vote when the user voted. The card of a visual novel without a label, or outside the list, is shown as usual: no chip and no text says so. Filters are to specify at lot L11.

## Open points
| Open point | Lot |
|---|---|
| Search filters | L11 |
| Rankings screen | L12 |
| Statistics screen | L13 |
| Explore hub form | L14 |
| Empty, error, offline and loading states | L1 |
| Quotes: a tab, a section or a screen | L17 |
| Producer and staff pages | L18 |
| Tag and trait pages | L19 |
| Accessibility | L16 |
