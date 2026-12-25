import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules of `checkInstrumentedTestResults` on the text of the reports (LE-I1). */
class InstrumentedTestRulesTest {
    @Test
    fun testsAreCountedOverEveryReport() {
        val reports =
            listOf(
                """<testsuite><testcase name="a" /><testcase name="b"><failure>no</failure></testcase></testsuite>""",
                """<testsuites><testsuite><testcase name="c" /></testsuite></testsuites>""",
            )

        assertEquals(3, InstrumentedTestRules.executedTests(reports))
        assertEquals(emptyList<String>(), InstrumentedTestRules.check(reports))
    }

    @Test
    fun aSkippedTestIsNotCounted() {
        val report = """<testsuite><testcase name="a" /><testcase name="b"><skipped /></testcase></testsuite>"""

        assertEquals(1, InstrumentedTestRules.executedTests(listOf(report)))
    }

    @Test
    fun noReportIsAViolation() {
        val violations = InstrumentedTestRules.check(emptyList())

        assertEquals(violations.toString(), 1, violations.size)
        assertTrue(violations.toString(), "No TEST-*.xml report" in violations.single())
    }
}
