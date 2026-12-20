package dev.dimension.flare.ui.presenter.profile

import dev.dimension.flare.data.datasource.microblog.KagariProfileImage
import dev.dimension.flare.data.datasource.microblog.KagariProfileImageChanges
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
@OptIn(ExperimentalEncodingApi::class)
public fun kagariDecodeWebProfileImages(value: String): KagariProfileImageChanges {
    if (value.isBlank()) return KagariProfileImageChanges()
    val root = Json.parseToJsonElement(value).jsonObject

    fun string(
        item: JsonObject,
        name: String,
    ): String? = (item[name] as? JsonPrimitive)?.contentOrNull

    fun image(name: String): KagariProfileImage? {
        val item = root[name] as? JsonObject ?: return null
        val bytes = string(item, "bytesBase64") ?: return null
        return KagariProfileImage(
            bytes = Base64.decode(bytes),
            mimeType = string(item, "mimeType") ?: "image/jpeg",
        )
    }
    return KagariProfileImageChanges(
        avatar = image("avatar"),
        banner = image("banner"),
        removeBanner = root["removeBanner"]?.jsonPrimitive?.booleanOrNull == true,
    )
}
