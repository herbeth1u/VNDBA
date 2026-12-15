import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gate G5 for the scanner step (rules side): a clean run passes, and each way the scanner can report a problem, or
 * fail to scan, is a violation. The log lines are the messages of fdroidserver 2.4.6 (`scanner.py`).
 */
class ScannerRulesTest {
    private val scanning = ScannerRules.scanLines.joinToString("\n")
    private val cleanLog = "$scanning\n"

    @Test
    fun aCleanRunPasses() {
        assertEquals(emptyList<String>(), ScannerRules.check(0, "{}\n", cleanLog))
    }

    @Test
    fun aNonZeroExitCodeFails() {
        val violations = ScannerRules.check(1, "{}", cleanLog)
        assertTrue(violations.toString(), violations.single().contains("exited with code 1"))
    }

    @Test
    fun aFoundProblemsLineFailsEvenWithExitCodeZero() {
        val log = "$cleanLog\nFound 1 problems in app-release-unsigned.apk\n"
        val violations = ScannerRules.check(0, "{}", log)
        assertTrue(violations.toString(), violations.single().contains("reports problems"))
    }

    @Test
    fun theSingularFormOfTheProblemLineFails() {
        val violations = ScannerRules.check(0, "{}", "$cleanLog\nFound 1 problem in x.apk\n")
        assertTrue(violations.toString(), violations.any { "reports problems" in it })
    }

    @Test
    fun anEmptyJsonPassesBecauseThatIsWhatTheScannerPrintsInApkMode() {
        assertEquals(emptyList<String>(), ScannerRules.check(0, "", cleanLog))
        assertEquals(emptyList<String>(), ScannerRules.check(0, "\n", cleanLog))
    }

    @Test
    fun aMalformedJsonFails() {
        assertTrue(ScannerRules.check(0, "{\"a\": ", cleanLog).single().contains("not empty and not '{}'"))
    }

    @Test
    fun aJsonThatHoldsAnEntryFails() {
        val json = """{"org.vndba.app": {"1": {"errors": [["x", "y"]], "warnings": [], "infos": []}}}"""
        assertTrue(ScannerRules.check(0, json, cleanLog).single().contains("not empty and not '{}'"))
    }

    @Test
    fun aRunThatDidNotScanFails() {
        val violations = ScannerRules.check(0, "{}", "")
        assertEquals(violations.toString(), ScannerRules.scanLines.size, violations.size)
        assertTrue(violations.all { "may not have run" in it })
    }

    @Test
    fun aRunThatOnlyStartedTheClassScanFails() {
        val violations = ScannerRules.check(0, "{}", ScannerRules.scanLines.first())
        assertTrue(violations.toString(), violations.single().contains("extra signing blocks"))
    }

    @Test
    fun aPythonTracebackFails() {
        val log = "$cleanLog\nTraceback (most recent call last):\n  File \"x.py\", line 1\n"
        assertTrue(ScannerRules.check(0, "{}", log).single().contains("traceback"))
    }

    @Test
    fun everyViolationIsReportedAtOnce() {
        val violations = ScannerRules.check(1, "oops", "Found 3 problems in x.apk\nTraceback (most recent call last):")
        // exit code, json, problems, traceback, and the two missing scan lines.
        assertEquals(violations.toString(), 6, violations.size)
    }
}
