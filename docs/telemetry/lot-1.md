# Telemetry lot 1 (T1): masking of error messages and network errors

Purpose: specify `PhScrub`, `PhHttp` and `PhThrottle`, the three pure bricks that mask exception messages, normalise HTTP error messages and limit the volume of reports.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

## Identification
- Needs: L0. Base: `v5`.
- Consumes: the parameters `MESSAGE_MAX_CHARS`, `API_MESSAGE_MAX_CHARS`, `THROTTLE_MAX_PER_PROCESS` and `THROTTLE_MAX_PER_FINGERPRINT` and the invariants `TEL-I3` and `TEL-I7` of the [foundation](00-foundation.md).
- Exposes: the three objects below, used by lot 3 (`PhScrub`, `PhThrottle`) and by the code that builds HTTP errors (`PhHttp`).
- Risk: low. The most delicate point is the order of the masking rules, which is frozen below.

## Scope
In: `PhScrub`, `PhHttp`, `PhThrottle` and their tests, as pure Kotlin without any PostHog type. Nothing calls them yet, so the lot changes no visible behaviour.
Out: the PostHog adapter (lot 3), the consent (lot 2), the remote configuration (lot 5).

## Modules touched
`:core:logging` only, package `<root>.core.logging.scrub`. It depends on no PostHog type in this lot. The Konsist rule of `ARCH-DEP-3` looks at the names below the root package of the app, which is ignored: the rule is about the module being generic.

## Rules applied
`ARCH-DEP-3` (generic `:core`), `TEL-5` (raw messages, defensive masking), `TEL-12` (volume guard), `QUAL-8` (test stack).

## Exposes
```kotlin
object PhScrub {
    /** Masks an exception message. null -> null. Rules 1 to 9 below. */
    fun message(raw: String?, maxChars: Int = 300): String?
    /** Masks a URL (host kept; path, query and credentials masked). */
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

## Specification

### `PhScrub.message(raw, maxChars)`: rules, frozen order
Status: Decided.

`null` returns `null`. Otherwise rules 1 to 9 are applied in this order, each on the result of the previous one. A negative `maxChars` equals 0.

| N | Rule | Effect |
|---|---|---|
| 1 | The message contains `JSON input:` | everything after the marker is removed: `…JSON input: <redacted>` |
| 2 | `element with name '…'` | the name becomes `<redacted>` between the same quotes |
| 3 | First `{` or `[` followed (spaces allowed) by `"`, `{` or `[` | from the `{` or `[` to the end of the message: `<json>` |
| 4 | A JWT (`eyJ….….…`) | `<redacted>` |
| 5a | `Authorization:` or `Proxy-Authorization:` | `Authorization: <redacted>` (up to the end of the line) |
| 5b | `Bearer` or `Token` followed by 8 or more token characters | the word is kept, the token becomes `<redacted>` |
| 5c | `access_token=`, `api_key=`, `token=`, `password=`, `secret=` | the value becomes `<redacted>` |
| 6 | A `http(s)://…` URL | replaced by `maskUrl(URL)` |
| 7 | An e-mail address | `<email>` |
| 8 | A run of 20 or more characters made of letters, digits, `_` or `-` | `<redacted>` |
| 9 | Truncation | `take(maxChars)` |

Starting expressions, Recommended. The corpus tests below decide: a rule is correct when the corpus passes.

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

The result is idempotent: `message(message(x)) == message(x)`.

### `maskUrl` and `maskPath`
1. Split `scheme://[credentials@]host[:port][/path][?query][#fragment]`.
2. Remove the credentials (`user:pw@`) and the fragment. Keep scheme, host and port.
3. Path: for each non-empty segment, if it contains a digit it becomes `<id>`; otherwise if it has 20 or more characters it becomes `<redacted>`; otherwise it is unchanged. Intended effect: `v1` becomes `<id>`.
4. A query becomes `?<query>`: its content is never kept.
5. `maskPath` returns the path of step 3 without host or query (never empty: at least `/`). An input without a scheme is treated as a path, with its query removed.

### `PhScrub.exceptionList`
Applies only to the `value` field of each entry of `$exception_list`, hence to the whole cause chain. `type`, `mechanism` and frames are not modified (frame names are not masked).

### `PhHttp`
- `message`: `"HTTP $status for ${method.uppercase()} ${PhScrub.maskPath(url)}"`, followed by `": $apiMessage"` when `apiMessage` is not empty. Never a body, a query or a host.
- `apiMessage(contentType, body)`:
  1. a null or blank body gives `null`;
  2. the media type is `contentType` before `;`, in lowercase;
  3. `text` or `text/plain` gives the first non-empty line (the VNDB API answers `text`, not `text/plain`);
  4. `application/json` or `*+json` gives the first string value among the keys `error`, `message`, `detail`, in this order; an object or an array is ignored; invalid JSON gives `null`;
  5. any other type, `text/html` included, gives `null`;
  6. the result goes through `PhScrub.message(…, API_MESSAGE_MAX_CHARS)` and is `null` when empty.
- JSON is decoded with `kotlinx.serialization`, already in the project.

### `PhThrottle.allow`
1. `fatal` gives `true` and counts nothing.
2. Sampling: if `random >= sampleRate` the answer is `false` and nothing is counted. `sampleRate` is bounded to [0.0, 1.0].
3. If the accepted total is `maxPerProcess` or more, the answer is `false`.
4. If the counter of the fingerprint is `maxPerFingerprint` or more, the answer is `false`.
5. Otherwise the total and the fingerprint counter are incremented and the answer is `true`. A refusal increments nothing. Counters are in memory, per instance, behind `synchronized`. The values 10 and 2 are a proposal (`TEL-12`).

### Accepted residual leaks
Status: Decided (`TEL-5`).

A search term in a path without a digit or 20 characters (`/search/word`); an API sentence that repeats a quoted input; one character of some `kotlinx` messages; local file paths; messages of third-party exceptions outside the rules; frame names. Known side effect: any word of 20 letters or more (for example `IllegalStateException`) becomes `<redacted>` in the message; the `type` stays readable.

## Steps
1. Read the repository (modules, JSON library, test conventions). Create `:core:logging` if it does not exist, otherwise add the `scrub` package to it.
2. `PhScrub`: one `Regex` compiled once per rule; `message` applies rules 1 to 9 in the order of the table. Then `maskUrl`, `maskPath`, `exceptionList`.
3. `PhHttp`: `message` and `apiMessage`.
4. `PhThrottle`: counters behind a `synchronized`.
5. Tests below. The corpus lives in `ScrubCorpus.kt` (a list of input and output pairs) shared by the tests.
6. KDoc on every public function (rules, examples).
7. Check by text search that nothing outside `:core:logging` references these objects and that no `com.posthog` import exists.

## Tests
Files: `PhScrubTest`, `PhHttpTest`, `PhThrottleTest`, `ScrubCorpus`. Pure JUnit.

- Corpus: at least 25 pairs, with at least one case per rule 1 to 9 and one combined case. Each pair passes `PhScrub.message(input) == output` and `message(output) == output`.
- Length: `message(x, n).length <= n` for every `x` of the corpus and `n` in {0, 1, 50, 300, 1000}.
- Zero leak: no result of the corpus contains the original sensitive value (token, e-mail, identifier, JSON).
- `PhThrottle`: sequences with an injected `random`; 100 threads on a cap of 10 give exactly 10 `true`.

| Edge case | Expected behaviour |
|---|---|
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
| `PhThrottle`: `sampleRate` at or below 0, or at or above 1 | bounded to 0.0 or 1.0 |
| `PhThrottle`: fatal while the cap is reached | `true` |

## Acceptance criteria
- The tests of the three classes pass, with the build and the guards of the repository.
- Corpus: zero leak, idempotence verified, length bounded.
- Text search: no `com.posthog` import in `:core:logging`; no reference to `PhScrub`, `PhHttp` or `PhThrottle` outside `:core:logging` and its tests.
- `TEL-I3` and `TEL-I7` are covered at unit level (the integration level is in lot 3).

## Open points
- The values 10 and 2 of `PhThrottle` are a proposal (`TEL-12`).
- Which module calls `PhHttp.message` when the app builds an HTTP error for `capture`: to settle with the VNDB client of lot L2 (`API-CLI-13`).
