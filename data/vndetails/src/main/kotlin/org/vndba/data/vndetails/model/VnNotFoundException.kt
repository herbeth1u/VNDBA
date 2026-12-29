package org.vndba.data.vndetails.model

import org.vndba.core.logging.ExpectedFailure
import org.vndba.support.vndbmodel.VnId

/** VNDB has no VN with this identifier: a normal outcome, so it is not reported. */
class VnNotFoundException(
    id: VnId,
) : Exception("VNDB has no VN $id"),
    ExpectedFailure
