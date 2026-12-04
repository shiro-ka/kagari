@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package dev.dimension.flare.data.translation.image

import dev.dimension.flare.common.UploadMedia
import dev.dimension.flare.data.datastore.model.ImageTranslationConfig
import dev.dimension.flare.data.io.FileStorage
import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.network.ai.AiImagePreparer
import dev.dimension.flare.data.network.applyMedia
import dev.dimension.flare.data.network.mediaHttpClient
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.shared.image.ImageCompressor
import dev.dimension.flare.ui.model.UiMedia
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.Url
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import okio.Buffer
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import okio.Path
import okio.Path.Companion.toPath
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.set
import org.koin.core.annotation.Single
import kotlin.js.js
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Single
internal actual class ImageTranslationRepository(
    private val fileStorage: FileStorage,
    imageCompressor: ImageCompressor,
) {
    private val client: HttpClient by lazy { imageTranslationHttpClient() }
    private val adapters: List<ImageTranslationAdapter> by lazy {
        listOf(
            TencentImageTranslationAdapter(client),
            OpenAIImageTranslationAdapter(client),
            GeminiImageTranslationAdapter(client),
            QwenImageTranslationAdapter(client),
        )
    }
    private val imagePreparer = AiImagePreparer(imageCompressor)
    private val root: Path = fileStorage.dataStoreFile("image_translation")
    private val mutex = Mutex()
    private val cacheMutex = Mutex()
    private var lastTrim = 0L
    private val active = mutableMapOf<Job, Pair<String, String>>()
    private val sessionUrls = mutableMapOf<String, MutableList<String>>()
    private val closedSessions = mutableSetOf<String>()
    private val permits = Semaphore(2)

    actual fun newSession(): String = Uuid.random().toString()

    actual suspend fun translate(
        media: UiMedia.Image,
        owner: MicroBlogKey?,
        config: ImageTranslationConfig,
        target: String,
        session: String,
        regenerate: Boolean,
    ): UiMedia.Image {
        if (!config.configured) throw ImageTranslationException(ImageTranslationError.NotConfigured)
        val job = currentCoroutineContext().job
        val ownerId =
            (owner?.toString() ?: (media.proxy as? ProxyRef.Account)?.accountKey?.toString().orEmpty())
                .encodeUtf8()
                .sha256()
                .hex()
        mutex.withLock {
            if (session in closedSessions) error("Image translation session is closed")
            active[job] = session to ownerId
        }
        var stage = "Download source image"
        try {
            return withTimeout(180_000) {
                permits.withPermit {
                    if (!media.isRemote) throw ImageTranslationException(ImageTranslationError.UnsupportedInput)
                    val original =
                        mediaHttpClient(media.proxy).use { source ->
                            source.prepareGet(media.urlForDownload) { applyMedia(media) }.execute { response ->
                                if (response.status.value !in 200..299) {
                                    throw ImageTranslationException(
                                        ImageTranslationError.Network,
                                        diagnostics = ImageTranslationDiagnostics(httpStatus = response.status.value),
                                    )
                                }
                                download(response.bodyAsChannel())
                            }
                        }
                    stage = "Validate source image"
                    val sourceInfo = inspectStaticImage(original)
                    val access =
                        (
                            media.customHeaders.orEmpty().entries.sortedBy { it.key.lowercase() }.joinToString("\n") {
                                it.key.lowercase() + ":" + it.value
                            } + "|" + media.proxy
                        ).encodeUtf8()
                            .sha256()
                            .hex()
                    val key =
                        listOf(ownerId, access, original.toByteString().sha256().hex(), target, config.fingerprint())
                            .joinToString("|")
                            .encodeUtf8()
                            .sha256()
                            .hex()
                    val identified = owner != null || media.proxy is ProxyRef.Account || media.customHeaders.isNullOrEmpty()
                    val cachePath = root.resolve(ownerId).resolve(key)
                    val cached =
                        if (!regenerate && identified) {
                            cacheOrNull { readCache(cachePath) }
                        } else {
                            null
                        }
                    val bytes =
                        cached ?: run {
                            val input =
                                ImageTranslationInput(
                                    publicUrl =
                                        media.urlForDownload.takeIf {
                                            media.customHeaders.isNullOrEmpty() &&
                                                Url(it).user.isNullOrEmpty() && Url(it).password.isNullOrEmpty()
                                        },
                                    media = UploadMedia.fromBytes("original", original, sourceInfo.mimeType),
                                    prepareImage = { upload ->
                                        val image = imagePreparer.prepare(upload)
                                        UploadMedia.fromBytes("original", image.bytes, image.mimeType)
                                    },
                                )
                            val adapter =
                                adapters.firstOrNull { it.provider == config.provider }
                                    ?: throw ImageTranslationException(ImageTranslationError.NotConfigured)
                            stage = "Translate image"
                            when (val result = adapter.translate(input, config, target)) {
                                is ImageTranslationOutput.Encoded -> {
                                    stage = "Decode translated image"
                                    result.data
                                        .removePrefix("data:")
                                        .let { value ->
                                            if (value.contains(";base64,")) value.substringAfter(";base64,") else value
                                        }.decodeBase64()
                                        ?.toByteArray()
                                        ?: throw ImageTranslationException(ImageTranslationError.InvalidImage)
                                }

                                is ImageTranslationOutput.Remote -> {
                                    stage = "Download translated image"
                                    val url = runCatching { Url(result.url) }.getOrNull()
                                    if (url == null || url.protocol.name !in listOf("http", "https") || !url.user.isNullOrEmpty() ||
                                        !url.password.isNullOrEmpty()
                                    ) {
                                        throw ImageTranslationException(ImageTranslationError.InvalidImage)
                                    }
                                    mediaHttpClient(ProxyRef.Global).use { downloadClient ->
                                        downloadClient.prepareGet(result.url).execute { response ->
                                            if (response.status.value !in 200..299) {
                                                throw ImageTranslationException(
                                                    ImageTranslationError.Network,
                                                    diagnostics = ImageTranslationDiagnostics(httpStatus = response.status.value),
                                                )
                                            }
                                            download(response.bodyAsChannel())
                                        }
                                    }
                                }
                            }
                        }
                    stage = "Validate translated image"
                    val info = inspectStaticImage(bytes)
                    currentCoroutineContext().ensureActive()
                    if (identified && cached == null) {
                        cacheOrNull { writeCache(cachePath, key, bytes, info.mimeType) }
                    }
                    val url = createObjectUrl(bytes.toUint8Array(), info.mimeType)
                    mutex.withLock { sessionUrls.getOrPut(session) { mutableListOf() }.add(url) }
                    media.copy(
                        url = url,
                        previewUrl = url,
                        width = info.width.toFloat(),
                        height = info.height.toFloat(),
                        customHeaders = null,
                        proxy = ProxyRef.Unbound,
                    )
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException && error !is TimeoutCancellationException) throw error
            if (error is ImageTranslationException) throw error.also { if (it.stage == null) it.stage = stage }
            error.addSuppressed(ImageTranslationStageException(stage))
            throw error
        } finally {
            mutex.withLock { active.remove(job) }
        }
    }

    actual suspend fun closeSession(session: String) {
        val (jobs, urls) =
            mutex.withLock {
                closedSessions.add(session)
                active.filterValues { it.first == session }.keys.toList() to sessionUrls.remove(session).orEmpty()
            }
        jobs.forEach { it.cancelAndJoin() }
        urls.forEach(::revokeObjectUrl)
    }

    actual suspend fun clear() {
        cacheMutex.withLock {
            cachedFiles(root).forEach(fileStorage::delete)
            fileStorage.list(root).forEach(fileStorage::delete)
        }
    }

    actual suspend fun size(): Long = cacheMutex.withLock { trimLocked().sumOf { it.size } }

    actual suspend fun removeOwner(owner: MicroBlogKey) {
        val ownerId =
            owner
                .toString()
                .encodeUtf8()
                .sha256()
                .hex()
        val jobs = mutex.withLock { active.filterValues { it.second == ownerId }.keys.toList() }
        jobs.forEach { it.cancelAndJoin() }
        val dir = root.resolve(ownerId)
        cacheMutex.withLock {
            cachedFiles(dir).forEach(fileStorage::delete)
            fileStorage.delete(dir)
        }
    }

    private class CacheEntry(
        val path: Path,
        val lastAccess: Long,
        val size: Long,
    )

    private fun metaPath(path: Path): Path = checkNotNull(path.parent).resolve(path.name + META_SUFFIX)

    private suspend fun readMeta(path: Path): CacheEntry? =
        cacheOrNull {
            val (lastAccess, size) = fileStorage.readAsync(metaPath(path)).decodeToString().split(' ')
            CacheEntry(path, lastAccess.toLong(), size.toLong())
        }

    private suspend fun writeMeta(entry: CacheEntry) {
        val meta = metaPath(entry.path)
        fileStorage.write(meta, UploadMedia.fromBytes(meta.name, "${entry.lastAccess} ${entry.size}".encodeToByteArray(), "text/plain"))
    }

    private fun deleteEntry(path: Path) {
        fileStorage.delete(path)
        fileStorage.delete(metaPath(path))
    }

    private suspend fun readCache(path: Path): ByteArray? =
        cacheMutex.withLock {
            trimSometimesLocked()
            if (!fileStorage.exists(path)) return@withLock null
            val meta = readMeta(path)
            if (meta == null || now() - meta.lastAccess >= ImageTranslationCachePolicy.retentionMillis) {
                deleteEntry(path)
                return@withLock null
            }
            val bytes = fileStorage.readAsync(path)
            cacheOrNull { writeMeta(CacheEntry(path, now(), meta.size)) }
            bytes
        }

    private suspend fun writeCache(
        path: Path,
        key: String,
        bytes: ByteArray,
        mimeType: String,
    ) {
        if (bytes.size > MAX_CACHE_BYTES) return
        cacheMutex.withLock {
            fileStorage.write(path, UploadMedia.fromBytes(key, bytes, mimeType))
            writeMeta(CacheEntry(path, now(), bytes.size.toLong()))
            trimSometimesLocked()
        }
    }

    private suspend fun trimSometimesLocked() {
        if (now() - lastTrim >= TRIM_INTERVAL_MILLIS) trimLocked()
    }

    private suspend fun trimLocked(): List<CacheEntry> {
        lastTrim = now()
        val files = cachedFiles(root)
        val metas = files.filter { it.name.endsWith(META_SUFFIX) }.toSet()
        val current = now()
        val retention = ImageTranslationCachePolicy.retentionMillis
        metas
            .filterNot { meta -> checkNotNull(meta.parent).resolve(meta.name.removeSuffix(META_SUFFIX)) in files }
            .forEach(fileStorage::delete)
        val entries =
            files
                .filterNot { it.name.endsWith(META_SUFFIX) }
                .mapNotNull { path ->
                    val entry = readMeta(path)
                    if (entry == null || current - entry.lastAccess >= retention) {
                        deleteEntry(path)
                        null
                    } else {
                        entry
                    }
                }.sortedBy { it.lastAccess }
                .toMutableList()
        var total = entries.sumOf { it.size }
        while (total > MAX_CACHE_BYTES && entries.isNotEmpty()) {
            val oldest = entries.removeAt(0)
            deleteEntry(oldest.path)
            total -= oldest.size
        }
        return entries
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private fun cachedFiles(dir: Path): List<Path> =
        if (!fileStorage.exists(dir)) {
            emptyList()
        } else {
            fileStorage.list(dir).flatMap { child ->
                val nested = fileStorage.list(child)
                if (nested.isEmpty()) listOf(child) else nested
            }
        }

    private suspend fun inspectStaticImage(bytes: ByteArray): TranslationImageInfo {
        val mimeType = sniffMimeType(bytes) ?: throw ImageTranslationException(ImageTranslationError.InvalidImage)
        if (mimeType == "image/png") rejectAnimatedPng(bytes)
        val done = CompletableDeferred<IntArray?>()
        imageSize(bytes.toUint8Array(), mimeType) { width, height ->
            done.complete(if (width > 0 && height > 0) intArrayOf(width, height) else null)
        }
        val size = done.await() ?: throw ImageTranslationException(ImageTranslationError.InvalidImage)
        return TranslationImageInfo(size[0], size[1], mimeType)
    }

    private fun rejectAnimatedPng(bytes: ByteArray) {
        val buffer = Buffer().write(bytes)
        buffer.skip(8)
        while (buffer.size >= 8) {
            val size = buffer.readInt().toLong() and 0xffffffffL
            val type = buffer.readUtf8(4)
            if (type == "acTL") throw ImageTranslationException(ImageTranslationError.UnsupportedInput)
            if (size + 4 > buffer.size) throw ImageTranslationException(ImageTranslationError.InvalidImage)
            buffer.skip(size + 4)
            if (type == "IEND") break
        }
    }

    private suspend fun download(channel: io.ktor.utils.io.ByteReadChannel): ByteArray {
        val chunk = ByteArray(64 * 1024)
        val output = Buffer()
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = channel.readAvailable(chunk)
            if (read < 0) break
            if (output.size + read > MAX_WORKING_BYTES) throw ImageTranslationException(ImageTranslationError.UnsupportedInput)
            output.write(chunk, 0, read)
        }
        channel.closedCause?.let { throw it }
        return output.readByteArray()
    }

    private suspend fun <T> cacheOrNull(block: suspend () -> T): T? =
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val MAX_WORKING_BYTES = 64L * 1024 * 1024
        const val MAX_CACHE_BYTES = 512L * 1024 * 1024
        const val META_SUFFIX = ".meta"
        const val TRIM_INTERVAL_MILLIS = 10L * 60 * 1000
    }
}

private fun sniffMimeType(bytes: ByteArray): String? {
    fun at(
        index: Int,
        value: Int,
    ) = bytes.size > index && (bytes[index].toInt() and 0xff) == value
    return when {
        at(0, 0xff) && at(1, 0xd8) && at(2, 0xff) -> "image/jpeg"
        at(0, 0x89) && at(1, 0x50) && at(2, 0x4e) && at(3, 0x47) -> "image/png"
        bytes.size >= 12 && bytes.decodeToString(0, 4) == "RIFF" && bytes.decodeToString(8, 12) == "WEBP" -> "image/webp"
        else -> null
    }
}

internal actual fun inspectTranslationImage(path: String): TranslationImageInfo = throw ImageTranslationException(ImageTranslationError.UnsupportedInput)

private fun ByteArray.toUint8Array(): Uint8Array = Uint8Array(size).also { array -> forEachIndexed { i, byte -> array[i] = byte } }

private fun createObjectUrl(
    bytes: Uint8Array,
    mimeType: String,
): String = js("URL.createObjectURL(new Blob([bytes], { type: mimeType }))")

private fun revokeObjectUrl(url: String): Unit = js("URL.revokeObjectURL(url)")

private fun imageSize(
    bytes: Uint8Array,
    mimeType: String,
    done: (Int, Int) -> Unit,
): Unit =
    js(
        "(() => { createImageBitmap(new Blob([bytes], { type: mimeType })).then((image) => { const width = image.width; const height = image.height; image.close(); done(width, height); }, () => done(0, 0)); })()",
    )
