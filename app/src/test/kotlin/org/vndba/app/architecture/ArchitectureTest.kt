package org.vndba.app.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Architecture tests 2 to 12 on the project itself (QUAL-1). Each test also asserts that what its rule looks at
 * exists, so that a rule cannot pass because its scope is empty. The rules fail on violating samples in
 * [ArchitectureRulesViolationsTest] (QUAL-7). Test 1, the module edges, is the Gradle task `checkModuleGraph`.
 */
class ArchitectureTest {
    private val scope = Konsist.scopeFromProject()

    private fun assertNone(violations: List<String>) = assertTrue("Violations:\n" + violations.joinToString("\n"), violations.isEmpty())

    private fun assertFound(
        what: String,
        count: Int,
    ) = assertTrue("The scope of this rule is empty: no $what", count > 0)

    @Test
    fun theProjectSourcesAreFoundAndTheTestsAreNot() {
        val files = ArchitectureRules.productionFiles(scope)
        assertFound("production file", files.size)
        assertEquals(emptyList<String>(), files.map { it.path }.filter { "/src/test/" in it.replace('\\', '/') })
        assertEquals(
            setOf("app", "core", "data", "domain", "feature", "support"),
            files.mapNotNull { ArchitectureRules.rootOf(it.path) }.toSet(),
        )
    }

    // Test 2
    @Test
    fun coreContainsNothingNamedAfterVndb() {
        assertFound(":core file", ArchitectureRules.filesOfRoot(scope, "core").size)
        assertNone(ArchitectureRules.coreIsGeneric(scope))
    }

    // Test 3
    @Test
    fun roomAnnotationsAreOnlyInTheirModules() {
        assertFound("@Entity", ArchitectureRules.classesOf(scope).count { it.hasAnnotationWithName("Entity") })
        assertFound("@Database", ArchitectureRules.classesOf(scope).count { it.hasAnnotationWithName("Database") })
        assertFound("@Dao", ArchitectureRules.interfacesOf(scope).count { it.hasAnnotationWithName("Dao") })
        assertNone(ArchitectureRules.roomAnnotationsAreInTheirModules(scope))
    }

    // Test 4
    @Test
    fun everyEntityIsListedInTheDatabase() {
        assertFound("@Entity", ArchitectureRules.classesOf(scope).count { it.hasAnnotationWithName("Entity") })
        assertNone(ArchitectureRules.everyEntityIsInTheDatabase(scope))
    }

    // Test 5
    @Test
    fun noEntityOrDaoIsInternal() {
        assertFound("@Entity", ArchitectureRules.classesOf(scope).count { it.hasAnnotationWithName("Entity") })
        assertNone(ArchitectureRules.entitiesAndDaosAreNotInternal(scope))
    }

    // Test 6
    @Test
    fun everyTextFieldUsesATextFieldState() {
        assertFound("TextFieldState", ArchitectureRules.productionFiles(scope).count { "TextFieldState" in it.text })
        assertNone(ArchitectureRules.textFieldsUseATextFieldState(scope))
    }

    // Test 7
    @Test
    fun noComposableTakesAViewModel() {
        assertFound("composable", ArchitectureRules.composablesOf(scope).size)
        assertNone(ArchitectureRules.noViewModelParameter(scope))
    }

    // Test 8
    @Test
    fun koinViewModelIsCalledOnlyInRoutes() {
        assertFound("*Route function", ArchitectureRules.routesOf(scope).size)
        assertTrue(
            "No Route calls koinViewModel, so the rule has nothing to allow",
            ArchitectureRules.routesOf(scope).any { "koinViewModel" in it.text },
        )
        assertNone(ArchitectureRules.koinViewModelOnlyInRoutes(scope))
    }

    // Test 9
    @Test
    fun uiStatesAreImmutable() {
        assertFound("*UiState class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("UiState") })
        assertNone(ArchitectureRules.uiStatesAreImmutable(scope))
    }

    // Test 10
    @Test
    fun viewModelsExposeAUiStateFlow() {
        assertFound("*ViewModel class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("ViewModel") })
        assertNone(ArchitectureRules.viewModelsExposeAUiStateFlow(scope))
    }

    // Test 11
    @Test
    fun viewModelsNeverUpdateWithCopy() {
        assertFound("*ViewModel class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("ViewModel") })
        assertNone(ArchitectureRules.noUpdateCopyInViewModels(scope))
    }

    // Test 12
    @Test
    fun everyDataModuleHasARepositoryAndADataSource() {
        assertFound(":data module", ArchitectureRules.dataModulesOf(scope).size)
        assertNone(ArchitectureRules.dataModulesHaveARepositoryAndADataSource(scope))
    }

    // Test 13
    @Test
    fun theIoDispatcherObjectIsUsedOnlyByAppDispatchers() {
        assertTrue(
            "No file defines AppDispatchers with Dispatchers.IO, so the rule has nothing to allow",
            ArchitectureRules.productionFiles(scope).any { it.name == "AppDispatchers" && "Dispatchers.IO" in it.text },
        )
        assertNone(ArchitectureRules.noDirectIoDispatcher(scope))
    }

    // Test 14
    @Test
    fun viewModelScopeAlwaysHasAnExceptionHandler() {
        assertTrue(
            "No ViewModel uses viewModelScope, so the rule looks at nothing",
            ArchitectureRules.classesOf(scope).any { it.name.endsWith("ViewModel") && "viewModelScope" in it.text },
        )
        assertNone(ArchitectureRules.viewModelScopeAlwaysHasAHandler(scope))
    }

    // Test 15 (L2-I5)
    @Test
    fun authorizationHeaderIsWrittenOnlyByTheVndbClient() {
        assertTrue(
            "The VNDB client does not write the header, so the rule has nothing to allow",
            ArchitectureRules.productionFiles(scope).any {
                ArchitectureRules.moduleOf(it.path) == "support/vndbclient" && "HttpHeaders.Authorization" in it.text
            },
        )
        assertNone(ArchitectureRules.authorizationHeaderWrittenOutsideTheVndbClient(scope))
    }

    // Test 16 (API-CLI-12)
    @Test
    fun noHttpBodyLogging() {
        assertTrue(
            "No file configures the HTTP log, so the rule looks at nothing",
            ArchitectureRules.productionFiles(scope).any { "HttpLogLevel" in it.text },
        )
        assertNone(ArchitectureRules.httpBodyLoggingUses(scope))
    }

    // Test 17 (L2-I16)
    @Test
    fun dtoStaysInTheRemotePackage() {
        assertTrue(
            "No :data module has a DTO in its remote package, so the rule looks at nothing",
            ArchitectureRules.classesOf(scope).any { it.name.endsWith("Dto") && "/remote/" in it.path.replace('\\', '/') },
        )
        assertNone(ArchitectureRules.dtoOutsideTheRemotePackage(scope))
    }

    // Test 18 (ARCH-DATA-15, L3-I22)
    @Test
    fun noReadQueryUsesSelectStar() {
        assertTrue(
            "No :data module has a @Query, so the rule looks at nothing",
            ArchitectureRules.interfacesOf(scope).any { dao -> dao.hasAnnotationWithName("Dao") && dao.functions().any { it.hasAnnotationWithName("Query") } },
        )
        assertNone(ArchitectureRules.noReadQueryUsesSelectStar(scope))
    }

    // Test 19 (ARCH-MOD-12, L3-I23)
    @Test
    fun dataSourcesAreInternalAndNamedAfterTheirSource() {
        assertFound("*DataSource class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("DataSource") })
        assertNone(ArchitectureRules.dataSourcesAreInternalAndNamedAfterTheirSource(scope))
    }

    // Test 20 (ARCH-DATA-16, L3-I24)
    @Test
    fun dataSourcesDoNotShareFormats() {
        assertFound("*DatabaseDataSource class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("DatabaseDataSource") })
        assertFound("*RemoteDataSource class", ArchitectureRules.classesOf(scope).count { it.name.endsWith("RemoteDataSource") })
        assertNone(ArchitectureRules.dataSourcesDoNotShareFormats(scope))
    }

    // Test 21 (TEST-13)
    @Test
    fun unitTestsGetTheirClassesFromKoin() {
        assertFound("unit test file", ArchitectureRules.unitTestFiles(scope).size)
        // Not a list to maintain: the rule finds the classes itself, new ones included. This sample has one class per way
        // of finding them, and proves that the rule sees them: with an empty set it would accept everything.
        val expected = setOf("VnListRepository", "LogInUseCase", "AppViewModel", "SessionRemoteDataSource", "VndbApi")
        assertEquals("The rule does not see these classes", emptySet<String>(), expected - ArchitectureRules.classesDefinedInKoin(scope))
        assertNone(ArchitectureRules.classesOfKoinBuiltByHandInUnitTests(scope))
    }

    // Test 22 (ARCH-STATE-8)
    @Test
    fun noChannelLiveDataOrSharedFlow() {
        assertFound("file with a StateFlow", ArchitectureRules.productionFiles(scope).count { "StateFlow" in it.text })
        assertNone(ArchitectureRules.forbiddenStreams(scope))
    }

    // Test 23 (TEL-2, LT-I13)
    @Test
    fun onlyOneModuleImportsPostHog() {
        assertTrue(
            "No file imports PostHog, so the rule has nothing to allow",
            ArchitectureRules.productionFiles(scope).any { file -> file.imports.any { it.name.startsWith("com.posthog.") } },
        )
        assertNone(ArchitectureRules.postHogImportsOutsideItsModule(scope))
    }

    // Test 24 (UI-12)
    @Test
    fun coloursComeFromTheTokens() {
        assertFound("colour primitive", ArchitectureRules.colorPrimitivesOf(scope).size)
        assertNone(ArchitectureRules.colorsOutsideTheTokens(scope))
    }

    // Test 25 (ARCH-STATE-24)
    @Test
    fun theUiHasItsOwnTypes() {
        assertFound("UI file", ArchitectureRules.uiFilesOf(scope).size)
        assertNone(ArchitectureRules.dataTypesInTheUi(scope))
        val known = ArchitectureRules.dataTypesInTheUi(scope, allowedFiles = emptySet()).map { it.replace('\\', '/') }
        for (file in ArchitectureRules.uiFilesWithDataTypes) {
            assertTrue("$file no longer needs its exception, remove it", known.any { "$file:" in it })
        }
    }

    // Test 26 (ARCH-STATE-11, ARCH-STATE-13)
    @Test
    fun theUiNeverFormats() {
        assertTrue(
            "No file uses :domain:vnformatting, so the rule looks at nothing",
            ArchitectureRules.productionFiles(scope).any { file -> file.imports.any { it.name.startsWith("org.vndba.domain.vnformatting.") } },
        )
        assertNone(ArchitectureRules.formattingInTheUi(scope))
    }
}
