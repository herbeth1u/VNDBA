package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

/** The ten cards of the table "The fixture of the 72 states" of `docs/specs/L3/tests.md`. */
@Suppress("LongParameterList")
private fun card(
    id: Int,
    title: String,
    alttitle: String?,
    released: String?,
    length: Int?,
    lengthMinutes: Int?,
    rating: Double?,
    votecount: Int?,
    vote: Int?,
    labelIds: List<Int>,
) = VnListCard(
    id = VnId(id),
    title = title,
    alttitle = alttitle,
    olang = null,
    image = null,
    released = Released.parse(released),
    length = length,
    lengthMinutes = lengthMinutes,
    lengthVotes = null,
    rating = rating,
    votecount = votecount,
    vote = vote,
    voted = null,
    added = Instant.ofEpochSecond(id.toLong()),
    lastmod = Instant.ofEpochSecond(id.toLong()),
    notes = null,
    labels = labelIds.map { LabelId.of(it) },
)

/** `É` is U+00C9 and `é` is U+00E9. */
fun fixtureCards(): List<VnListCard> =
    listOf(
        card(1, "Éclat", null, "2022-12-31", 3, 700, 82.0, 100, 90, listOf(2, 10)),
        card(2, "eclair", "エクレア", "2022-12", 3, null, 75.0, 300, null, listOf(1, 11)),
        card(3, "Alpha", "アルファ", "2022", 2, 150, null, 0, 80, listOf(4, 11)),
        card(4, "beta", " ", "TBA", null, null, 60.0, 50, 85, listOf(2, 5)),
        card(5, "Gamma", "ガンマ", null, 5, 3600, 90.0, 900, 100, listOf(2, 10, 11)),
        card(6, "ZETA", "ゼータ", "2019-05-17", 1, 60, 70.0, 300, 70, listOf(3)),
        card(7, "Delta", "デルタ", "2019-05", 4, 2000, 88.0, null, null, listOf(6)),
        card(8, "épsilon", "イプシロン", "2019", 2, 120, 66.5, 5, 89, listOf(1, 5, 10)),
        card(9, "Eta", "エタ", "2022-12-31", 3, 600, 75.0, 300, 80, emptyList()),
        card(10, "Theta", "テータ", "unknown-date", 3, null, 75.0, 20, 10, listOf(11)),
    )

/** F0 to F3 of the table "The four filter combinations", with the given sort. */
fun fixtureCriteria(
    filter: Int,
    sort: VnListSort,
    direction: SortDirection,
): VnListCriteria =
    when (filter) {
        0 -> {
            VnListCriteria(sort = sort, direction = direction)
        }

        1 -> {
            VnListCriteria(sort = sort, direction = direction, status = VnListStatus.Finished)
        }

        2 -> {
            VnListCriteria(
                sort = sort,
                direction = direction,
                wishlist = WishlistGroup.Wishlist,
                votes = setOf(VoteSelection.AnyVote),
            )
        }

        3 -> {
            VnListCriteria(
                sort = sort,
                direction = direction,
                votes = setOf(VoteSelection.Range(80, 89), VoteSelection.NoVote),
                customLabelIds = setOf(10, 11),
            )
        }

        else -> {
            error("Unknown filter F$filter")
        }
    }

/** The ids that F0 to F3 keep. */
fun kept(filter: Int): Set<Int> =
    when (filter) {
        0 -> (1..10).toSet()
        1 -> setOf(1, 4, 5)
        2 -> setOf(4, 8)
        3 -> setOf(2, 3, 8)
        else -> error("Unknown filter F$filter")
    }

private val ASC = SortDirection.Ascending
private val DESC = SortDirection.Descending

/**
 * The golden order of F0, computed by the independent script of `docs/specs/L3/references.md`. The two orders of the
 * status are written by hand from the rule of the ADR 0033: `lastmod` is the id, so the larger id comes first in a status.
 */
val GOLDEN: Map<Pair<VnListSort, SortDirection>, List<Int>> =
    mapOf(
        (VnListSort.Id to ASC) to listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
        (VnListSort.Id to DESC) to listOf(10, 9, 8, 7, 6, 5, 4, 3, 2, 1),
        (VnListSort.TitleRomanized to ASC) to listOf(3, 4, 7, 2, 1, 8, 9, 5, 10, 6),
        (VnListSort.TitleRomanized to DESC) to listOf(6, 10, 5, 9, 8, 1, 2, 7, 4, 3),
        (VnListSort.TitleOriginal to ASC) to listOf(4, 1, 3, 8, 2, 9, 5, 6, 10, 7),
        (VnListSort.TitleOriginal to DESC) to listOf(7, 10, 6, 5, 9, 2, 8, 3, 1, 4),
        (VnListSort.ReleaseDate to ASC) to listOf(6, 7, 8, 1, 9, 2, 3, 4, 5, 10),
        (VnListSort.ReleaseDate to DESC) to listOf(4, 3, 2, 1, 9, 8, 7, 6, 5, 10),
        (VnListSort.Length to ASC) to listOf(6, 8, 3, 9, 1, 2, 10, 7, 5, 4),
        (VnListSort.Length to DESC) to listOf(5, 7, 1, 9, 2, 10, 3, 8, 6, 4),
        (VnListSort.Popularity to ASC) to listOf(3, 8, 10, 4, 1, 2, 6, 9, 5, 7),
        (VnListSort.Popularity to DESC) to listOf(5, 2, 6, 9, 1, 4, 10, 8, 3, 7),
        (VnListSort.Rating to ASC) to listOf(4, 8, 6, 2, 9, 10, 1, 7, 5, 3),
        (VnListSort.Rating to DESC) to listOf(5, 7, 1, 2, 9, 10, 6, 8, 4, 3),
        (VnListSort.Status to ASC) to listOf(8, 2, 5, 4, 1, 6, 3, 10, 9, 7),
        (VnListSort.Status to DESC) to listOf(3, 6, 5, 4, 1, 8, 2, 10, 9, 7),
        (VnListSort.Vote to ASC) to listOf(10, 6, 3, 9, 4, 8, 1, 5, 2, 7),
        (VnListSort.Vote to DESC) to listOf(5, 1, 8, 4, 3, 9, 6, 10, 2, 7),
    )

fun List<VnListCard>.numbers(): List<Int> = map { it.id.number }
