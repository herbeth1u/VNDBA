package org.vndba.app.architecture

import com.lemonappdev.konsist.api.container.KoScope

/**
 * The rule behind the job `instrumented-tests-min-sdk` (LE-I2, QUAL-10): the workflow filters on one annotation, and
 * `:core:uitesting` declares it. The test runner ignores a filter on an unknown annotation and runs every test. Like
 * the rules of [ArchitectureRules], it takes what it checks as an argument, so that it also runs on a faulty sample
 * (QUAL-7).
 */
object MinSdkTestFilter {
    private val filterPattern = Regex("""testInstrumentationRunnerArguments\.annotation=([\w.]+)""")

    /** The fully qualified names of the annotations that [workflow] filters on, in the order of the file. */
    fun annotationsOf(workflow: String): List<String> = filterPattern.findAll(workflow).map { it.groupValues[1] }.toList()

    fun violations(
        workflow: String,
        scope: KoScope,
    ): List<String> {
        val names = annotationsOf(workflow)
        return when {
            names.size != 1 -> {
                listOf("instrumented-tests.yml has ${names.size} annotation filters, and exactly 1 is expected (QUAL-10)")
            }

            names.single() !in declaredAnnotations(scope) -> {
                listOf(
                    "instrumented-tests.yml filters on '${names.single()}', which :core:uitesting does not declare: " +
                        "the runner would ignore the filter (QUAL-10)",
                )
            }

            else -> {
                emptyList()
            }
        }
    }

    /** The fully qualified names of the annotation classes of the production files of `:core:uitesting`. */
    private fun declaredAnnotations(scope: KoScope): List<String?> =
        ArchitectureRules
            .productionFiles(scope)
            .filter { ArchitectureRules.moduleOf(it.path) == "core/uitesting" }
            .flatMap { it.classes(includeNested = true) }
            .filter { it.hasAnnotationModifier }
            .map { it.fullyQualifiedName }
}
