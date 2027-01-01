package org.vndba.data.character.database

/**
 * A cached row that matches the current format and layout but cannot be read. It is not an expected failure, has no
 * cause, and its message holds no byte of the body (`SEC-6`): the Repository reports it once and deletes the row.
 */
internal class CorruptCharacterCacheException(
    kind: CharacterKind,
    ownerId: Int,
) : Exception("The cached row $ownerId of the kind $kind cannot be read")
