package org.vndba.data.release.model

import org.vndba.core.logging.ExpectedFailure
import org.vndba.support.vndbmodel.ReleaseId

/** VNDB has no release with this identifier: a normal outcome, so it is not reported. */
class ReleaseNotFoundException(
    id: ReleaseId,
) : Exception("VNDB has no release $id"),
    ExpectedFailure
