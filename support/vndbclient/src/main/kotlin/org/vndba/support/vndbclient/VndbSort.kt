package org.vndba.support.vndbclient

// The sort keys of `Filters and sorting`, without the deprecated `popularity` (`API-PIT-19`).

enum class VnSort(
    val key: String,
) {
    Id("id"),
    Title("title"),
    Released("released"),
    Rating("rating"),
    VoteCount("votecount"),
    SearchRank("searchrank"),
}

enum class UlistSort(
    val key: String,
) {
    Id("id"),
    Title("title"),
    Released("released"),
    Rating("rating"),
    VoteCount("votecount"),
    Voted("voted"),
    Vote("vote"),
    Added("added"),
    LastMod("lastmod"),
    Started("started"),
    Finished("finished"),
    SearchRank("searchrank"),
}

enum class ReleaseSort(
    val key: String,
) {
    Id("id"),
    Title("title"),
    Released("released"),
    SearchRank("searchrank"),
}

enum class CharacterSort(
    val key: String,
) {
    Id("id"),
    Name("name"),
    SearchRank("searchrank"),
}

internal const val SEARCH_RANK_KEY = "searchrank"
