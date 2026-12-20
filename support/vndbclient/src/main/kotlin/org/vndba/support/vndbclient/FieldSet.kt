package org.vndba.support.vndbclient

/** The `fields` of a query: a comma-separated list of dotted names, with no blank, no whitespace and no empty name. */
@JvmInline
value class FieldSet(
    val value: String,
) {
    init {
        require(value.isNotEmpty() && value.none { it.isWhitespace() } && value.split(',').none { it.isEmpty() }) {
            "A field set is a comma-separated list of names without whitespace"
        }
    }
}

fun fieldSetOf(vararg parts: String): FieldSet = FieldSet(parts.joinToString(","))
