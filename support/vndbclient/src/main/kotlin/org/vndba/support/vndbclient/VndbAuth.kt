package org.vndba.support.vndbclient

/**
 * Whether a request carries the user's token. Only [VndbApi] writes the `Authorization` header (`SEC-2`, `L2-I5`).
 */
sealed interface VndbAuth {
    data object Anonymous : VndbAuth

    /**
     * The token must be non-blank and hold no whitespace (no header injection). It is deliberately not a data class:
     * `toString`, `copy` and `component1` would expose the value.
     */
    class Token(
        val value: String,
    ) : VndbAuth {
        init {
            require(
                value.isNotBlank() && value.none { it.isWhitespace() },
            ) { "A token is not blank and has no whitespace" }
        }

        override fun toString(): String = "VndbAuth.Token(***)"
    }
}
