package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.bluesky.KagariProfileDraft
import dev.dimension.flare.data.datasource.bluesky.KagariProfileLink
import dev.dimension.flare.data.datasource.microblog.KagariProfileImage
import dev.dimension.flare.data.datasource.microblog.KagariProfileImageChanges
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@WebPresenter("kagariBlueskyProfileEdit")
public class KagariBlueskyWebProfileEditPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariBlueskyWebProfileEditState>() {
    @Composable
    override fun body(): KagariBlueskyWebProfileEditState {
        val editor = remember(accountKey) { KagariBlueskyProfileEditPresenter(accountKey) }
        val state = editor.body()
        return object : KagariBlueskyWebProfileEditState {
            override val draft: UiState<KagariProfileDraft> = state.draft
            override val saving: Boolean = state.saving

            override fun save(
                displayName: String,
                description: String,
                pronouns: String,
                linksJson: String,
                imagesJson: String,
                onResult: (Boolean) -> Unit,
            ) {
                val before = state.draft.takeSuccess() ?: return onResult(false)
                val after =
                    runCatching {
                        before.copy(
                            displayName = displayName,
                            description = description,
                            pronouns = pronouns,
                            links = decodeLinks(linksJson),
                        )
                    }.getOrNull() ?: return onResult(false)
                val images = runCatching { decodeImages(imagesJson) }.getOrNull() ?: return onResult(false)
                state.save(after, images, onResult)
            }
        }
    }
}

private fun decodeLinks(value: String): List<KagariProfileLink> {
    if (value.isBlank()) return emptyList()
    return Json.parseToJsonElement(value).jsonArray.map { element ->
        val item = element.jsonObject
        KagariProfileLink(
            url = item.string("url").orEmpty(),
            title = item.string("title").orEmpty(),
            uri = item.string("uri"),
            cid = item.string("cid"),
        )
    }
}

@OptIn(ExperimentalEncodingApi::class)
private fun decodeImages(value: String): KagariProfileImageChanges {
    if (value.isBlank()) return KagariProfileImageChanges()
    val root = Json.parseToJsonElement(value).jsonObject
    fun image(name: String): KagariProfileImage? {
        val item = root[name] as? JsonObject ?: return null
        val bytes = item.string("bytesBase64") ?: return null
        return KagariProfileImage(
            bytes = Base64.decode(bytes),
            mimeType = item.string("mimeType") ?: "image/jpeg",
        )
    }
    return KagariProfileImageChanges(
        avatar = image("avatar"),
        banner = image("banner"),
        removeBanner = root["removeBanner"]?.jsonPrimitive?.booleanOrNull == true,
    )
}

private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

@Immutable
public interface KagariBlueskyWebProfileEditState {
    public val draft: UiState<KagariProfileDraft>
    public val saving: Boolean

    public fun save(
        displayName: String,
        description: String,
        pronouns: String,
        linksJson: String,
        imagesJson: String,
        onResult: (Boolean) -> Unit,
    )
}
