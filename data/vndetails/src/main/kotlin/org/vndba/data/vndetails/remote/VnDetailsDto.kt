package org.vndba.data.vndetails.remote

/**
 * The six parts of one VN, each decoded from the one element of `POST /vn`. Not `@Serializable`: the DataSource
 * builds it.
 */
internal data class VnDetailsDto(
    val summary: VnSummaryDto,
    val tags: VnTagsDto,
    val screenshots: VnScreenshotsDto,
    val staff: VnStaffDto,
    val relations: VnRelationsDto,
    val links: VnLinksDto,
)
