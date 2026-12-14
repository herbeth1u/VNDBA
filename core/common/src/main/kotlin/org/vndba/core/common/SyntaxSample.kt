package org.vndba.core.common

/**
 * Sample of the syntax forms newer than Kotlin 2.0 that the project may adopt. Detekt 1.23.8 bundles an older
 * compiler and must still parse this file (`QUAL-4`, lot L0). A form that Detekt cannot parse is avoided in the code
 * and recorded in the Errata of `docs/specs/L0.md`.
 */
object SyntaxSample {
    /** A guard condition in a `when` branch (Kotlin 2.2). */
    fun describe(value: Any): String =
        when (value) {
            is Int if value < 0 -> "negative"
            is Int -> "number"
            is String if value.isEmpty() -> "empty"
            is String -> "text"
            else -> "other"
        }

    /** Multi-dollar interpolation (Kotlin 2.2): the doubled prefix keeps a single `$` literal. */
    fun template(name: String): String = $$"price: $5, name: $${name}"

    /** Non-local `break` in an inline lambda (Kotlin 2.2). */
    fun firstPositive(values: List<Int>): Int? {
        var found: Int? = null
        for (value in values) {
            run {
                if (value > 0) {
                    found = value
                    break
                }
            }
        }
        return found
    }

    /** An explicit backing field (Kotlin 2.4): a mutable type inside, a read-only type outside. */
    val names: List<String>
        field = mutableListOf<String>()

    fun addName(name: String) {
        names.add(name)
    }
}
