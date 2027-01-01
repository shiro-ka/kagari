package dev.dimension.flare.data.datasource.bluesky

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariPostEditTest {
    private val record =
        Json.parseToJsonElement(
            """
            {
              "text": "hello",
              "embed": {
                "${'$'}type": "app.bsky.embed.recordWithMedia",
                "media": {
                  "${'$'}type": "app.bsky.embed.images",
                  "images": [
                    { "alt": "first", "image": {} },
                    { "alt": "second", "image": {} }
                  ]
                },
                "record": { "record": { "uri": "at://x", "cid": "y" } }
              }
            }
            """.trimIndent(),
        ).jsonObject

    @Test
    fun altsAreReadInOrder() {
        assertEquals(listOf("first", "second"), kagariAltSlots(record).map { it.alt })
    }

    @Test
    fun editedAltsLandOnTheSameImages() {
        val edited = kagariEditedPostRecord(record, "hello", listOf("one", "two"))!!
        val images =
            edited["embed"]!!
                .jsonObject["media"]!!
                .jsonObject["images"]!!
                .jsonArray
                .map { (it as JsonObject)["alt"]!!.jsonPrimitive.content }
        assertEquals(listOf("one", "two"), images)
        assertEquals(listOf("one", "two"), kagariAltSlots(edited).map { it.alt })
    }
}
