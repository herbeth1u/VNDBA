package org.vndba.domain.descriptionparser

/** Reads the BBCode of a text of VNDB as the site does, and never throws (`API-PIT-10`). */
class ParseDescriptionUseCase {
    /** The parts of [raw], in order. Empty when [raw] has no visible character. */
    operator fun invoke(raw: String): List<DescriptionPart> = partsOf(PieceReader(raw.replace("\r", "")).read())
}
