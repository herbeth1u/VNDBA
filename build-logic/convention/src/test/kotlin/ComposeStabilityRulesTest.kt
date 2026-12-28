import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The report texts below were written by the Compose compiler of Kotlin 2.5.0 on the skeleton. */
class ComposeStabilityRulesTest {
    private val composables =
        """
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun org.vndba.feature.vnlist.VnListRoute(
          key: VnListKey
          stable modifier: Modifier? = @static <expression>
        )
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun org.vndba.feature.vnlist.VnListScreen(
          uiState: VnListUiState
          stable onToggleSort: Function0<Unit>
          stable modifier: Modifier? = @static <expression>
        )
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun org.vndba.feature.vnlist.Preview()
        """.trimIndent()

    private val classes =
        """
        stable class org.vndba.feature.vnlist.VnListKey {
          stable val heading: String
          <runtime stability> = Stable
        }
        stable class org.vndba.feature.vnlist.VnListUiState {
          stable val heading: String
          stable val titles: ImmutableList<String>
          <runtime stability> =
        }
        unstable class org.vndba.feature.vnlist.VnListViewModel {
          runtime val key: VnListKey
          <runtime stability> = Unstable
        }
        """.trimIndent()

    private fun check(
        composables: String = this.composables,
        classes: String = this.classes,
        declared: Set<String> = emptySet(),
    ) = ComposeStabilityRules.check(composables, classes, declared)

    @Test
    fun theReportOfTheSkeletonPasses() {
        val result = check()
        assertEquals(emptyList<String>(), result.violations)
        assertEquals(emptyList<String>(), result.incomplete)
    }

    @Test
    fun aViewModelClassIsNotCheckedBecauseItIsNeverAParameter() {
        assertEquals(emptyList<String>(), check().violations)
    }

    @Test
    fun aListParameterFailsBecauseItHasNoPrefix() {
        // Measured: the compiler writes no prefix for List<String>.
        val faulty = composables.replace("stable onToggleSort", "items: List<String>\n  stable onToggleSort")
        val violation = check(composables = faulty).violations.single()
        assertTrue(violation, "items: List<String>" in violation && "ARCH-STATE-12" in violation)
    }

    /** Measured on the design system: no prefix when the class of the elements is declared in another file. */
    private fun checkItems(type: String, declared: Set<String> = emptySet()): ComposeStabilityRules.Result =
        check(
            composables = composables.replace("stable onToggleSort", "items: $type\n  stable onToggleSort"),
            declared = declared,
        )

    @Test
    fun anImmutableListOfAStableClassOfTheModulePasses() {
        for (type in listOf("ImmutableList<VnListKey>", "ImmutableList<VnListKey>?", "ImmutableList<ImmutableList<VnListKey?>>")) {
            val result = checkItems(type)
            assertEquals(type, emptyList<String>(), result.violations)
            assertEquals(type, emptyList<String>(), result.incomplete)
        }
    }

    @Test
    fun anImmutableListOfAnElementThatIsNotStableFails() {
        for (type in listOf("ImmutableList<VnListViewModel>", "ImmutableList<List<String>>", "ImmutableList<Unknown>")) {
            val violation = checkItems(type).violations.single()
            assertTrue(violation, "items: $type" in violation && "ARCH-STATE-12" in violation)
        }
    }

    @Test
    fun anImmutableListOfAClassThatTheIncrementalReportLacksIsIncomplete() {
        val result = checkItems("ImmutableList<VnListRow>", declared = setOf("VnListRow"))
        assertEquals(emptyList<String>(), result.violations)
        assertEquals(1, result.incomplete.size)
    }

    private val valueReturningComposable =
        """
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun org.vndba.domain.designsystem.asString(
          stable <this>: UiText
        ): String
        """.trimIndent()

    @Test
    fun theReturnTypeLineOfAComposableThatReturnsAValueIsNotAParameter() {
        // Measured on the design system: the report closes such a function with `): String`, not `)`.
        val result = check(composables = composables + "\n" + valueReturningComposable)
        assertEquals(emptyList<String>(), result.violations)
    }

    @Test
    fun aListParameterOfAComposableThatReturnsAValueStillFails() {
        val faulty = valueReturningComposable.replace("stable <this>: UiText", "items: List<String>")
        val violation = check(composables = faulty).violations.single()
        assertTrue(violation, "items: List<String>" in violation && "ARCH-STATE-12" in violation)
    }

    @Test
    fun anUnstableParameterFails() {
        val faulty = composables.replace("stable onToggleSort", "unstable entity: SampleVnEntity\n  stable onToggleSort")
        val violation = check(composables = faulty).violations.single()
        assertTrue(violation, "is unstable" in violation)
    }

    @Test
    fun aRestartableComposableThatIsNotSkippableFails() {
        val faulty = composables.replace("restartable skippable scheme(\"[androidx.compose.ui.UiComposable]\") fun org.vndba.feature.vnlist.Preview()", "restartable scheme(\"[androidx.compose.ui.UiComposable]\") fun org.vndba.feature.vnlist.Preview()")
        val violation = check(composables = faulty).violations.single()
        assertTrue(violation, "Preview is restartable but not skippable" in violation)
    }

    @Test
    fun aUiStateReportedUnstableFails() {
        val faulty = classes.replace("stable class org.vndba.feature.vnlist.VnListUiState", "unstable class org.vndba.feature.vnlist.VnListUiState")
        // Two findings: the class itself, and the Screen parameter that uses it.
        val violations = check(classes = faulty).violations
        assertEquals(2, violations.size)
        assertTrue(violations.toString(), violations.any { "VnListUiState is reported unstable" in it })
        assertTrue(violations.toString(), violations.any { "uiState: VnListUiState" in it })
    }

    @Test
    fun aTypeOfTheModuleThatTheIncrementalReportLacksIsIncompleteNotAViolation() {
        val partial = "stable class org.vndba.feature.vnlist.VnListUiState {\n  <runtime stability> = \n}"
        val result = check(classes = partial, declared = setOf("VnListKey"))
        assertEquals(emptyList<String>(), result.violations)
        assertEquals(1, result.incomplete.size)
        assertTrue(result.incomplete.single(), "key: VnListKey" in result.incomplete.single())
    }

    @Test
    fun aTypeThatIsNotInTheReportNorInTheSourcesFails() {
        val result = check(classes = "", declared = emptySet())
        assertEquals(2, result.violations.size)
    }

    @Test
    fun declaredTypesFindsClassesObjectsAndInterfaces() {
        val source = "data class A(val x: Int)\nenum class B { X }\nobject C\ninterface D\nfun e() {}"
        assertEquals(setOf("A", "B", "C", "D"), ComposeStabilityRules.declaredTypes(source))
    }
}
