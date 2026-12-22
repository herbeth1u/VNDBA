package org.vndba.support.vndbclient

/**
 * Whether a request carries the user's token. Only [VndbApi] writes the `Authorization` header (`SEC-2`, `L2-I5`).
 */
sealed interface VndbAuth {
    data object Anonymous : VndbAuth

    /**
     * The token must be sendable ([isSendable]), which also prevents a header injection. It is deliberately not a data
     * class: `toString`, `copy` and `component1` would expose the value.
     */
    class Token(
        val value: String,
    ) : VndbAuth {
        init {
            require(
                isSendable(value),
            ) { "A token is not blank and holds only characters that an HTTP header can carry" }
        }

        override fun toString(): String = "VndbAuth.Token(***)"

        companion object {
            /**
             * Whether [value] can be sent in the `Authorization` header: not empty, and visible ASCII characters only.
             * It says nothing about the format of a VNDB token.
             */
            fun isSendable(value: String): Boolean = value.isNotEmpty() && value.all { it in '!'..'~' }
        }
    }
}
