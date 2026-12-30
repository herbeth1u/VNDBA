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
 * Gate G5 for the Konsist rules (QUAL-7): each rule returns violations on a violating sample and nothing on an
 * allowed variant. The samples are written into a folder outside the project and read with the external-directory
 * scope, so that they are never part of the project scope that [ArchitectureTest] checks.
 */
class ArchitectureRulesViolationsTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** [files] maps a path such as `core/common/src/main/kotlin/A.kt` to its source text. */
    private fun sample(vararg files: Pair<String, String>): KoScope {
        val root = folder.newFolder()
        files.forEach { (path, text) -> File(root, path).apply { parentFile.mkdirs() }.writeText(text) }
        return Konsist.scopeFromExternalDirectory(root.absolutePath)
    }

    private fun assertViolations(
        violations: List<String>,
        count: Int,
        mentioning: String,
    ) {
        assertEquals(violations.joinToString("\n"), count, violations.size)
        assertTrue(violations.toString(), violations.all { mentioning in it })
    }

    private val core = "core/common/src/main/kotlin"
    private val data = "data/lists/src/main/kotlin"
    private val feature = "feature/lists/src/main/kotlin"
    private val app = "app/src/main/kotlin"

    @Test
    fun theSamplesAreSeenAsProductionSources() {
        val scope = sample("$core/A.kt" to "class A", "core/common/src/test/kotlin/B.kt" to "class B")
        assertEquals(listOf("core/common"), ArchitectureRules.productionFiles(scope).mapNotNull { ArchitectureRules.moduleOf(it.path) })
    }

    // Test 2
    @Test
    fun coreNamedAfterVndbFails() {
        val bad = sample("$core/VnId.kt" to "package org.vndba.core.vnlist\nclass VnId\nobject Vndba")
        assertViolations(ArchitectureRules.coreIsGeneric(bad), 3, "ARCH-DEP-3")
    }

    @Test
    fun genericCoreNamesPass() {
        val good = sample("$core/Strings.kt" to "package org.vndba.core.common\nclass Environment\nobject Convention")
        assertEquals(emptyList<String>(), ArchitectureRules.coreIsGeneric(good))
    }

    @Test
    fun aVnNameOutsideCoreIsAllowed() {
        val good = sample("$data/VnId.kt" to "package org.vndba.data.vnlist\nclass VnId")
        assertEquals(emptyList<String>(), ArchitectureRules.coreIsGeneric(good))
    }

    // Test 3
    @Test
    fun roomAnnotationsInTheWrongModuleFail() {
        val bad =
            sample(
                "$feature/E.kt" to "@Entity data class E(val id: Int)",
                "$feature/D.kt" to "@Dao interface D",
                "$data/Db.kt" to "@Database(entities = [], version = 1) abstract class Db",
            )
        assertViolations(ArchitectureRules.roomAnnotationsAreInTheirModules(bad), 3, "ARCH-DEP-7")
    }

    @Test
    fun roomAnnotationsInTheRightModulesPass() {
        val good =
            sample(
                "$data/E.kt" to "@Entity data class E(val id: Int)",
                "$data/D.kt" to "@Dao interface D",
                "$app/Db.kt" to "@Database(entities = [E::class], version = 1) abstract class Db",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.roomAnnotationsAreInTheirModules(good))
    }

    // Test 4
    @Test
    fun anEntityMissingFromTheDatabaseFails() {
        val bad =
            sample(
                "$data/E.kt" to "@Entity data class A(val id: Int)\n@Entity data class B(val id: Int)",
                "$app/Db.kt" to "@Database(entities = [A::class], version = 1) abstract class Db",
            )
        val violations = ArchitectureRules.everyEntityIsInTheDatabase(bad)
        assertViolations(violations, 1, "ARCH-DEP-7")
        assertTrue(violations.single(), "B is missing" in violations.single())
    }

    @Test
    fun aMissingOrDuplicatedDatabaseFails() {
        val none = sample("$data/E.kt" to "@Entity data class A(val id: Int)")
        assertViolations(ArchitectureRules.everyEntityIsInTheDatabase(none), 1, "exactly one @Database")
    }

    @Test
    fun everyEntityListedPasses() {
        val good =
            sample(
                "$data/E.kt" to "@Entity data class A(val id: Int)\n@Entity data class B(val id: Int)",
                "$app/Db.kt" to "@Database(\n    entities = [A::class, B::class],\n    version = 1,\n)\nabstract class Db",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.everyEntityIsInTheDatabase(good))
    }

    // Test 5
    @Test
    fun anInternalEntityOrDaoFails() {
        val bad = sample("$data/E.kt" to "@Entity internal data class E(val id: Int)\n@Dao internal interface D")
        assertViolations(ArchitectureRules.entitiesAndDaosAreNotInternal(bad), 2, "ARCH-DEP-7")
    }

    @Test
    fun publicEntitiesAndInternalHelpersPass() {
        val good = sample("$data/E.kt" to "@Entity data class E(val id: Int)\ninternal class Helper")
        assertEquals(emptyList<String>(), ArchitectureRules.entitiesAndDaosAreNotInternal(good))
    }

    // Test 6
    @Test
    fun aTextFieldWithoutATextFieldStateFails() {
        val bad =
            sample(
                "$feature/S.kt" to "@Composable fun S() { TextField(value = text, onValueChange = { onChange(it) }) }",
                "$feature/T.kt" to "@Composable fun T() { OutlinedTextField(text, onChange); Row(state = other) }",
                "$feature/U.kt" to "@Composable fun U() { BasicTextField(\n    value = text,\n    onValueChange = {},\n) }",
                "$feature/V.kt" to "@Composable fun V() { val query = rememberTextFieldState() }",
                "$feature/W.kt" to "class W { val text = MutableStateFlow(TextFieldValue()) }",
            )
        assertViolations(ArchitectureRules.textFieldsUseATextFieldState(bad), 5, "ARCH-STATE-3")
    }

    @Test
    fun aTextFieldWithATextFieldStatePasses() {
        val good =
            sample(
                "$feature/S.kt" to "@Composable fun S(query: TextFieldState) { TextField(label = { Text(\"a\") }, state = query) }",
                "$feature/T.kt" to "@Composable fun T(token: TextFieldState) { OutlinedSecureTextField(state = token) }",
                "$feature/U.kt" to "// TextField(value = text)\n/** rememberTextFieldState is rejected */\nclass U",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.textFieldsUseATextFieldState(good))
    }

    // Test 7
    @Test
    fun aViewModelParameterFails() {
        val bad = sample("$feature/S.kt" to "@Composable fun Screen(viewModel: ListViewModel) {}")
        assertViolations(ArchitectureRules.noViewModelParameter(bad), 1, "ARCH-STATE-10")
    }

    @Test
    fun aNonComposableMayTakeAViewModel() {
        val good =
            sample(
                "$feature/S.kt" to
                    "@Composable fun Screen(state: ListUiState) {}\nfun helper(viewModel: ListViewModel) {}",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.noViewModelParameter(good))
    }

    // Test 8
    @Test
    fun koinViewModelOutsideARouteFails() {
        val bad =
            sample(
                "$feature/S.kt" to "@Composable fun ListScreen() { val vm = koinViewModel<ListViewModel>() }",
                "$feature/P.kt" to "val shared = koinViewModel<ListViewModel>()",
            )
        assertViolations(ArchitectureRules.koinViewModelOnlyInRoutes(bad), 2, "ARCH-STATE-10")
    }

    @Test
    fun koinViewModelInARouteWithAKeyPasses() {
        val good =
            sample(
                "$feature/R.kt" to
                    """
                    import org.koin.compose.viewmodel.koinViewModel
                    @Composable
                    fun ListRoute(key: Key, viewModel: ListViewModel = koinViewModel { parametersOf(key) }) {}
                    @Composable
                    fun DetailsRoute() { val vm = koinViewModel<DetailsViewModel>() }
                    """.trimIndent(),
            )
        assertEquals(emptyList<String>(), ArchitectureRules.koinViewModelOnlyInRoutes(good))
    }

    // Test 9
    @Test
    fun aMutableOrNonDataUiStateFails() {
        val bad =
            sample(
                "$feature/U.kt" to "class AUiState(val a: Int)\ndata class BUiState(var b: Int)\ndata class CUiState(val c: Int) { var d = 1 }",
            )
        // A: not a data class. B: a var constructor parameter, which is also a var property. C: a var in the body.
        assertViolations(ArchitectureRules.uiStatesAreImmutable(bad), 4, "ARCH-STATE-7")
    }

    @Test
    fun immutableUiStatesPass() {
        val good = sample("$feature/U.kt" to "data class AUiState(val a: Int = 0)\nenum class BUiState { X, Y }")
        assertEquals(emptyList<String>(), ArchitectureRules.uiStatesAreImmutable(good))
    }

    // Test 10
    @Test
    fun aUiStateThatIsNotAStateFlowFails() {
        val bad =
            sample(
                "$feature/A.kt" to "class AViewModel { val uiState = MutableStateFlow(AUiState()) }",
                "$feature/B.kt" to "class BViewModel { val uiState: MutableStateFlow<BUiState> = MutableStateFlow(BUiState()) }",
                "$feature/C.kt" to "class CViewModel",
            )
        assertViolations(ArchitectureRules.viewModelsExposeAUiStateFlow(bad), 3, "ARCH-STATE-6")
    }

    @Test
    fun aTypedUiStateFlowPasses() {
        val good = sample("$feature/A.kt" to "class AViewModel { val uiState: StateFlow<AUiState> = flow.stateIn() }")
        assertEquals(emptyList<String>(), ArchitectureRules.viewModelsExposeAUiStateFlow(good))
    }

    // Test 11
    @Test
    fun updateWithCopyFails() {
        val bad =
            sample(
                "$feature/A.kt" to "class AViewModel { fun f() { s.update { it.copy(a = 1) } } }",
                "$feature/B.kt" to "class BViewModel { fun f() { s.update { state -> state.copy(a = 1) } } }",
                "$feature/C.kt" to "class CViewModel { fun f() { s.update {\n it.copy(a = 1)\n } } }",
            )
        assertViolations(ArchitectureRules.noUpdateCopyInViewModels(bad), 3, "ARCH-STATE-5")
    }

    @Test
    fun updateWithAValuePasses() {
        val good =
            sample(
                "$feature/A.kt" to
                    "class AViewModel { fun f() { sort.update { !it }; query.update { value }; x.update { it + 1 } } }",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.noUpdateCopyInViewModels(good))
    }

    // Test 12
    @Test
    fun aDataModuleWithoutARepositoryOrADataSourceFails() {
        val bad =
            sample(
                "data/a/src/main/kotlin/ARepository.kt" to "class ARepository",
                "data/b/src/main/kotlin/BDataSource.kt" to "class BDataSource",
                "data/c/src/main/kotlin/Other.kt" to "class Other",
            )
        val violations = ArchitectureRules.dataModulesHaveARepositoryAndADataSource(bad)
        assertEquals(violations.toString(), 4, violations.size)
        assertTrue(violations.toString(), violations.all { "ARCH-MOD-4" in it })
    }

    @Test
    fun aCompleteDataModulePasses() {
        val good = sample("$data/A.kt" to "class ARepository\nclass ADataSource")
        assertEquals(emptyList<String>(), ArchitectureRules.dataModulesHaveARepositoryAndADataSource(good))
    }

    // Test 13
    @Test
    fun theIoDispatcherObjectOutsideAppDispatchersFails() {
        val bad = sample("$app/Bad.kt" to "val dispatcher = Dispatchers.IO")
        assertViolations(ArchitectureRules.noDirectIoDispatcher(bad), 1, "ARCH-STATE-18")
    }

    @Test
    fun theIoDispatcherObjectInAppDispatchersOrInACommentPasses() {
        val good =
            sample(
                "$core/AppDispatchers.kt" to "val io = Dispatchers.IO",
                "$app/Other.kt" to "// Dispatchers.IO is not used here\nval x = 1",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.noDirectIoDispatcher(good))
    }

    // Test 14
    @Test
    fun viewModelScopeWithoutAHandlerFails() {
        val bad =
            sample(
                "$feature/BadViewModel.kt" to
                    """
                    class BadViewModel {
                        val a = viewModelScope.launch { }
                        val b = flow.stateIn(viewModelScope, started, initial)
                        val c = viewModelScope.launch(Dispatchers.Default) { }
                    }
                    """.trimIndent(),
            )
        assertViolations(ArchitectureRules.viewModelScopeAlwaysHasAHandler(bad), 3, "ARCH-STATE-19")
    }

    @Test
    fun viewModelScopeWithAnyHandlerPasses() {
        val good =
            sample(
                "$feature/GoodViewModel.kt" to
                    """
                    class GoodViewModel {
                        // viewModelScope.launch { } in a comment is ignored
                        val a = viewModelScope.launch(handler) { }
                        val b = flow.stateIn(viewModelScope + exceptionHandler, started, initial)
                        val c = CoroutineScope(viewModelScope.coroutineContext + io)
                        val d = viewModelScope.launch(myHandler + io) { }
                    }
                    class SomeRepository {
                        val e = viewModelScope.launch { }
                    }
                    """.trimIndent(),
            )
        assertEquals(emptyList<String>(), ArchitectureRules.viewModelScopeAlwaysHasAHandler(good))
    }

    // Test 15
    @Test
    fun authorizationHeaderGuardFailsOnAFileThatWritesTheHeader() {
        val bad =
            sample(
                "core/network/src/main/kotlin/A.kt" to "fun f() { header(\"Authorization\", x) }",
                "$data/B.kt" to "fun g() { headers.append(HttpHeaders.Authorization, x) }",
            )
        assertViolations(ArchitectureRules.authorizationHeaderWrittenOutsideTheVndbClient(bad), 2, "SEC-2")
    }

    @Test
    fun authorizationHeaderGuardPassesInTheVndbClientAndOnCommentLines() {
        val good =
            sample(
                "support/vndbclient/src/main/kotlin/A.kt" to "fun f() { header(\"Authorization\", x) }",
                "core/network/src/main/kotlin/B.kt" to "// header(\"Authorization\", x)\n/*\n * HttpHeaders.Authorization\n */\nclass B",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.authorizationHeaderWrittenOutsideTheVndbClient(good))
    }

    // Test 16
    @Test
    fun httpLoggingGuardFailsOnALoggingImport() {
        val bad =
            sample(
                "core/network/src/main/kotlin/A.kt" to "fun f() { level = LogLevel.BODY }",
                "core/network/src/main/kotlin/B.kt" to "import okhttp3.logging.HttpLoggingInterceptor\nclass B",
                "core/network/src/main/kotlin/C.kt" to "fun f() { level = LogLevel.ALL }",
            )
        assertViolations(ArchitectureRules.httpBodyLoggingUses(bad), 3, "API-CLI-12")
    }

    @Test
    fun httpLoggingGuardPassesOnTheHeadersLevelAndOnComments() {
        val good =
            sample(
                "core/network/src/main/kotlin/A.kt" to "fun f() { level = LogLevel.HEADERS }",
                "core/network/src/main/kotlin/B.kt" to "// LogLevel.BODY is rejected\nclass B",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.httpBodyLoggingUses(good))
    }

    // Test 17
    @Test
    fun dtoGuardFailsOnADtoOutsideTheRemotePackage() {
        val bad =
            sample(
                "data/a/src/main/kotlin/A.kt" to "fun f(): SessionDto = TODO()",
                "data/a/src/main/kotlin/B.kt" to "import kotlinx.serialization.Serializable\nclass B",
                "feature/a/src/main/kotlin/C.kt" to "@Serializable class C",
            )
        assertViolations(ArchitectureRules.dtoOutsideTheRemotePackage(bad), 3, "L2-I16")
    }

    @Test
    fun dtoGuardPassesInTheRemotePackageInSupportAndOnComments() {
        val good =
            sample(
                "data/a/src/main/kotlin/remote/A.kt" to "@Serializable class SessionDto",
                "data/a/src/main/kotlin/B.kt" to "// The Dtos are in the remote package\nclass B",
                "support/vndbmodel/src/main/kotlin/C.kt" to "@Serializable class ImageDto",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dtoOutsideTheRemotePackage(good))
    }

    @Test
    fun dtoGuardPassesForANavigationKey() {
        val good =
            sample(
                "$feature/K.kt" to
                    "import androidx.navigation3.runtime.NavKey\nimport kotlinx.serialization.Serializable\n\n@Serializable\ndata object K : NavKey",
                "$feature/D.kt" to
                    "import kotlinx.serialization.Serializable\n\n@Serializable\ndata class D(val id: String) : NavKey",
                "$feature/S.kt" to "@Serializable\nsealed interface S : NavKey",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dtoOutsideTheRemotePackage(good))
    }

    @Test
    fun dtoGuardStillFailsOnANonKeyAndOnADtoWordInAKeyFile() {
        val bad =
            sample(
                "$feature/C.kt" to "import kotlinx.serialization.Serializable\n\n@Serializable\nclass C",
                "$feature/K.kt" to "@Serializable\ndata class K(val dto: SessionDto) : NavKey",
            )
        assertViolations(ArchitectureRules.dtoOutsideTheRemotePackage(bad), 2, "L2-I16")
    }

    @Test
    fun dtoGuardPassesForTheRecordsOfADatabasePackageOfADataModule() {
        val good =
            sample(
                "data/a/src/main/kotlin/database/R.kt" to "import kotlinx.serialization.Serializable\n\n@Serializable\ninternal data class R(val id: Int)",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dtoOutsideTheRemotePackage(good))
    }

    @Test
    fun dtoGuardStillFailsOnADtoWordOrAFeatureInADatabasePackage() {
        val bad =
            sample(
                "data/a/src/main/kotlin/database/R.kt" to "@Serializable\ninternal data class R(val dto: SessionDto)",
                "feature/a/src/main/kotlin/database/S.kt" to "@Serializable\nclass S",
                "data/a/src/main/kotlin/databases/T.kt" to "@Serializable\nclass T",
            )
        assertViolations(ArchitectureRules.dtoOutsideTheRemotePackage(bad), 3, "L2-I16")
    }

    // Test 18
    @Test
    fun aSelectStarQueryFails() {
        val bad =
            sample(
                "$data/A.kt" to "@Dao interface ADao {\n    @Query(\"SELECT * FROM vn\")\n    fun all(): List<Vn>\n}",
                "$data/B.kt" to "@Dao interface BDao {\n    @Query(\"\"\"\n        select\n        * from vn\n        \"\"\")\n    fun all(): List<Vn>\n}",
            )
        assertViolations(ArchitectureRules.noReadQueryUsesSelectStar(bad), 2, "ARCH-DATA-15")
    }

    @Test
    fun anAliasedOrMixedSelectStarFails() {
        val bad =
            sample(
                "$data/A.kt" to "@Dao interface ADao {\n    @Query(\"SELECT v.* FROM vn v\")\n    fun a(): List<Vn>\n}",
                "$data/B.kt" to "@Dao interface BDao {\n    @Query(\"SELECT DISTINCT * FROM vn\")\n    fun a(): List<Vn>\n}",
                "$data/C.kt" to "@Dao interface CDao {\n    @Query(\"SELECT id, v.* FROM vn v\")\n    fun a(): List<Vn>\n}",
            )
        assertViolations(ArchitectureRules.noReadQueryUsesSelectStar(bad), 3, "ARCH-DATA-15")
    }

    @Test
    fun queriesThatListTheirColumnsPass() {
        val good =
            sample(
                "$data/A.kt" to
                    "@Dao interface ADao {\n" +
                    "    @Query(\"SELECT id, title FROM vn\")\n    fun all(): List<Vn>\n" +
                    "    @Query(\"SELECT COUNT(*) FROM vn\")\n    fun count(): Int\n" +
                    "    @Query(\"DELETE FROM vn\")\n    fun clear()\n}",
                "$feature/B.kt" to "@Dao interface BDao {\n    @Query(\"SELECT * FROM vn\")\n    fun all(): List<Vn>\n}",
            )
        // A @Query outside a :data module is the business of test 3, not of this rule.
        assertEquals(emptyList<String>(), ArchitectureRules.noReadQueryUsesSelectStar(good))
    }

    // Test 19
    @Test
    fun aPublicOrMisnamedDataSourceFails() {
        val bad =
            sample(
                "$data/A.kt" to "class VnListDataSource",
                "$data/B.kt" to "internal class VnListLocalDataSource",
                "$data/C.kt" to "internal class DatabaseDataSource",
            )
        // A is public and misnamed, B is misnamed, C has no prefix before the source.
        val violations = ArchitectureRules.dataSourcesAreInternalAndNamedAfterTheirSource(bad)
        assertViolations(violations, 3, "ARCH-MOD-12")
        assertTrue(violations.toString(), violations.single { "VnListDataSource" in it }.contains("not internal"))
    }

    @Test
    fun internalDataSourcesNamedAfterTheirSourcePass() {
        val good =
            sample(
                "$data/A.kt" to "internal class VnListRemoteDataSource\ninternal class VnListDatabaseDataSource",
                "$data/B.kt" to "internal class SettingsDataStoreDataSource\nclass SomethingElse",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dataSourcesAreInternalAndNamedAfterTheirSource(good))
    }

    // Test 20
    @Test
    fun aDataSourceThatImportsTheOtherFormatFails() {
        val bad =
            sample(
                "$data/A.kt" to "import org.vndba.data.a.remote.UlistDto\nimport org.vndba.data.a.SessionDto\ninternal class ADatabaseDataSource",
                "$data/B.kt" to "import org.vndba.data.a.VnEntity\nimport org.vndba.data.a.VnListRow\nimport org.vndba.data.a.DetailsRecord\ninternal class ARemoteDataSource",
            )
        val violations = ArchitectureRules.dataSourcesDoNotShareFormats(bad)
        assertViolations(violations, 5, "ARCH-DATA-16")
    }

    @Test
    fun dataSourcesThatKeepTheirFormatPass() {
        val good =
            sample(
                "$data/A.kt" to "import org.vndba.data.a.VnEntity\nimport org.vndba.data.a.model.Entry\ninternal class ADatabaseDataSource",
                "$data/B.kt" to "import org.vndba.data.a.remote.UlistDto\nimport org.vndba.data.a.model.UlistEntry\ninternal class ARemoteDataSource",
                "$data/C.kt" to "import org.vndba.data.a.remote.UlistDto\nimport org.vndba.data.a.VnEntity\nclass SomeMapper",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dataSourcesDoNotShareFormats(good))
    }

    // Test 21
    private val koinProduction =
        "$data/Lists.kt" to
            "class Parser\nclass ListsRepository(val parser: Parser)\nclass Model\n" +
            "val listsModule = module {\n    singleOf(::Parser)\n    single { ListsRepository(get()) }\n}"
    private val dataTest = "data/lists/src/test/kotlin"

    @Test
    fun aClassOfKoinBuiltByHandFails() {
        val bad =
            sample(
                koinProduction,
                "$dataTest/ListsTest.kt" to
                    "class ListsTest {\n    val parser = Parser()\n    val repository = ListsRepository(parser)\n    val api = VndbApi(caller)\n}",
                "$dataTest/ListsContractTest.kt" to "class ListsContractTest {\n    val repository = ListsRepository(get())\n}",
            )
        assertViolations(ArchitectureRules.classesOfKoinBuiltByHandInUnitTests(bad), 4, "TEST-13")
    }

    @Test
    fun classesTakenFromKoinPass() {
        val good =
            sample(
                koinProduction,
                "$dataTest/ListsTest.kt" to
                    "class ListsTest {\n    // ListsRepository(parser) in a comment\n    val repository = get<ListsRepository>()\n" +
                    "    val definitions = module { singleOf(::ListsRepository) }\n" +
                    "    val fake = FakeListsRepository()\n    val model = FakeModel()\n}",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.classesOfKoinBuiltByHandInUnitTests(good))
    }

    // Test 22
    @Test
    fun aChannelALiveDataOrASharedFlowFails() {
        val bad =
            sample(
                "$feature/A.kt" to
                    """
                    val a = Channel<Int>()
                    val b: LiveData<Int> = source()
                    val c = MutableLiveData(1)
                    val d: SharedFlow<Int> = source()
                    val e = MutableSharedFlow<Int>()
                    """.trimIndent(),
            )
        val violations = ArchitectureRules.forbiddenStreams(bad)
        assertViolations(violations, 5, "ARCH-STATE-8")
        assertTrue(violations.toString(), violations.all { "$feature/A.kt" in it })
        listOf("Channel", "LiveData", "MutableLiveData", "SharedFlow", "MutableSharedFlow").forEach { word ->
            assertEquals(word, 1, violations.count { ": $word is" in it })
        }

        // The allowed set never allows a Channel nor a LiveData.
        assertViolations(ArchitectureRules.forbiddenStreams(bad, setOf("$feature/A.kt")), 3, "ARCH-STATE-8")
    }

    @Test
    fun anAllowedSharedFlowOrAWordInACommentPasses() {
        val good =
            sample(
                "$feature/A.kt" to "val a: SharedFlow<Int> = MutableSharedFlow()",
                "$feature/B.kt" to "// A Channel is rejected\n/** Neither a Channel\n * nor a LiveData */\nclass B",
                "$app/C.kt" to "fun c(notifications: NotificationChannel, bytes: ByteChannel) = Unit",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.forbiddenStreams(good, setOf("$feature/A.kt")))
    }

    // Test 23
    @Test
    fun aPostHogImportElsewhereFails() {
        val bad =
            sample(
                "$app/A.kt" to "package org.vndba.app\nimport com.posthog.PostHog\nclass A",
                "$core/B.kt" to "package org.vndba.core.logging\nimport com.posthog.internal.PostHogContext\nclass B",
            )
        assertViolations(ArchitectureRules.postHogImportsOutsideItsModule(bad), 2, "TEL-2")
    }

    @Test
    fun aPostHogImportInItsModulePasses() {
        val good =
            sample(
                "core/logging-posthog/src/main/kotlin/A.kt" to
                    "package org.vndba.core.logging.posthog\nimport com.posthog.PostHog\nclass A",
                "$app/B.kt" to "package org.vndba.app\nimport org.vndba.core.logging.posthog.postHogModule\nclass B",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.postHogImportsOutsideItsModule(good))
    }

    // Test 24
    private val theme = "domain/designsystem/src/main/kotlin/theme"
    private val themePackage = "org.vndba.domain.designsystem.theme"
    private val primitives = "$theme/ColorPrimitives.kt" to "package $themePackage\ninternal val red500 = Color(0xFFFF0000)"

    @Test
    fun aDirectColourFails() {
        for (color in listOf("Color(0xFFFF0000)", "Color(red = 1f, green = 0f, blue = 0f)", "Color.Red", "Color.parseColor(\"#F00\")", "colorResource(R.color.a)")) {
            val bad = sample(primitives, "$feature/A.kt" to "package org.vndba.feature.lists\nval a = $color")
            assertViolations(ArchitectureRules.colorsOutsideTheTokens(bad), 1, "UI-12")
        }
        val token = sample(primitives, "$theme/ColorSchemes.kt" to "package $themePackage\nval primary = Color(0xFFFF0000)")
        assertViolations(ArchitectureRules.colorsOutsideTheTokens(token), 1, "UI-12")
    }

    @Test
    fun aPrimitiveOutsideTheTokensFails() {
        val bad =
            sample(
                primitives,
                "$theme/Theme.kt" to "package $themePackage\nval a = red500",
                "domain/designsystem/src/main/kotlin/A.kt" to
                    "package org.vndba.domain.designsystem.card\nimport $themePackage.red500\nval a = red500",
                "domain/designsystem/src/main/kotlin/B.kt" to
                    "package org.vndba.domain.designsystem.panel\nimport $themePackage.*\nval a = red500",
            )
        assertViolations(ArchitectureRules.colorsOutsideTheTokens(bad), 3, "'red500'")
    }

    @Test
    fun tokensAndTheAbsenceOfAColourPass() {
        val good =
            sample(
                primitives,
                "$theme/ColorSchemes.kt" to "package $themePackage\nval LightColors = lightColorScheme(primary = red500)",
                "$theme/ExtendedColors.kt" to "package $themePackage\nval labelDropped = red500",
                "$feature/A.kt" to
                    "package org.vndba.feature.lists\n// Not Color.Red\nval a = MaterialTheme.colorScheme.primary\n" +
                    "val b = listOf(Color.Transparent, Color.Unspecified)\nval red500 = 1",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.colorsOutsideTheTokens(good))
    }

    // Test 25
    @Test
    fun aDataTypeInTheUiFails() {
        val bad =
            sample(
                "$feature/Panel.kt" to
                    "package org.vndba.feature.lists\nimport org.vndba.data.vnlist.model.VnListStatus\n" +
                    "@Composable\nfun Panel() { VnListStatus.entries.forEach { } }",
                "$feature/ListUiState.kt" to
                    "package org.vndba.feature.lists\nimport org.vndba.data.vnlist.model.SortDirection\n" +
                    "data class ListUiState(val direction: SortDirection)",
                "$feature/ChipUi.kt" to
                    "package org.vndba.feature.lists\ndata class ChipUi(val label: org.vndba.support.vndbmodel.LabelId)",
                "domain/designsystem/src/main/kotlin/Labels.kt" to
                    "package org.vndba.domain.designsystem.card\nimport org.vndba.support.vndbmodel.LabelId\nfun a(id: LabelId) = id",
            )
        assertViolations(ArchitectureRules.dataTypesInTheUi(bad), 4, "ARCH-STATE-24")
        assertViolations(ArchitectureRules.dataTypesInTheUi(bad, setOf("$feature/Panel.kt")), 3, "ARCH-STATE-24")
    }

    @Test
    fun aConversionOutsideTheUiPasses() {
        val good =
            sample(
                "$feature/Presentation.kt" to
                    "package org.vndba.feature.lists\nimport org.vndba.data.vnlist.model.VnListStatus\n" +
                    "import org.vndba.domain.vnformatting.toUi\nfun VnListStatus.ui() = label.toUi()",
                "$feature/Panel.kt" to
                    "package org.vndba.feature.lists\n// Not org.vndba.data.vnlist.model.VnListStatus\n@Composable\nfun Panel(chip: ChipUi) { }",
            )
        assertEquals(emptyList<String>(), ArchitectureRules.dataTypesInTheUi(good))
        assertEquals(emptyList<String>(), ArchitectureRules.formattingInTheUi(good))
    }

    // Test 26
    @Test
    fun aFormattingFunctionInTheUiFails() {
        val bad =
            sample(
                "$feature/Card.kt" to
                    "package org.vndba.feature.lists\nimport org.vndba.domain.vnformatting.voteUi\n@Composable\nfun Card() { voteUi(87) }",
                "$feature/CardPreview.kt" to
                    "package org.vndba.feature.lists\nimport org.vndba.domain.vnformatting.voteUi\n" +
                    "private val vote = voteUi(87)\n@PreviewLightDark\n@Composable\nprivate fun CardPreview() { }",
            )
        assertViolations(ArchitectureRules.formattingInTheUi(bad), 2, "ARCH-STATE-13")
    }
}
