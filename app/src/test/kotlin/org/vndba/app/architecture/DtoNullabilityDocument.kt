package org.vndba.app.architecture

import com.lemonappdev.konsist.api.container.KoScope

/**
 * The rule behind `docs/api/dto-nullability.md` (L3-I21): every property of every DTO has a row in the table, every
 * row names a property that exists, and no row has the verdict `mismatch`. Like the rules of [ArchitectureRules], each
 * function takes what it checks as an argument, so that one function runs on the project (it must return nothing) and
 * on a faulty sample (it must return something): QUAL-7.
 */
object DtoNullabilityDocument {
    /** One row of the table of the document: the DTO, the Kotlin name of the property, and the verdict. */
    data class Row(
        val dto: String,
        val property: String,
        val verdict: String,
    )

    /** The columns of the table: DTO, property, JSON path, official type, official nullability, declared, verdict. */
    private const val TABLE_COLUMNS = 7

    /**
     * The rows of the one table of [TABLE_COLUMNS] columns of [markdown]. The other tables of the document have
     * another number of columns, and the header and the separator line are skipped.
     */
    fun parseRows(markdown: String): List<Row> =
        markdown
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("|") && it.endsWith("|") }
            .map { line -> line.trim('|').split('|').map { it.trim() } }
            .filter { it.size == TABLE_COLUMNS && it[0] != "DTO" && !it[0].startsWith("---") }
            .map { Row(dto = it[0].trim('`'), property = it[1].trim('`'), verdict = it[6]) }
            .toList()

    /** A file whose `@Serializable` classes are DTOs: a `remote` package of a `:data` module and the two shared files. */
    private fun isADtoFile(path: String): Boolean {
        val normalized = path.replace('\\', '/')
        val module = ArchitectureRules.moduleOf(normalized) ?: return false
        return (module.startsWith("data/") && "/remote/" in normalized) ||
            (module == "support/vndbmodel" && normalized.endsWith("/Dtos.kt")) ||
            (module == "support/vndbclient" && normalized.endsWith("/VndbPage.kt"))
    }

    /** The `DTO.property` of every property of every `@Serializable` class of a DTO file, in source order. */
    fun dtoProperties(scope: KoScope): List<Pair<String, String>> =
        ArchitectureRules
            .productionFiles(scope)
            .filter { isADtoFile(it.path) }
            .flatMap { file ->
                file
                    .classes(includeNested = true)
                    .filter { it.hasAnnotationWithName("Serializable") }
                    .flatMap { type ->
                        type.primaryConstructor
                            ?.parameters
                            .orEmpty()
                            .map { type.name to it.name }
                    }
            }

    /** The violations of [rows] against [properties]: a missing row, a row of nothing, a duplicate, a bad verdict. */
    fun violations(
        properties: List<Pair<String, String>>,
        rows: List<Row>,
    ): List<String> {
        val declared = properties.toSet()
        val documented = rows.map { it.dto to it.property }
        val missing =
            properties.filterNot { it in documented.toSet() }.map {
                "${it.first}.${it.second}: no row in docs/api/dto-nullability.md (L3-I21)"
            }
        val stale =
            documented.filterNot { it in declared }.map {
                "${it.first}.${it.second}: a row of docs/api/dto-nullability.md names no property (L3-I21)"
            }
        val duplicated =
            documented.groupBy { it }.filterValues { it.size > 1 }.keys.map {
                "${it.first}.${it.second}: more than one row in docs/api/dto-nullability.md (L3-I21)"
            }
        val verdicts =
            rows.filter { it.verdict != "ok" }.map {
                "${it.dto}.${it.property}: the verdict is '${it.verdict}', and only 'ok' is accepted (L3-I21)"
            }
        return missing + stale + duplicated + verdicts
    }
}
