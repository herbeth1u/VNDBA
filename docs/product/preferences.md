# Preferences and remote configuration

Purpose: list every preference and remote-config key, their defaults, where they are stored, and the startup rule.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Startup rule
Status: Decided (defaults), Recommended (snapshot).
- PREF-1: every preference and every remote-config key has a local default value. No preference and no remote-config value can block startup.
- PREF-2: a snapshot of the preferences is read once, asynchronously, behind the splash screen (`core-splashscreen`). The remote configuration is fetched in the background and only replaces defaults.
- Measurement (emulator, indicative): a cold blocking DataStore read took 104 ms median with a stored choice and 36 ms without a file on API 36; 22 to 53 ms on API 26.
- PREF-3: preferences are stored in DataStore, owned by the `:data` module `:data:preferences`. The remote configuration is stored in `:data:config`. Module names are indicative. See [modules](../architecture/modules.md).

## Preferences
Every preference needs a default. Defaults that the project owner has not decided are written "To specify in L6": they must be fixed there, never guessed in code.

| Preference | Values | Default | Stored in |
|---|---|---|---|
| Theme (dark mode) | To specify in L6 (dark, light, follow system) | To specify in L6 | DataStore, `:data:preferences` |
| Default spoiler level | To specify in L6 | To specify in L6 | DataStore, `:data:preferences` |
| "Spoil me if finished" | on / off | To specify in L6 | DataStore, `:data:preferences` |
| NSFW handling ("always show NSFW" with blur) | To specify in L6, including the `sexual` and `violence` thresholds | To specify in L6 | DataStore, `:data:preferences` |
| "Reset filters at startup" | on / off | To specify in L6 | DataStore, `:data:preferences` |
| Titles language | romanized / original | To specify in L6 | DataStore, `:data:preferences` |
| Telemetry consent | unknown / granted / denied | unknown (no choice made yet) | DataStore, owned by the telemetry `:data` module |

Notes:
- The title rule of the API: romanized title is `title`, original title is `alttitle ?: title`.
- The telemetry consent screen sits in Settings, Preferences. Its behaviour is in the telemetry docs (written in D4). The prompt shows at most once per process, a stored choice never flickers a dialog, and a failing write restores the previous state.
- The default of every preference above is "To specify in L6": acceptance of L6 requires that this table contains no such text.

## Remote configuration
Status: Decided (mechanism and the `genres` key), Open (other keys).
- Mechanism: a PostHog feature flag named `vndba-config` carries the configuration. Telemetry is opt-in: with no consent, the local defaults apply. See the telemetry docs (written in D4).
- Every key has a local default. A key missing from the remote value uses its default.

| Key | Type | Default | Used by |
|---|---|---|---|
| `genres` | list of tag names | the list below | Tags tab (Genres), lot L9 |
| Other keys | Defined by the telemetry specs (D4) | Each needs a local default | To list when D4 is written |

Default genres list (also the fallback when the remote value is absent):
`Action, Adventure, Cars, Comedy, Dementia, Demons, Drama, Ecchi, Fantasy, Game, Harem, Hentai, Historical, Horror, Josei, Kids, Magic, Martial Arts, Mecha, Military, Music, Mystery, Parody, Police, Psychological, Romance, Samurai, School, Sci-Fi, Seinen, Shoujo, Shoujo Ai, Shounen, Shounen Ai, Slice of Life, Space, Sports, Super Power, Supernatural, Thriller, Vampire, Yaoi, Yuri`

The comparison between a VN tag name and a genre name is case-insensitive.

## Open points
- Values and defaults of every preference: lot L6.
- Meaning of "always show NSFW with blur" and the `sexual` / `violence` thresholds: lot L6.
- Remote-config keys other than `genres`, and event names: the telemetry docs (D4). Anything specific to VNDBA must live in a `:data` module, not in `:core` (see [dependency rules](../architecture/dependency-rules.md)).
