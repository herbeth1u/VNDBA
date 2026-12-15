/**
 * `QUAL-9` and `FDR-5` as a pure function: what makes a run of `fdroid scanner` on the release APK a failure.
 *
 * Facts from fdroidserver 2.4.6 (`scanner.py`, and a real run on a GitHub Actions runner on 2026-12-15):
 * - In APK mode the problems found by `scan_binary` are only logged ("Found N problems in <apk>", level CRITICAL) and
 *   counted. They are not added to the JSON. The JSON of an APK scan is empty (measured: nothing on stdout, exit code
 *   0), and `{}` is accepted too. JSON `errors` exist for source scans only.
 * - The exit code is non-zero only with `--exit-code`.
 * - The two lines "Scanning APK with dexdump ..." and "Scanning APK for extra signing blocks." are logged at INFO, which
 *   the run shows with `--verbose`. They prove that the scan really ran, so an empty run cannot pass (QUAL-6 reasoning).
 *
 * So the verdict uses all three outputs: the exit code, the JSON on stdout and the log on stderr.
 */
object ScannerRules {
    private val problemLine = Regex("""Found\s+[1-9]\d*\s+problems?\s+in""", RegexOption.IGNORE_CASE)
    private val traceback = Regex("""Traceback \(most recent call last\)""")

    /** Logged by `scan_binary` before it counts anything. Both must appear, or the scan did not happen. */
    val scanLines =
        listOf(
            "Scanning APK with dexdump for known non-free classes.",
            "Scanning APK for extra signing blocks.",
        )

    /** What is wrong with a run of the scanner (empty when nothing is). [json] is stdout, [log] is stderr. */
    fun check(
        exitCode: Int,
        json: String,
        log: String,
    ): List<String> {
        val violations = mutableListOf<String>()
        if (exitCode != 0) {
            violations += "The scanner exited with code $exitCode (QUAL-9)"
        }
        val trimmedJson = json.trim()
        if (trimmedJson.isNotEmpty() && trimmedJson != "{}") {
            violations += "The scanner JSON is not empty and not '{}': ${trimmedJson.take(MAX_SHOWN)} (QUAL-9)"
        }
        problemLine.find(log)?.let { violations += "The scanner log reports problems: '${it.value.trim()}...' (QUAL-9)" }
        if (traceback.containsMatchIn(log)) {
            violations += "The scanner log holds a Python traceback (QUAL-9)"
        }
        scanLines.filter { it !in log }.forEach {
            violations += "The scanner log lacks '$it': the scan may not have run (QUAL-9)"
        }
        return violations
    }

    private const val MAX_SHOWN = 200
}
