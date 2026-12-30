package org.vndba.feature.vndetails

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.VnId

/** The details of the VN [id] (`ARCH-NAV-1`). */
@Serializable
data class VnDetailsKey(
    val id: VnId,
) : NavKey
