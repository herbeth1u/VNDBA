package org.vndba.app.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Gate G5 (QUAL-7) for architecture test 27, as [ArchitectureRulesViolationsTest] does for the others. */
class FrozenStateRuleTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val feature = "feature/lists/src/main/kotlin"

    /** [files] maps a path to its source text. */
    private fun sample(vararg files: Pair<String, String>): KoScope {
        val root = folder.newFolder()
        files.forEach { (path, text) -> File(root, path).apply { parentFile.mkdirs() }.writeText(text) }
        return Konsist.scopeFromExternalDirectory(root.absolutePath)
    }

    @Test
    fun aViewModelWhoseSourceIsNotGuardedFails() {
        val bad =
            sample(
                "$feature/BadViewModel.kt" to
                    """
                    class BadViewModel {
                        // readReporting() in a comment is ignored
                        val uiState = repository.entries.stateIn(viewModelScope + exceptionHandler, started, initial)
                    }
                    """.trimIndent(),
            )
        val violations = ArchitectureRules.viewModelsThatCanFreeze(bad)
        assertEquals("$violations", 1, violations.size)
        assertTrue("ARCH-STATE-25" in violations.single())
    }

    @Test
    fun aViewModelWhoseSourceIsGuardedPasses() {
        val good =
            sample(
                "$feature/GoodViewModel.kt" to
                    "class GoodViewModel { val uiState = repository.entries.readReporting(errorReporter, retries).stateIn(scope, started, initial) }",
                "$feature/OtherViewModel.kt" to
                    "class OtherViewModel { val uiState = repository.config.orDefaultReporting(errorReporter, x).stateIn(scope, started, initial) }",
                "$feature/NoStateViewModel.kt" to "class NoStateViewModel { fun f() = Unit }",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.viewModelsThatCanFreeze(good))
    }
}
