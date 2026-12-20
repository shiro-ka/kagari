package dev.dimension.flare.data.datasource.microblog

public interface KagariPushSource {
    public suspend fun kagariPushServerKey(): String?

    public suspend fun kagariSubscribePush(
        endpoint: String,
        publicKey: String,
        auth: String,
    )

    public suspend fun kagariUnsubscribePush()
}
