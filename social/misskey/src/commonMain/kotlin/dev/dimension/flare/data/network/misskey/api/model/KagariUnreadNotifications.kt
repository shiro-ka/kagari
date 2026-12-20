package dev.dimension.flare.data.network.misskey.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class KagariEmptyRequest

@Serializable
internal data class KagariUnreadNotifications(
    @SerialName("unreadNotificationsCount")
    val unreadNotificationsCount: Int? = null,
    @SerialName("hasUnreadNotification")
    val hasUnreadNotification: Boolean? = null,
)
