package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.GetProfileQueryParams
import com.atproto.repo.CreateRecordRequest
import com.atproto.repo.DeleteRecordRequest
import dev.dimension.flare.data.datasource.microblog.KagariProfileDraftImages
import dev.dimension.flare.data.datasource.microblog.KagariProfileEditor
import dev.dimension.flare.data.datasource.microblog.KagariProfileImageChanges
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import sh.christian.ozone.api.Did
import sh.christian.ozone.api.Nsid
import sh.christian.ozone.api.RKey
import kotlin.time.Clock

public data class KagariProfileLink(
    val url: String,
    val title: String,
    val uri: String? = null,
    val cid: String? = null,
)

public data class KagariProfileDraft(
    val displayName: String,
    val description: String,
    val pronouns: String,
    val links: List<KagariProfileLink>,
    override val avatarUrl: String?,
    override val bannerUrl: String?,
    val recordCid: String? = null,
) : KagariProfileDraftImages

private const val LINK_COLLECTION = "app.bsky.actor.link"

public class KagariProfileChangedException : IllegalStateException("The profile was changed elsewhere")

internal class KagariBlueskyProfileEditor(
    private val dataSource: BlueskyDataSource,
) : KagariProfileEditor<KagariProfileDraft> {
    override suspend fun load(): KagariProfileDraft {
        val service = dataSource.pdsService()
        val did = Did(did = dataSource.accountKey.id)
        val stored = service.kagariProfileRecordWithCid(did)
        val record = stored.value
        val view = service.getProfile(GetProfileQueryParams(actor = did)).requireSuccess()
        return KagariProfileDraft(
            displayName = record.string("displayName"),
            description = record.string("description"),
            pronouns = record.string("pronouns"),
            links = service.linksOf(did, record),
            avatarUrl = view.avatar?.uri,
            bannerUrl = view.banner?.uri,
            recordCid = stored.cid?.cid,
        )
    }

    override suspend fun save(
        before: KagariProfileDraft,
        after: KagariProfileDraft,
        images: KagariProfileImageChanges,
    ) {
        val service = dataSource.pdsService()
        val repo = Did(did = dataSource.accountKey.id)
        val stored = service.kagariProfileRecordWithCid(repo)
        if (stored.cid?.cid != before.recordCid) throw KagariProfileChangedException()
        val updated = stored.value.toMutableMap()
        updated["\$type"] = JsonPrimitive("app.bsky.actor.profile")
        updated.setOrRemove("displayName", after.displayName)
        updated.setOrRemove("description", after.description)
        updated.setOrRemove("pronouns", after.pronouns)
        images.avatar?.let {
            updated["avatar"] = service.uploadBlob(it.bytes).requireSuccess().blob.bskyJson().decodeAs<JsonObject>()
        }
        val banner = images.banner
        if (banner != null) {
            updated["banner"] = service.uploadBlob(banner.bytes).requireSuccess().blob.bskyJson().decodeAs<JsonObject>()
        } else if (images.removeBanner) {
            updated.remove("banner")
        }
        val createdUris = mutableListOf<String>()
        val refs =
            try {
                val made =
                    after.links.map { link ->
                        val same = before.links.firstOrNull { it.uri != null && it.uri == link.uri }
                        if (same != null && same.url == link.url && same.title == link.title && same.cid != null) {
                            same.uri!! to same.cid
                        } else {
                            val created =
                                service
                                    .createRecord(
                                        CreateRecordRequest(
                                            repo = repo,
                                            collection = Nsid(LINK_COLLECTION),
                                            record =
                                                buildJsonObject {
                                                    put("\$type", LINK_COLLECTION)
                                                    put("url", link.url)
                                                    if (link.title.isNotBlank()) put("title", link.title)
                                                    put("createdAt", Clock.System.now().toString())
                                                }.bskyJson(),
                                        ),
                                    ).requireSuccess()
                            createdUris += created.uri.atUri
                            created.uri.atUri to created.cid.cid
                        }
                    }
                if (made.isEmpty()) {
                    updated.remove("links")
                } else {
                    updated["links"] =
                        JsonArray(
                            made.map { (uri, cid) ->
                                buildJsonObject {
                                    put("uri", uri)
                                    put("cid", cid)
                                }
                            },
                        )
                }
                service.kagariPutProfileRecord(repo, JsonObject(updated), swapRecord = stored.cid)
                made
            } catch (cause: Exception) {
                createdUris.forEach { uri -> runCatching { service.deleteLinkRecord(repo, uri) } }
                throw cause
            }
        val keptUris = refs.map { it.first }.toSet()
        before.links
            .mapNotNull { it.uri }
            .filterNot { it in keptUris }
            .forEach { uri -> runCatching { service.deleteLinkRecord(repo, uri) } }
    }
}

private suspend fun BlueskyService.linksOf(
    repo: Did,
    record: JsonObject,
): List<KagariProfileLink> =
    (record["links"] as? JsonArray)
        .orEmpty()
        .mapNotNull { ref ->
            val refObject = ref as? JsonObject ?: return@mapNotNull null
            val uri = refObject.string("uri").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val link =
                kagariGetRecordWithCid(repo, LINK_COLLECTION, RKey(uri.substringAfterLast('/')))
                    ?: return@mapNotNull null
            val value = link.value.decodeAs<JsonObject>()
            KagariProfileLink(
                url = value.string("url"),
                title = value.string("title"),
                uri = uri,
                cid = link.cid?.cid ?: refObject.string("cid").takeIf { it.isNotEmpty() },
            )
        }

private suspend fun BlueskyService.deleteLinkRecord(
    repo: Did,
    uri: String,
) {
    deleteRecord(
        DeleteRecordRequest(
            repo = repo,
            collection = Nsid(LINK_COLLECTION),
            rkey = RKey(uri.substringAfterLast('/')),
        ),
    ).requireSuccess()
}

private fun JsonObject.string(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

private fun MutableMap<String, kotlinx.serialization.json.JsonElement>.setOrRemove(
    key: String,
    value: String,
) {
    if (value.isBlank()) remove(key) else this[key] = JsonPrimitive(value)
}
