package org.vndba.data.character.model

import org.vndba.core.logging.ExpectedFailure
import org.vndba.support.vndbmodel.CharacterId

/** VNDB has no character with this identifier: a normal outcome, so it is not reported. */
class CharacterNotFoundException(
    id: CharacterId,
) : Exception("VNDB has no character $id"),
    ExpectedFailure
