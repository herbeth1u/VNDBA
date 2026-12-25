import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** The verdict on the reports of a run of the instrumented tests (QUAL-10), without Gradle, so that a unit test runs it. */
object InstrumentedTestRules {
    /** The number of `testcase` elements of [reports] that are not skipped. A failed test counts: it ran. */
    fun executedTests(reports: List<String>): Int =
        reports.sumOf { report ->
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(report.byteInputStream())
            val testCases = document.getElementsByTagName("testcase")
            (0 until testCases.length).count { index ->
                (testCases.item(index) as Element).getElementsByTagName("skipped").length == 0
            }
        }

    /** The first violation that applies, or an empty list. */
    fun check(reports: List<String>): List<String> =
        when {
            reports.isEmpty() -> listOf("No TEST-*.xml report: the instrumented tests did not run (QUAL-10)")
            executedTests(reports) == 0 ->
                listOf("The reports hold no executed test: the emulator or the filter ran nothing (QUAL-10)")
            else -> emptyList()
        }
}
