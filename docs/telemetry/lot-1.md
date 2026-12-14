# Telemetry lot 1: masking of error messages and network errors

Purpose: specify `PhScrub`, `PhHttp` and `PhThrottle`, the three pure bricks that mask exception messages, normalise HTTP error messages and limit the volume of reports.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 1" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T1.

## In brief

Goal: provide three pure bricks, testable alone and without PostHog: `PhScrub` (defensive masking of exception messages), `PhHttp` (normalised message of an HTTP error) and `PhThrottle` (volume guard and sampling). This lot changes no visible behaviour: nothing calls them yet. It is unchanged for the rest of the app.

## Position

- **Branch**: `telemetry/lot-1-scrubbing`.
- **Depends on**: nothing.
- **Unblocks**: lot 3 (which calls `PhScrub` and `PhThrottle`); the `PhHttp` convention also serves the app's network calls.
- **Risk**: low. The most delicate point is the order of the masking rules; it is frozen below.

> Conformance: the roadmap gives T1 the gate G4 (PostHog upload under OkHttp 5.5.1), but this lot has no PostHog code (CN-C05). The branch name is translated (CN-V05).

## Consumes

Not applicable: this lot consumes no contract of another lot. It only reads, in the foundation, `MESSAGE_MAX_CHARS`, `API_MESSAGE_MAX_CHARS`, `THROTTLE_MAX_PER_PROCESS`, `THROTTLE_MAX_PER_FINGERPRINT` (Global parameters) and the invariants I3 and I7.

## Exposes

Module `:core:logging`, package `<root>.core.logging.scrub`. No PostHog type in these signatures.

```kotlin
object PhScrub {
    /** Masks an exception message. null -> null. Rules 1 to 9 below. */
    fun message(raw: String?, maxChars: Int = 300): String?
    /** Masks a URL (host kept, path, query and credentials masked). */
    fun maskUrl(url: String): String
    /** Path only of a URL, segments masked, no host and no query. Never empty: at least "/". */
    fun maskPath(url: String): String
    /** Applies message() to each `value` of an `$exception_list` (list of Map). Returns a copy; an unexpected input is returned as is. */
    fun exceptionList(list: Any?, maxChars: Int = 300): Any?
}

object PhHttp {
    /** "HTTP <status> for <METHOD> <masked path>[: <apiMessage>]" */
    fun message(status: Int, method: String, url: String, apiMessage: String?): String
    /** Extracts the useful message from an error response body, or null. */
    fun apiMessage(contentType: String?, body: String?): String?
}

class PhThrottle(maxPerProcess: Int = 10, maxPerFingerprint: Int = 2) {
    /** true if the event may be sent. Thread-safe. */
    fun allow(fingerprint: String, fatal: Boolean, sampleRate: Double = 1.0,
              random: Double = kotlin.random.Random.nextDouble()): Boolean
    companion object {
        /** type + "|" + the first 5 `in_app` frames ("module.function:lineno") in the order received. */
        fun fingerprint(type: String?, inAppFrames: List<String>): String
    }
}
```

> Conformance: the root package of the app contains `vndba`, which the Konsist rule of `ARCH-DEP-3` rejects in the packages of `:core` (CN-C15).

## Specification

### `PhScrub.message(raw, maxChars)`: rules, frozen order

`null` returns `null`. Otherwise rules 1 to 9 are applied in this order, each on the result of the previous one. A negative `maxChars` equals 0.

| N | Rule | Effect |
| --- | --- | --- |
| 1 | The message contains `JSON input:` | everything after the marker is removed: `…JSON input: <redacted>` |
| 2 | `element with name '…'` | the name becomes `<redacted>` between the same quotes |
| 3 | First `{` or `[` followed (spaces allowed) by `"`, `{` or `[` | from the `{`/`[` to the end of the message: `<json>` |
| 4 | A JWT (`eyJ….….…`) | `<redacted>` |
| 5a | `Authorization:` or `Proxy-Authorization:` | `Authorization: <redacted>` (up to the end of the line) |
| 5b | `Bearer` or `Token` followed by ≥ 8 token characters | the word is kept, the token becomes `<redacted>` |
| 5c | `access_token=`, `api_key=`, `token=`, `password=`, `secret=` | the value becomes `<redacted>` |
| 6 | A `http(s)://…` URL | replaced by `maskUrl(URL)` |
| 7 | An e-mail address | `<email>` |
| 8 | A run of ≥ 20 characters made of letters, digits, `_` or `-` | `<redacted>` |
| 9 | Truncation | `take(maxChars)` |

Reference expressions, **to confirm against the prototype** (the reports describe the behaviour, not the exact text of the regexes):

```kotlin
private val R2  = Regex("""(element with name )'[^']*'""")            // replace with "$1'<redacted>'"
private val R3  = Regex("""[\[{]\s*["{\[]""")                         // first match: cut from its start
private val R4  = Regex("""\beyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]*""")
private val R5a = Regex("""(?i)\b(proxy-)?authorization\s*[:=]\s*[^\r\n]*""")
private val R5b = Regex("""(?i)\b(bearer|token)\s+[A-Za-z0-9._~+/=-]{8,}""")   // "$1 <redacted>"
private val R5c = Regex("""(?i)\b(access_token|api[_-]?key|token|password|secret)=[^&\s]+""") // "$1=<redacted>"
private val R6  = Regex("""https?://[^\s'")>\]]+""")
private val R7  = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
private val R8  = Regex("""[A-Za-z0-9_-]{20,}""")
```

The result is **idempotent**: `message(message(x)) == message(x)`.

### `maskUrl` and `maskPath`

1. Split `scheme://[credentials@]host[:port][/path][?query][#fragment]`.
2. Remove the credentials (`user:pw@`) and the fragment. Keep scheme, host, port.
3. Path: for each non-empty segment, if it contains a digit → `<id>`; otherwise if it has ≥ 20 characters → `<redacted>`; otherwise unchanged. Intended effect: `v1` becomes `<id>`.
4. Query present → `?<query>` (the content is never kept).
5. `maskPath` returns the path of step 3 without host or query (never empty: at least `/`). Input without a scheme: everything is treated as a path, query removed.

### `PhScrub.exceptionList`

Applies only to the `value` field of each entry of `$exception_list`, hence to **the whole cause chain**. `type`, `mechanism` and frames are not modified (frame names are not masked).

### `PhHttp`

- `message`: `"HTTP $status for ${method.uppercase()} ${PhScrub.maskPath(url)}"`, followed by `": $apiMessage"` if `apiMessage` is not empty. Never a body, a query or a host.
- `apiMessage(contentType, body)`: (1) null or blank body → `null`; (2) media type = `contentType` before `;`, lowercase; (3) `text` or `text/plain` → first non-empty line (the VNDB API returns `text`, not `text/plain`); (4) `application/json` or `*+json` → first **string** value among the keys `error`, `message`, `detail`, in this order; object or array ignored; invalid JSON → `null`; (5) any other type (including `text/html`) → `null`; (6) the result goes through `PhScrub.message(…, API_MESSAGE_MAX_CHARS)` and is `null` if empty. Use the JSON library already present in the repository (`kotlinx.serialization` if present).

### `PhThrottle.allow`

1. `fatal` → `true`, counting nothing.
2. Sampling: if `random >= sampleRate` → `false`, nothing is counted. `sampleRate` is bounded to [0.0, 1.0].
3. If the accepted total ≥ `maxPerProcess` → `false`.
4. If the counter of the fingerprint ≥ `maxPerFingerprint` → `false`.
5. Otherwise increment total and fingerprint, return `true`. A refusal increments nothing. Counters in memory, per instance, behind `synchronized`. Values 10 and 2: **proposal, not measured** (Q15).

### Accepted residual leaks (MVP, Q6)

A search term in a path without a digit or 20 characters (`/search/word`); an API sentence that repeats a quoted input; 1 character of some `kotlinx` messages; local file paths; messages of third-party exceptions outside the rules; frame names. Known side effect: any word of ≥ 20 letters (for example `IllegalStateException`) becomes `<redacted>` in the message; the `type` stays readable.

## Steps

1. Read the repository (modules, DI, JSON library, test conventions). Create `:core:logging` if it does not exist; otherwise add the `scrub` package to it. No PostHog dependency.
2. `PhScrub.kt`: one private `Regex` compiled once per rule; `message` applies rules 1 to 9 in the order of the table.
3. `PhScrub.maskUrl`, `maskPath`, `exceptionList` as specified.
4. `PhHttp.kt`: `message` and `apiMessage`.
5. `PhThrottle.kt`: counters behind a `synchronized`.
6. Tests (see below); the corpus lives in `ScrubCorpus.kt` (a list of input/output pairs), shared by the tests.
7. KDoc on every public function (rules, examples).
8. Check by text search that no file outside `core/logging` references these objects, and that no `com.posthog` import exists in `:core:logging`.
9. Commit and pull request in English, lot status updated in the [README](README.md).

## Tests

Files: `PhScrubTest`, `PhHttpTest`, `PhThrottleTest`, `ScrubCorpus`. Pure JUnit. The detailed cases (input → expected output) are in the "References" tab.

- **Corpus**: each pair passes `PhScrub.message(input) == output`, and `message(output) == output` (idempotence).
- **One rule, one case**: at least one case per rule 1 to 9, plus a "combined" case.
- **Length**: `message(x, n).length <= n` for every `x` of the corpus and `n` in {0, 1, 50, 300, 1000}.
- **Zero leak**: no result of the corpus contains the original sensitive value (token, e-mail, identifier, JSON).
- **`PhThrottle`**: sequences with an injected `random`; 100 threads on a cap of 10 give exactly 10 `true`.

| Edge case | Expected behaviour |
| --- | --- |
| `message(null)` | `null` |
| `message("")` | `""` |
| `maxChars = 0` or negative | `""` |
| 400 characters of short words, no pattern | exactly the first 300 |
| `[1, 2, 3]` or `{}` | unchanged (the next character is not `"`, `{` or `[`) |
| URL without a path `https://api.vndb.org` | unchanged |
| URL between quotes or parentheses | only the URL is masked, the punctuation stays |
| e-mail in a URL path | `<email>` (rule 7 after rule 6) |
| `Token abc` (fewer than 8 characters) | unchanged |
| Placeholder cut by the truncation | accepted |
| `PhHttp.apiMessage("text/html", …)` | `null` |
| `PhHttp.message` with a URL without a scheme | raw path, query removed |
| `PhThrottle`: `sampleRate` ≤ 0 or ≥ 1 | bounded to 0.0 / 1.0 |
| `PhThrottle`: fatal while the cap is reached | `true` |

## Acceptance measurement and criteria

**Measurement to replay (outside the repository, results copied into the PR)**: if the user provides the prototype corpus (`ScrubCorpusTest.kt`, 25 cases, in their `p4` folder), replay it against the implementation. Otherwise use the corpus of the "References" tab. Any difference is **reported, not adjusted**: if the prototype gives a different output than a rule of this doc, ask the user which one is authoritative.

Criteria:

- Tests of the three classes green; build and lint of the repository green.
- Corpus: 0 leak, idempotence verified, length bounded.
- Text search: 0 `com.posthog` import in `:core:logging`; 0 reference to `PhScrub`, `PhHttp` or `PhThrottle` outside `core/logging` and its tests.
- Invariants I3 and I7 covered at unit level (the integration level is in lot 3).

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- The exact text of the regexes of `PhScrub` is "to confirm against the prototype": the specification gives reference expressions only.
- The detailed corpus (input → output cases) is in the "References" tab, which was not provided with the translated export.
- The values 10 and 2 of `PhThrottle` are a proposal, not measured (Q15).
- When the prototype and a rule of this doc differ, which one is authoritative is to be asked of the user.
- Which module calls `PhHttp.message` for the app's network calls (the specification says the convention "also serves" them) is not stated.
