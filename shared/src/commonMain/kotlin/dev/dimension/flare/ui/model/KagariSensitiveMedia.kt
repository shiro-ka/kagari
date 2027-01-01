package dev.dimension.flare.ui.model

public fun UiTimelineV2.Post.kagariCoversSensitiveMedia(
    showSensitiveContent: Boolean,
    showWarnedLabels: Boolean,
): Boolean = !showSensitiveContent || (kagariLabelSensitive && !(showWarnedLabels && kagariLabelWarnOnly))
