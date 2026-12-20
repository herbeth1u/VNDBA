package org.vndba.support.vndbclient

/** Where the API is. [baseUrl] has no trailing slash: a path always starts with `/`. */
data class VndbConfig(
    val baseUrl: String = "https://api.vndb.org/kana",
) {
    init {
        require(baseUrl.isNotBlank() && !baseUrl.endsWith("/")) { "baseUrl must not be blank or end with a slash" }
    }
}
