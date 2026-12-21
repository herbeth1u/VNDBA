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
 * L3-I21: every property of every DTO has a row with the verdict `ok` in `docs/api/dto-nullability.md`. The first test
 * runs the rule on the project; the others run it on faulty and on correct samples, written outside the project and
 * read with the external-directory scope (gate G5, QUAL-7).
 */
class DtoNullabilityDocumentTest {
    @get:Rule
    val folder = TemporaryFolder()

    // The working directory of a unit test is `app/`.
    private val document = File("../docs/api/dto-nullability.md")

    private fun sample(vararg files: Pair<String, String>): KoScope {
        val root = folder.newFolder()
        files.forEach { (path, text) -> File(root, path).apply { parentFile?.mkdirs() }.writeText(text) }
        return Konsist.scopeFromExternalDirectory(root.absolutePath)
    }

    private fun table(vararg rows: Triple<String, String, String>): String =
        "| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |\n" +
            "|---|---|---|---|---|---|---|\n" +
            rows.joinToString("\n") { (dto, property, verdict) ->
                "| `$dto` | `$property` | `$property` | String | not marked | `String` | $verdict |"
            }

    private val remote = "data/lists/src/main/kotlin/org/vndba/data/lists/remote"

    private val fooDto =
        """
        package org.vndba.data.lists.remote

        import kotlinx.serialization.Serializable

        @Serializable
        internal data class FooDto(val a: Int, val b: String? = null)

        @Serializable
        internal data class BarDto(val c: Int)
        """.trimIndent()

    @Test
    fun everyDtoPropertyOfTheProjectHasAnOkRow() {
        val properties = DtoNullabilityDocument.dtoProperties(Konsist.scopeFromProject())
        val rows = DtoNullabilityDocument.parseRows(document.readText())

        assertTrue("The scope of this rule is empty: no DTO property", properties.isNotEmpty())
        assertTrue("The table of the document is empty", rows.isNotEmpty())
        assertEquals(
            DtoNullabilityDocument.violations(properties, rows).joinToString("\n"),
            emptyList<String>(),
            DtoNullabilityDocument.violations(properties, rows),
        )
    }

    @Test
    fun theProjectScopeFindsTheDtosOfEveryModuleThatOwnsOne() {
        val dtos = DtoNullabilityDocument.dtoProperties(Konsist.scopeFromProject()).map { it.first }.toSet()

        assertTrue(dtos.toString(), dtos.containsAll(listOf("AuthInfoDto", "StatsDto", "VnCardDto", "CharacterDto", "UlistEntryDto", "ImageDto", "VndbPage")))
    }

    @Test
    fun aPropertyWithoutARowFails() {
        val scope = sample("$remote/FooDto.kt" to fooDto)
        val rows = DtoNullabilityDocument.parseRows(table(Triple("FooDto", "a", "ok"), Triple("BarDto", "c", "ok")))

        val violations = DtoNullabilityDocument.violations(DtoNullabilityDocument.dtoProperties(scope), rows)

        assertEquals(violations.joinToString("\n"), 1, violations.size)
        assertTrue(violations.toString(), "FooDto.b" in violations.single())
    }

    @Test
    fun aMismatchRowFails() {
        val scope = sample("$remote/FooDto.kt" to fooDto)
        val rows =
            DtoNullabilityDocument.parseRows(
                table(Triple("FooDto", "a", "ok"), Triple("FooDto", "b", "mismatch"), Triple("BarDto", "c", "ok")),
            )

        val violations = DtoNullabilityDocument.violations(DtoNullabilityDocument.dtoProperties(scope), rows)

        assertEquals(violations.joinToString("\n"), 1, violations.size)
        assertTrue(violations.toString(), "FooDto.b" in violations.single() && "mismatch" in violations.single())
    }

    @Test
    fun aRowOfNothingFails() {
        val scope = sample("$remote/FooDto.kt" to fooDto)
        val rows =
            DtoNullabilityDocument.parseRows(
                table(Triple("FooDto", "a", "ok"), Triple("FooDto", "b", "ok"), Triple("BarDto", "c", "ok"), Triple("BarDto", "gone", "ok")),
            )

        val violations = DtoNullabilityDocument.violations(DtoNullabilityDocument.dtoProperties(scope), rows)

        assertEquals(violations.joinToString("\n"), 1, violations.size)
        assertTrue(violations.toString(), "BarDto.gone" in violations.single())
    }

    @Test
    fun aDuplicatedRowFails() {
        val scope = sample("$remote/FooDto.kt" to fooDto)
        val rows =
            DtoNullabilityDocument.parseRows(
                table(Triple("FooDto", "a", "ok"), Triple("FooDto", "a", "ok"), Triple("FooDto", "b", "ok"), Triple("BarDto", "c", "ok")),
            )

        val violations = DtoNullabilityDocument.violations(DtoNullabilityDocument.dtoProperties(scope), rows)

        assertEquals(violations.joinToString("\n"), 1, violations.size)
        assertTrue(violations.toString(), "FooDto.a" in violations.single())
    }

    @Test
    fun aCompleteTableWithOkRowsPasses() {
        val scope = sample("$remote/FooDto.kt" to fooDto)
        val rows =
            DtoNullabilityDocument.parseRows(
                table(Triple("FooDto", "a", "ok"), Triple("FooDto", "b", "ok"), Triple("BarDto", "c", "ok")),
            )

        assertEquals(emptyList<String>(), DtoNullabilityDocument.violations(DtoNullabilityDocument.dtoProperties(scope), rows))
    }

    @Test
    fun aSerializableClassOutsideARemotePackageIsNotADto() {
        val record = "@Serializable\ninternal data class FooRecord(val a: Int)"
        val scope =
            sample(
                "data/lists/src/main/kotlin/org/vndba/data/lists/database/FooRecord.kt" to "package org.vndba.data.lists.database\n\nimport kotlinx.serialization.Serializable\n\n$record",
                "data/lists/src/main/kotlin/org/vndba/data/lists/remote/NotSerializable.kt" to "package org.vndba.data.lists.remote\n\ndata class Plain(val a: Int)",
            )

        assertEquals(emptyList<Pair<String, String>>(), DtoNullabilityDocument.dtoProperties(scope))
    }

    @Test
    fun theTwoSharedDtoFilesAreDtoFiles() {
        val scope =
            sample(
                "support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel/Dtos.kt" to "package org.vndba.support.vndbmodel\n\n@Serializable\ndata class ImageDto(val id: String? = null)",
                "support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/VndbPage.kt" to "package org.vndba.support.vndbclient\n\n@Serializable\ndata class VndbPage<T>(val more: Boolean = false)",
                "support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/Other.kt" to "package org.vndba.support.vndbclient\n\n@Serializable\ndata class Other(val x: Int)",
            )

        assertEquals(
            listOf("ImageDto" to "id", "VndbPage" to "more"),
            DtoNullabilityDocument.dtoProperties(scope).sortedBy { it.first },
        )
    }

    @Test
    fun onlyTheTableOfSevenColumnsIsRead() {
        val markdown =
            "| DTO | Property | Before | After | Why |\n|---|---|---|---|---|\n| `CharacterDto` | `sex` | a | b | c |\n\n" +
                table(Triple("FooDto", "a", "ok"))

        assertEquals(listOf(DtoNullabilityDocument.Row("FooDto", "a", "ok")), DtoNullabilityDocument.parseRows(markdown))
    }
}
