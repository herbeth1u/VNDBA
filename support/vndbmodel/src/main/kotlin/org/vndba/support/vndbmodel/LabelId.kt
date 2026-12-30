package org.vndba.support.vndbmodel

/** The smallest id of a custom label (`API-PIT-27`). */
private const val CUSTOM_LABEL_MIN_ID = 10

/** A label of VNDB, as an entry of a list refers to it. */
sealed interface LabelId {
    val id: Int

    /** The labels 1 to 6, the same for every user (`API-PIT-26`). */
    @Suppress("MagicNumber") // The ids of VNDB.
    enum class BuiltIn(
        override val id: Int,
    ) : LabelId {
        Playing(1),
        Finished(2),
        Stalled(3),
        Dropped(4),
        Wishlist(5),
        Blacklist(6),
    }

    /** A label that the user created. */
    data class Custom(
        override val id: Int,
    ) : LabelId {
        init {
            require(
                id >= CUSTOM_LABEL_MIN_ID,
            ) { "A custom label id is $CUSTOM_LABEL_MIN_ID or more, was $id (API-PIT-27)" }
        }
    }

    /** An id that is neither, such as 0 "No label" and 7 "Voted". The app does not show it. */
    data class Other(
        override val id: Int,
    ) : LabelId

    companion object {
        fun of(id: Int): LabelId =
            BuiltIn.entries.find { it.id == id } ?: if (id >= CUSTOM_LABEL_MIN_ID) Custom(id) else Other(id)
    }
}
