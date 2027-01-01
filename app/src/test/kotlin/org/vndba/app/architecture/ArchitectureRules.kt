package org.vndba.app.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/**
 * The source rules of docs/architecture/dependency-rules.md ("Architecture tests to write at lot L0", tests 2 to 12).
 * Each rule is a function from a Konsist scope to its violations, so that one function runs on the project (it must
 * return nothing) and on a violating sample (it must return something): QUAL-7.
 *
 * Only production sources of the six module roots are looked at: [productionFiles] ignores tests, `build-logic`, build
 * output and the analysis folder. Test 21 is the exception: it reads the unit tests ([unitTestFiles]).
 */
object ArchitectureRules {
    private val modulePattern = Regex(""".*?/(app|(?:feature|domain|data|support|core)/[^/]+)/src/main/.*\.kt""")

    /** `data/vnlist` for `.../data/vnlist/src/main/...`, `app` for the application, null for anything else. */
    fun moduleOf(path: String): String? {
        val normalized = path.replace('\\', '/')
        if ("/build/" in normalized || "/_analysis/" in normalized) return null
        return modulePattern.matchEntire(normalized)?.groupValues?.get(1)
    }

    fun rootOf(path: String): String? = moduleOf(path)?.substringBefore('/')

    fun productionFiles(scope: KoScope): List<KoFileDeclaration> = scope.files.filter { moduleOf(it.path) != null }

    private fun KoFileDeclaration.root(): String? = rootOf(path)

    private fun KoFileDeclaration.module(): String? = moduleOf(path)

    private fun KoFileDeclaration.allClasses(): List<KoClassDeclaration> = classes(includeNested = true)

    /** The code of a file without its comments, so that a rule is not tripped by a sentence that names a forbidden API. */
    private fun KoFileDeclaration.code(): String = text.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("""//[^\n]*"""), "")

    private val KoClassDeclaration.isEntity get() = hasAnnotationWithName("Entity")

    private val KoClassDeclaration.isDao get() = hasAnnotationWithName("Dao")

    private val KoClassDeclaration.isDatabase get() = hasAnnotationWithName("Database")

    // Test 2 (ARCH-DEP-3): `:core` is generic. A heuristic by names: the reviews check the rest.
    private val vnName = Regex("""Vn(?![a-z])|Vndb""")

    fun coreIsGeneric(scope: KoScope): List<String> =
        productionFiles(scope).filter { it.root() == "core" }.flatMap { file ->
            val packageName =
                file.packagee
                    ?.name
                    .orEmpty()
                    .removePrefix("org.vndba")
                    .removePrefix(".")
            val packageViolations =
                packageName
                    .split('.')
                    .filter { it.startsWith("vn") }
                    .map { "${file.path}: package segment '$it' is named after VNDB (ARCH-DEP-3)" }
            val typeViolations =
                file.allClasses().filter { vnName.containsMatchIn(it.name) }.map {
                    "${file.path}: type '${it.name}' is named after VNDB (ARCH-DEP-3)"
                } +
                    file.objects(includeNested = true).filter { vnName.containsMatchIn(it.name) }.map {
                        "${file.path}: type '${it.name}' is named after VNDB (ARCH-DEP-3)"
                    } +
                    file.interfaces(includeNested = true).filter { vnName.containsMatchIn(it.name) }.map {
                        "${file.path}: type '${it.name}' is named after VNDB (ARCH-DEP-3)"
                    }
            packageViolations + typeViolations
        }

    // Test 3 (ARCH-DEP-7): where the Room annotations may appear.
    fun roomAnnotationsAreInTheirModules(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.allClasses().flatMap { type ->
                buildList {
                    if ((type.isEntity || type.isDao) && file.root() != "data") {
                        add("${file.path}: @Entity and @Dao belong to a :data module (ARCH-DEP-7)")
                    }
                    if (type.isDatabase && file.root() != "app") {
                        add("${file.path}: @Database belongs to :app (ARCH-DEP-7)")
                    }
                }
            } +
                file.interfaces(includeNested = true).filter { it.hasAnnotationWithName("Dao") && file.root() != "data" }.map {
                    "${file.path}: @Dao belongs to a :data module (ARCH-DEP-7)"
                }
        }

    // Test 4 (ARCH-DEP-7): every @Entity is in the `entities` list of the one @Database.
    fun everyEntityIsInTheDatabase(scope: KoScope): List<String> {
        val files = productionFiles(scope)
        val entities = files.flatMap { f -> f.allClasses().filter { it.isEntity }.map { it.name to f.path } }
        val databases = files.flatMap { f -> f.allClasses().filter { it.isDatabase } }
        if (databases.size != 1) return listOf("Expected exactly one @Database, found ${databases.size} (ARCH-DEP-7)")
        val listText =
            databases
                .single()
                .annotations
                .first { it.name == "Database" }
                .text
        val listed =
            Regex("""entities\s*=\s*\[([^\]]*)]""")
                .find(listText)
                ?.groupValues
                ?.get(1)
                ?.split(',')
                ?.map { it.trim().removeSuffix("::class") }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                .orEmpty()
        return entities.filter { (name, _) -> name !in listed }.map { (name, path) ->
            "$path: @Entity $name is missing from the entities of the @Database (ARCH-DEP-7)"
        }
    }

    // Test 5 (ARCH-DEP-7): no `internal` entity or DAO, until the visibility from generated code is tested.
    fun entitiesAndDaosAreNotInternal(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            val typesWithModifier = file.allClasses().filter { it.isEntity || it.isDao }.filter { it.hasInternalModifier }
            val internalDaos = file.interfaces(includeNested = true).filter { it.hasAnnotationWithName("Dao") && it.hasInternalModifier }
            (typesWithModifier.map { it.name } + internalDaos.map { it.name }).map {
                "${file.path}: $it is internal, which is not allowed for an @Entity or a @Dao (ARCH-DEP-7)"
            }
        }

    private val textFieldCall = Regex("""\b(?:Basic|Outlined)?(?:Secure)?TextField\s*\(""")

    private val stateArgument = Regex("""\bstate\s*=""")

    /** The calls of the text fields of Compose in [code], each with its arguments. */
    private fun textFieldCalls(code: String): List<String> =
        textFieldCall
            .findAll(code)
            .map { match ->
                var depth = 1
                val arguments =
                    code.substring(match.range.last + 1).takeWhile { char ->
                        if (char == '(') depth++
                        if (char == ')') depth--
                        depth > 0
                    }
                match.value + arguments
            }.toList()

    // Test 6 (ARCH-STATE-3): the state of a text field is a TextFieldState, passed as the named argument `state`, and it
    // is never remembered in a composable: it lives in the ViewModel, and `rememberTextFieldState` would save the text.
    fun textFieldsUseATextFieldState(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            val code = file.code()
            textFieldCalls(code).filterNot { stateArgument.containsMatchIn(it) }.map {
                "${file.path}: a text field without `state = ` (ARCH-STATE-3)"
            } +
                listOf("rememberTextFieldState", "TextFieldValue").filter { it in code }.map {
                    "${file.path}: $it is rejected, the ViewModel owns a TextFieldState (ARCH-STATE-3)"
                }
        }

    private fun KoFileDeclaration.composables(): List<KoFunctionDeclaration> = functions(includeNested = true, includeLocal = false).filter { it.hasAnnotationWithName("Composable") }

    // Test 7 (ARCH-STATE-10): a ViewModel is never a parameter of a composable.
    fun noViewModelParameter(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.composables().flatMap { function ->
                function.parameters.filter { it.type.name.endsWith("ViewModel") }.map {
                    "${file.path}: ${function.name} takes the ViewModel parameter '${it.name}' (ARCH-STATE-10)"
                }
            }
        }

    // Test 8 (ARCH-STATE-10): `koinViewModel` is called only inside a function whose name ends with `Route`.
    private val koinViewModelCall = Regex("""\bkoinViewModel\b\s*(<[^>(]*>)?\s*[({]""")

    fun koinViewModelOnlyInRoutes(scope: KoScope): List<String> =
        productionFiles(scope).mapNotNull { file ->
            val total = koinViewModelCall.findAll(file.code()).count()
            val inRoutes =
                file
                    .functions(includeNested = true, includeLocal = false)
                    .filter { it.name.endsWith("Route") }
                    .sumOf { route ->
                        koinViewModelCall.findAll(route.text.replace(Regex("""//[^\n]*"""), "")).count()
                    }
            "${file.path}: koinViewModel is called outside a function named *Route (ARCH-STATE-10)".takeIf { total > inRoutes }
        }

    private fun KoFileDeclaration.uiStates() = allClasses().filter { it.name.endsWith("UiState") }

    // Test 9 (ARCH-STATE-7): a UiState is an immutable data class or enum.
    fun uiStatesAreImmutable(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.uiStates().flatMap { type ->
                buildList {
                    if (!type.hasDataModifier && !type.hasEnumModifier) {
                        add("${file.path}: ${type.name} must be a data class or an enum (ARCH-STATE-7)")
                    }
                    if (type.primaryConstructor
                            ?.parameters
                            .orEmpty()
                            .any { !it.hasValModifier }
                    ) {
                        add("${file.path}: ${type.name} has a constructor parameter that is not a val (ARCH-STATE-7)")
                    }
                    if (type.properties(includeNested = true).any { it.isVar }) {
                        add("${file.path}: ${type.name} declares a var (ARCH-STATE-7)")
                    }
                }
            }
        }

    private fun KoFileDeclaration.viewModels() = allClasses().filter { it.name.endsWith("ViewModel") }

    // Test 10 (ARCH-STATE-6): the `uiState` of a ViewModel is a StateFlow of a UiState.
    fun viewModelsExposeAUiStateFlow(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.viewModels().mapNotNull { viewModel ->
                val property = viewModel.properties().firstOrNull { it.name == "uiState" }
                val type =
                    property
                        ?.type
                        ?.text
                        .orEmpty()
                        .replace(" ", "")
                val ok = Regex("""StateFlow<\w*UiState>""").matches(type)
                "${file.path}: ${viewModel.name} must expose `val uiState: StateFlow<...UiState>`, found '$type' (ARCH-STATE-6)".takeUnless { ok }
            }
        }

    // Test 11 (ARCH-STATE-5): no `update { it.copy(...) }`, with `it` or a named lambda parameter.
    private val updateCopy = Regex("""\.update\s*\{\s*(?:(?<name>\w+)\s*->\s*)?(?:it|\k<name>)\.copy\s*\(""")

    fun noUpdateCopyInViewModels(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.viewModels().filter { updateCopy.containsMatchIn(it.text) }.map {
                "${file.path}: ${it.name} writes its state with update { it.copy(...) } (ARCH-STATE-5)"
            }
        }

    // Test 12 (ARCH-MOD-4): every `:data` module has a Repository and a DataSource.
    fun dataModulesHaveARepositoryAndADataSource(scope: KoScope): List<String> =
        productionFiles(scope)
            .filter { it.root() == "data" }
            .groupBy { it.module()!! }
            .flatMap { (module, files) ->
                val names = files.flatMap { f -> f.allClasses().map { it.name } }
                listOf("Repository", "DataSource").filter { suffix -> names.none { it.endsWith(suffix) } }.map {
                    "$module has no class named *$it (ARCH-MOD-4)"
                }
            }

    private fun String.withoutComments(): String = replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("""//[^\n]*"""), "")

    // Test 13 (ARCH-STATE-18): the `Dispatchers.IO` object appears only in the file that defines `AppDispatchers`.
    fun noDirectIoDispatcher(scope: KoScope): List<String> =
        productionFiles(scope)
            .filter { "Dispatchers.IO" in it.code() && it.name != "AppDispatchers" }
            .map { "${it.path}: Dispatchers.IO is used directly, inject AppDispatchers instead (ARCH-STATE-18)" }

    // Test 14 (ARCH-STATE-19): every use of `viewModelScope` in a ViewModel carries a coroutine exception handler. The
    // check is by name: the expression must contain an identifier that holds `handler`, whichever handler it is.
    private val viewModelScopeToken = Regex("""\bviewModelScope\b""")
    private val readsTheContextOnly = Regex("""^\s*\.coroutineContext\b""")
    private val addsAHandler = Regex("""^\s*\+\s*[\w.]*[Hh]andler\w*""")
    private val launchesWithAHandler = Regex("""^\s*\.(?:launch|async)\s*\([^)]*[Hh]andler[^)]*\)""")

    fun viewModelScopeAlwaysHasAHandler(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.viewModels().flatMap { viewModel ->
                val code = viewModel.text.withoutComments()
                viewModelScopeToken
                    .findAll(code)
                    .mapNotNull { use ->
                        val after = code.substring(use.range.last + 1)
                        val ok = listOf(readsTheContextOnly, addsAHandler, launchesWithAHandler).any { it.containsMatchIn(after) }
                        "${file.path}: ${viewModel.name} uses viewModelScope without a coroutine exception handler (ARCH-STATE-19)".takeUnless { ok }
                    }.toList()
            }
        }

    // The lines of a file that are not comment lines: after trimming, they do not start with a slash-slash, a
    // slash-star or a star.
    private fun KoFileDeclaration.codeLines(): List<String> =
        text.lines().filterNot { line ->
            val trimmed = line.trim()
            trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")
        }

    private fun String.hasSegment(segment: String): Boolean = replace('\\', '/').contains("/$segment/")

    // Test 15 (SEC-2, L2-I5): only `:support:vndbclient` writes the `Authorization` header.
    private val authorizationHeaderToken = Regex(""""Authorization"|HttpHeaders\.Authorization""")

    fun authorizationHeaderWrittenOutsideTheVndbClient(scope: KoScope): List<String> =
        productionFiles(scope)
            .filter { moduleOf(it.path) != "support/vndbclient" }
            .filter { file -> file.codeLines().any { authorizationHeaderToken.containsMatchIn(it) } }
            .map { "${it.path}: only :support:vndbclient writes the Authorization header (SEC-2)" }

    // Test 16 (API-CLI-12): no HTTP body logging.
    private val httpBodyLogging = Regex("""LogLevel\.BODY|LogLevel\.ALL|HttpLoggingInterceptor""")

    fun httpBodyLoggingUses(scope: KoScope): List<String> =
        productionFiles(scope)
            .filter { file ->
                file.codeLines().any { line ->
                    httpBodyLogging.containsMatchIn(line) || line.trim().startsWith("import okhttp3.logging")
                }
            }.map { "${it.path}: an HTTP body must never be logged (API-CLI-12)" }

    // Test 17 (L2-I16): a DTO and its serialization annotations stay in the `remote` package of a `:data` module.
    private val dtoWord = Regex("""\b[A-Z][A-Za-z0-9]*Dto\b""")

    // A file that declares a `NavKey` may use kotlinx.serialization: `rememberNavBackStack` saves the keys with their
    // serializers (ARCH-NAV-1, ARCH-NAV-13, errata E12). The DTO word stays forbidden there.
    private fun KoFileDeclaration.declaresANavKey(): Boolean =
        allClasses().any { it.hasParentWithName("NavKey") } ||
            objects(includeNested = true).any { it.hasParentWithName("NavKey") } ||
            interfaces(includeNested = true).any { it.hasParentWithName("NavKey") }

    // The records of a details cache are `@Serializable` and live in the `database` package of a `:data` module, next to
    // the DatabaseDataSource that encodes them (ARCH-DATA-16, errata E4 of lot L3). Only the serialization is allowed
    // there: the DTO word stays forbidden outside `remote`.
    private fun KoFileDeclaration.isADatabaseRecordFile(): Boolean = root() == "data" && path.hasSegment("database")

    fun dtoOutsideTheRemotePackage(scope: KoScope): List<String> =
        productionFiles(scope)
            .filter { it.root() in setOf("app", "feature", "domain", "data") }
            .filterNot { it.path.hasSegment("remote") }
            .filter { file ->
                val serializationAllowed = file.declaresANavKey() || file.isADatabaseRecordFile()
                file.codeLines().any { line ->
                    (
                        !serializationAllowed &&
                            (line.trim().startsWith("import kotlinx.serialization") || "@Serializable" in line)
                    ) ||
                        dtoWord.containsMatchIn(line)
                }
            }.map { "${it.path}: a DTO and its serialization stay in the remote package (L2-I16)" }

    // Test 18 (ARCH-DATA-15, L3-I22): no `@Query` of a `:data` module reads every column: `SELECT *`, `SELECT v.*`,
    // `SELECT DISTINCT *` and `SELECT id, v.*` all fail. `COUNT(*)` and a multiplication do not match.
    private val selectStar = Regex("""(?i)(?:\bselect\s+(?:distinct\s+)?|,\s*)(?:\w+\.)?\*""")

    private fun KoFileDeclaration.queryAnnotations() =
        (allClasses().flatMap { it.functions() } + interfaces(includeNested = true).flatMap { it.functions() })
            .flatMap { function -> function.annotations.filter { it.name == "Query" }.map { function to it } }

    fun noReadQueryUsesSelectStar(scope: KoScope): List<String> =
        productionFiles(scope).filter { it.root() == "data" }.flatMap { file ->
            file.queryAnnotations().filter { (_, query) -> selectStar.containsMatchIn(query.text) }.map { (function, _) ->
                "${file.path}: the @Query of ${function.name} reads with SELECT *, list the columns (ARCH-DATA-15)"
            }
        }

    // Test 19 (ARCH-MOD-12, L3-I23): a DataSource is `internal` and named `<Module><Source>DataSource`.
    private val dataSourceName = Regex(""".+(Remote|Database|DataStore)DataSource""")

    fun dataSourcesAreInternalAndNamedAfterTheirSource(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            file.allClasses().filter { it.name.endsWith("DataSource") }.mapNotNull { type ->
                val reasons =
                    listOfNotNull(
                        "it is not internal".takeUnless { type.hasInternalModifier },
                        "its name does not end with RemoteDataSource, DatabaseDataSource or DataStoreDataSource after a prefix"
                            .takeUnless { dataSourceName.matches(type.name) },
                    )
                "${file.path}: ${type.name} breaks the rule of DataSources: ${reasons.joinToString(" and ")} (ARCH-MOD-12)"
                    .takeIf { reasons.isNotEmpty() }
            }
        }

    // Test 20 (ARCH-DATA-16, L3-I24): a DatabaseDataSource never sees a DTO and a RemoteDataSource never sees a row.
    private fun KoFileDeclaration.importedNames(): List<String> = imports.map { it.name }

    private fun KoFileDeclaration.declaresAClassNamed(suffix: String): Boolean = allClasses().any { it.name.endsWith(suffix) }

    fun dataSourcesDoNotShareFormats(scope: KoScope): List<String> =
        productionFiles(scope).flatMap { file ->
            val databaseViolations =
                if (file.declaresAClassNamed("DatabaseDataSource")) {
                    file
                        .importedNames()
                        .filter { ".remote." in it || it.substringAfterLast('.').endsWith("Dto") }
                        .map { "${file.path}: a DatabaseDataSource imports the DTO '$it' (ARCH-DATA-16)" }
                } else {
                    emptyList()
                }
            val remoteViolations =
                if (file.declaresAClassNamed("RemoteDataSource")) {
                    file
                        .importedNames()
                        .filter { name -> listOf("Entity", "Row", "Record").any { name.substringAfterLast('.').endsWith(it) } }
                        .map { "${file.path}: a RemoteDataSource imports the database model '$it' (ARCH-DATA-16)" }
                } else {
                    emptyList()
                }
            databaseViolations + remoteViolations
        }

    // Test 21 (TEST-13): a unit test or a contract test takes a class of Koin from Koin
    private val unitTestPattern = Regex(""".*?/(app|(?:feature|domain|data|support|core)/[^/]+)/src/test/.*\.kt""")

    /** The unit tests and the contract tests, without the rules themselves. */
    fun unitTestFiles(scope: KoScope): List<KoFileDeclaration> =
        scope.files.filter { file ->
            val path = file.path.replace('\\', '/')
            unitTestPattern.matches(path) && "/build/" !in path && "/app/architecture/" !in path
        }

    private val constructorDefinition = Regex("""\b(?:single|factory|scoped|viewModel)Of\(\s*::(\w+)""")
    private val injectedSuffix = Regex(""".+(Repository|DataSource|UseCase|ViewModel)""")

    /** The classes of the production code that Koin creates: by a constructor definition, by their suffix, and `VndbApi`. */
    fun classesDefinedInKoin(scope: KoScope): Set<String> =
        productionFiles(scope)
            .flatMap { file ->
                constructorDefinition.findAll(file.code()).map { it.groupValues[1] }.toList() +
                    file.allClasses().map { it.name }.filter { injectedSuffix.matches(it) }
            }.toSet() + "VndbApi"

    // The lookbehind lets `singleOf(::VnListRepository)` pass: a test module can define a class, Koin still creates it.
    fun classesOfKoinBuiltByHandInUnitTests(scope: KoScope): List<String> {
        val call = Regex("(?<![\\w:])(" + classesDefinedInKoin(scope).joinToString("|") + ")\\s*\\(")
        return unitTestFiles(scope).flatMap { file ->
            call.findAll(file.code()).map { "${file.path}: ${it.groupValues[1]} is built by hand, get it from Koin (TEST-13)" }.toList()
        }
    }

    // Test 22 (ARCH-STATE-8): `Channel` and `LiveData` never, `SharedFlow` only where the owner has validated it.
    private val streamWord = Regex("""\b(?:Channel|(?:Mutable)?LiveData|(?:Mutable)?SharedFlow)\b""")

    /** The production files in which the owner has validated a `SharedFlow`, by path from the root. Never a `Channel` nor a `LiveData`. */
    val allowedSharedFlowFiles: Set<String> = emptySet()

    fun forbiddenStreams(
        scope: KoScope,
        allowedSharedFlow: Set<String> = allowedSharedFlowFiles,
    ): List<String> =
        productionFiles(scope).flatMap { file ->
            val path = file.path.replace('\\', '/')
            val sharedFlowIsAllowed = allowedSharedFlow.any { path.endsWith(it) }
            file.code().lines().mapNotNull { line ->
                val words =
                    streamWord
                        .findAll(line)
                        .map { it.value }
                        .filterNot { sharedFlowIsAllowed && it.endsWith("SharedFlow") }
                        .toSet()
                "$path: ${words.joinToString()} is not allowed, use a StateFlow (ARCH-STATE-8)".takeIf { words.isNotEmpty() }
            }
        }

    // Test 23 (TEL-2, LT-I13): one module knows PostHog.
    private const val POSTHOG_MODULE_PACKAGE = "org.vndba.core.logging.posthog"

    fun postHogImportsOutsideItsModule(scope: KoScope): List<String> =
        productionFiles(scope).filter { it.packagee?.name != POSTHOG_MODULE_PACKAGE }.flatMap { file ->
            file.imports.map { it.name }.filter { it == "com.posthog" || it.startsWith("com.posthog.") }.map {
                "${file.path}: only :core:logging-posthog imports '$it' (TEL-2)"
            }
        }

    // Test 24 (UI-12): colour literals only in the primitives, primitives only in the tokens. Kotlin only.
    private const val THEME_PACKAGE = "org.vndba.domain.designsystem.theme"
    private const val COLOR_PRIMITIVES_FILE = "/theme/ColorPrimitives.kt"
    private val colorTokenFiles = listOf("/theme/ColorSchemes.kt", "/theme/ExtendedColors.kt")

    /** A colour written on the spot. `Transparent` and `Unspecified` are the absence of a colour, so they are allowed. */
    private val colorLiteral =
        Regex("""\bColor\s*\(|\bColor\.(?!(?:Transparent|TRANSPARENT|Unspecified)\b)\w+|\bcolorResource\s*\(""")

    private fun KoFileDeclaration.isThemeFile(ending: String) = packagee?.name == THEME_PACKAGE && path.replace('\\', '/').endsWith(ending)

    fun colorPrimitivesOf(scope: KoScope): Set<String> =
        productionFiles(scope)
            .filter { it.isThemeFile(COLOR_PRIMITIVES_FILE) }
            .flatMap { file -> file.properties().map { it.name } }
            .toSet()

    fun colorsOutsideTheTokens(scope: KoScope): List<String> {
        val primitives = colorPrimitivesOf(scope)
        return productionFiles(scope).filterNot { it.isThemeFile(COLOR_PRIMITIVES_FILE) }.flatMap { file ->
            val code = file.code()
            val literals =
                colorLiteral.findAll(code).map { "${file.path}: '${it.value}' is a direct colour, use a token (UI-12)" }.toList()
            // A primitive is visible in its package, or through an import. Konsist names a wildcard import by its package.
            val imports = file.imports.map { it.name }
            val visible =
                when {
                    colorTokenFiles.any { file.isThemeFile(it) } -> emptySet()
                    file.packagee?.name == THEME_PACKAGE || THEME_PACKAGE in imports -> primitives
                    else -> primitives.filter { "$THEME_PACKAGE.$it" in imports }
                }
            literals +
                visible.filter { Regex("\\b$it\\b").containsMatchIn(code) }.map {
                    "${file.path}: the primitive '$it' is used outside the tokens (UI-12)"
                }
        }
    }

    // Test 25 (ARCH-STATE-24): the UI layer has its own types. A ViewModel converts those of `:data` and `:support`.
    private val dataType = Regex("""\borg\.vndba\.(?:data|support)\.[\w.]+""")
    private val uiTypeName = Regex(""".+Ui(?:State)?""")

    /** The files with a composable or with a type of the UI, and every file of the design system. */
    fun uiFilesOf(scope: KoScope): List<KoFileDeclaration> =
        productionFiles(scope).filter { file ->
            file.composables().isNotEmpty() ||
                file.allClasses().any { uiTypeName.matches(it.name) } ||
                "/domain/designsystem/" in file.path.replace('\\', '/')
        }

    fun dataTypesInTheUi(scope: KoScope): List<String> =
        uiFilesOf(scope).flatMap { file ->
            dataType.findAll(file.code()).map { "${file.path}: '${it.value}' reaches the UI, convert it to a UI type in the ViewModel (ARCH-STATE-24)" }.toList()
        }

    // Test 26 (ARCH-STATE-11, ARCH-STATE-13): a composable or a preview never formats, so it does not see the module that does.
    private const val FORMATTING_PACKAGE = "org.vndba.domain.vnformatting"

    fun formattingInTheUi(scope: KoScope): List<String> =
        uiFilesOf(scope).filter { FORMATTING_PACKAGE in it.code() }.map {
            "${it.path}: only a ViewModel and the functions it calls use $FORMATTING_PACKAGE (ARCH-STATE-11, ARCH-STATE-13)"
        }

    // Test 27 (ARCH-STATE-25): a ViewModel that builds a state turns the failures of its sources into values. The check is by
    // name and by class: it cannot tell that every source of the class goes through one of the two functions.
    private val readsSafely = Regex("""\b(?:readReporting|orDefaultReporting)\s*\(""")

    fun viewModelsWithAState(scope: KoScope): List<Pair<String, KoClassDeclaration>> =
        productionFiles(scope).flatMap { file ->
            file.viewModels().filter { "stateIn(" in it.text.withoutComments() }.map { file.path to it }
        }

    fun viewModelsThatCanFreeze(scope: KoScope): List<String> =
        viewModelsWithAState(scope).filterNot { (_, viewModel) -> readsSafely.containsMatchIn(viewModel.text.withoutComments()) }.map { (path, viewModel) ->
            "$path: ${viewModel.name} uses stateIn without readReporting or orDefaultReporting, a source that throws freezes its state (ARCH-STATE-25)"
        }

    // What the rules look at, so that a test can assert that a scope is not empty: a rule must not pass vacuously.
    fun classesOf(scope: KoScope): List<KoClassDeclaration> = productionFiles(scope).flatMap { it.allClasses() }

    fun interfacesOf(scope: KoScope) = productionFiles(scope).flatMap { it.interfaces(includeNested = true) }

    fun composablesOf(scope: KoScope): List<KoFunctionDeclaration> = productionFiles(scope).flatMap { it.composables() }

    fun routesOf(scope: KoScope): List<KoFunctionDeclaration> =
        productionFiles(scope).flatMap { file ->
            file.functions(includeNested = true, includeLocal = false).filter { it.name.endsWith("Route") }
        }

    fun dataModulesOf(scope: KoScope): Set<String> = productionFiles(scope).filter { it.root() == "data" }.mapNotNull { it.module() }.toSet()

    fun filesOfRoot(
        scope: KoScope,
        root: String,
    ): List<KoFileDeclaration> = productionFiles(scope).filter { it.root() == root }
}
