package org.vndba.app.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * LE-I2: the filter of the workflow `instrumented-tests` names an annotation of `:core:uitesting`. The first test runs
 * the rule on the project; the others run it on faulty and on correct samples, written outside the project and read with
 * the external-directory scope (gate G5, QUAL-7).
 */
class MinSdkTestFilterTest {
    @get:Rule
    val folder = TemporaryFolder()

    // The working directory of a unit test is `app/`.
    private val workflow = File("../.github/workflows/instrumented-tests.yml")

    private fun sample(declaration: String): KoScope {
        val root = folder.newFolder()
        File(root, "core/uitesting/src/main/kotlin/A.kt")
            .apply { parentFile?.mkdirs() }
            .writeText("package org.a\n\n$declaration\n")
        return Konsist.scopeFromExternalDirectory(root.absolutePath)
    }

    private fun filterOn(annotation: String): String = "filter: -Pandroid.testInstrumentationRunnerArguments.annotation=$annotation\n"

    private fun assertOneViolation(
        violations: List<String>,
        text: String,
    ) {
        assertEquals(violations.joinToString("\n"), 1, violations.size)
        assertTrue(violations.toString(), text in violations.single())
    }

    @Test
    fun theFilterOfTheWorkflowNamesAnAnnotationOfTheProject() {
        assertEquals(emptyList<String>(), MinSdkTestFilter.violations(workflow.readText(), Konsist.scopeFromProject()))
    }

    @Test
    fun aFilterOnAnAnnotationThatExistsPasses() {
        val scope = sample("annotation class Marked")

        assertEquals(emptyList<String>(), MinSdkTestFilter.violations(filterOn("org.a.Marked"), scope))
    }

    @Test
    fun aFilterOnAnUnknownAnnotationFails() {
        val scope = sample("annotation class Marked")

        assertOneViolation(MinSdkTestFilter.violations(filterOn("org.a.Renamed"), scope), "org.a.Renamed")
    }

    @Test
    fun aFilterOnAClassThatIsNotAnAnnotationFails() {
        val scope = sample("class Marked")

        assertOneViolation(MinSdkTestFilter.violations(filterOn("org.a.Marked"), scope), "org.a.Marked")
    }

    @Test
    fun aWorkflowWithoutAFilterFails() {
        val scope = sample("annotation class Marked")

        assertOneViolation(MinSdkTestFilter.violations("filter: ''\n", scope), "0 annotation filters")
    }

    @Test
    fun aWorkflowWithTwoFiltersFails() {
        val scope = sample("annotation class Marked")
        val twoFilters = filterOn("org.a.Marked") + filterOn("org.a.Marked")

        assertOneViolation(MinSdkTestFilter.violations(twoFilters, scope), "2 annotation filters")
    }
}
