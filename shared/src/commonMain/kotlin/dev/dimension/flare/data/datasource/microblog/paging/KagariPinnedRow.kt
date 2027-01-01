package dev.dimension.flare.data.datasource.microblog.paging

import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiTimelineV2

public const val KAGARI_STATUS_DETAIL_PREFIX: String = "status_detail_"

internal const val KAGARI_PINNED_ROW_SUFFIX: String = ":kagari-pinned"

internal fun UiTimelineV2.Message?.kagariIsPinned(): Boolean = this?.icon == UiIcon.Pin

internal fun UiTimelineV2.Message?.kagariRowSuffix(): String = if (kagariIsPinned()) KAGARI_PINNED_ROW_SUFFIX else ""
