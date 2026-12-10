package dev.dimension.flare.data.network.mastodon.api

import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.DELETE
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Header
import de.jensklingenberg.ktorfit.http.POST
import dev.dimension.flare.data.network.mastodon.api.model.Emoji
import dev.dimension.flare.data.network.mastodon.api.model.Marker
import dev.dimension.flare.data.network.mastodon.api.model.MarkerUpdate

internal interface MastodonResources {
    @GET("api/v1/custom_emojis")
    suspend fun emojis(): List<Emoji>

    @GET("api/v1/markers?timeline[]=notifications")
    suspend fun notificationMarkers(): Marker

    @POST("api/v1/markers")
    suspend fun updateMarker(
        @Body data: MarkerUpdate,
        @Header("Content-Type") contentType: String = "application/json",
    )

    @POST("api/v1/push/subscription")
    @FormUrlEncoded
    suspend fun kagariSubscribePush(
        @Field("subscription[endpoint]") endpoint: String,
        @Field("subscription[keys][p256dh]") p256dh: String,
        @Field("subscription[keys][auth]") auth: String,
        @Field("subscription[standard]") standard: Boolean = true,
        @Field("data[policy]") policy: String = "all",
        @Field("data[alerts][mention]") mention: Boolean = true,
        @Field("data[alerts][status]") status: Boolean = true,
        @Field("data[alerts][reblog]") reblog: Boolean = true,
        @Field("data[alerts][follow]") follow: Boolean = true,
        @Field("data[alerts][follow_request]") followRequest: Boolean = true,
        @Field("data[alerts][favourite]") favourite: Boolean = true,
        @Field("data[alerts][poll]") poll: Boolean = true,
        @Field("data[alerts][update]") update: Boolean = true,
        @Field("data[alerts][quote]") quote: Boolean = true,
    )

    @DELETE("api/v1/push/subscription")
    suspend fun kagariDeletePushSubscription()
}
