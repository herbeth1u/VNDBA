package org.vndba.data.config.model

/** The remote configuration. It is always complete: a value that the server does not give is the one of [Default]. */
data class RemoteConfig(
    val errorSampleRate: Double,
    val maxMessageChars: Int,
    val maxErrorsPerProcess: Int,
    /** `major.minor.patch`, or null when there is no minimum. */
    val minSupportedAppVersion: String?,
    val privacyPolicyUrl: String,
    val tokenPageUrl: String,
    val genres: List<String>,
    val listFreshSeconds: Int,
    val listFullReadSeconds: Int,
    val detailsFreshSeconds: Int,
    val releasesFreshSeconds: Int,
    val vndbClient: VndbClientConfig,
) {
    companion object {
        /**
         * The only definition of these defaults (`PREF-1`). To change one, change it here and in the table of
         * `docs/product/preferences.md`.
         */
        val Default: RemoteConfig =
            RemoteConfig(
                errorSampleRate = 1.0,
                maxMessageChars = 300,
                maxErrorsPerProcess = 20,
                minSupportedAppVersion = null,
                privacyPolicyUrl = "https://herbeth1u.github.io/VNDBA/privacy/",
                tokenPageUrl = "https://vndb.org/u/tokens",
                genres =
                    listOf(
                        "Action",
                        "Adventure",
                        "Cars",
                        "Comedy",
                        "Dementia",
                        "Demons",
                        "Drama",
                        "Ecchi",
                        "Fantasy",
                        "Game",
                        "Harem",
                        "Hentai",
                        "Historical",
                        "Horror",
                        "Josei",
                        "Kids",
                        "Magic",
                        "Martial Arts",
                        "Mecha",
                        "Military",
                        "Music",
                        "Mystery",
                        "Parody",
                        "Police",
                        "Psychological",
                        "Romance",
                        "Samurai",
                        "School",
                        "Sci-Fi",
                        "Seinen",
                        "Shoujo",
                        "Shoujo Ai",
                        "Shounen",
                        "Shounen Ai",
                        "Slice of Life",
                        "Space",
                        "Sports",
                        "Super Power",
                        "Supernatural",
                        "Thriller",
                        "Vampire",
                        "Yaoi",
                        "Yuri",
                    ),
                listFreshSeconds = 300,
                listFullReadSeconds = 86_400,
                detailsFreshSeconds = 86_400,
                releasesFreshSeconds = 259_200,
                vndbClient =
                    VndbClientConfig(
                        bucketCapacity = 10,
                        bucketRefillMs = 1_600,
                        maxRetries = 3,
                        backoffSeconds = listOf(2.0, 4.0, 8.0),
                        maxRetryAfterSeconds = 30,
                        maxPages = 500,
                        maxResultsPerPage = 100,
                        maxFilterPredicates = 1_000,
                        maxIdsInOr = 100,
                        connectTimeoutSeconds = 10.0,
                        socketTimeoutSeconds = 10.0,
                        callTimeoutSeconds = 15.0,
                        maxErrorBodyChars = 200,
                    ),
            )
    }
}
