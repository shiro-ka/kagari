package dev.dimension.flare.data.datasource.microblog.datasource

import dev.dimension.flare.data.datasource.microblog.handler.RelationHandler
import dev.dimension.flare.data.datasource.microblog.loader.RelationActionType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.route.DeeplinkRoute
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public interface RelationDataSource {
    public val relationHandler: RelationHandler
    public val supportedRelationTypes: Set<RelationActionType>

    public fun kagariReportUserRoute(userKey: MicroBlogKey): DeeplinkRoute? = null
}
