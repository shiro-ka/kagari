package dev.dimension.flare.ui.model.mapper

import dev.dimension.flare.common.isWebPlatform
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import dev.dimension.flare.data.datasource.microblog.PostActionFamily
import dev.dimension.flare.data.network.xqt.XQT_JSON
import dev.dimension.flare.data.network.xqt.model.Entities
import dev.dimension.flare.data.network.xqt.model.Hashtag
import dev.dimension.flare.data.network.xqt.model.NoteTweet
import dev.dimension.flare.data.network.xqt.model.NoteTweetResult
import dev.dimension.flare.data.network.xqt.model.NoteTweetResultData
import dev.dimension.flare.data.network.xqt.model.NoteTweetResultRichText
import dev.dimension.flare.data.network.xqt.model.NoteTweetResultRichTextTag
import dev.dimension.flare.data.network.xqt.model.Tweet
import dev.dimension.flare.data.network.xqt.model.TweetCard
import dev.dimension.flare.data.network.xqt.model.TweetCardLegacy
import dev.dimension.flare.data.network.xqt.model.TweetCardLegacyBindingValue
import dev.dimension.flare.data.network.xqt.model.TweetCardLegacyBindingValueData
import dev.dimension.flare.data.network.xqt.model.TweetLegacy
import dev.dimension.flare.data.network.xqt.model.TweetView
import dev.dimension.flare.data.network.xqt.model.TwitterArticle
import dev.dimension.flare.data.network.xqt.model.TwitterArticleBlock
import dev.dimension.flare.data.network.xqt.model.TwitterArticleContentState
import dev.dimension.flare.data.network.xqt.model.TwitterArticleEntity
import dev.dimension.flare.data.network.xqt.model.TwitterArticleEntityData
import dev.dimension.flare.data.network.xqt.model.TwitterArticleEntityEntry
import dev.dimension.flare.data.network.xqt.model.TwitterArticleEntityRange
import dev.dimension.flare.data.network.xqt.model.TwitterArticleInlineStyleRange
import dev.dimension.flare.data.network.xqt.model.TwitterArticleMedia
import dev.dimension.flare.data.network.xqt.model.TwitterArticleMediaInfo
import dev.dimension.flare.data.network.xqt.model.TwitterArticleMediaItem
import dev.dimension.flare.data.network.xqt.model.TwitterArticleResult
import dev.dimension.flare.data.network.xqt.model.TwitterArticleResults
import dev.dimension.flare.data.network.xqt.model.User
import dev.dimension.flare.data.network.xqt.model.UserLegacy
import dev.dimension.flare.data.network.xqt.model.UserMention
import dev.dimension.flare.data.network.xqt.model.UserResultCore
import dev.dimension.flare.data.network.xqt.model.UserResults
import dev.dimension.flare.data.network.xqt.model.XqtUrl
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiArticleAuthor
import dev.dimension.flare.ui.model.UiArticleBlock
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.render.RenderContent
import dev.dimension.flare.ui.render.RenderRun
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.KagariHideReplyRoute
import dev.dimension.flare.ui.route.KagariMuteThreadRoute
import dev.dimension.flare.ui.route.KagariPinPostRoute
import kotlinx.serialization.json.JsonElement
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.plugin.module.dsl.modules
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class XQTTest {
    @BeforeTest
    fun setup() {
        startKoin {
            modules(XqtRenderTestModule::class)
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    private val accountKey = MicroBlogKey("test_id", "example.com")

    @Test
    fun renderUser_nativeHandleOmitsHostWithoutChangingIdentity() {
        val user = createUser(screenName = "flare_dev").render(MicroBlogKey("account", "x.com"))

        assertEquals("@flare_dev@x.com", user.handle.canonical)
        assertEquals(if (isWebPlatform) "@flare_dev@x.com" else "@flare_dev", user.handle.display)
    }

    @Test
    fun parseXQTCustomDateTime_appliesTimezoneOffset() {
        val parsedPlus = parseXQTCustomDateTime("Wed Mar 04 14:17:49 +0900 2026")
        val parsedMinus = parseXQTCustomDateTime("Wed Mar 04 14:17:49 -0500 2026")

        assertEquals(Instant.parse("2026-03-04T05:17:49Z"), parsedPlus)
        assertEquals(Instant.parse("2026-03-04T19:17:49Z"), parsedMinus)
    }

    @Test
    fun parseXQTCustomDateTime_supportsDoubleSpacesInDayField() {
        val parsed = parseXQTCustomDateTime("Wed Mar  4 14:17:49 +0000 2026")

        assertEquals(Instant.parse("2026-03-04T14:17:49Z"), parsed)
    }

    @Test
    fun renderStatus_articleCard_usesGenericArticleRouteWithStatusKey() {
        val tweet =
            createArticleTweet(
                id = "tweet-123",
                article =
                    TwitterArticleResult(
                        title = "Article title",
                        previewText = "Article preview",
                    ),
            )

        val card = tweet.renderStatus(accountKey).card
        val route = DeeplinkRoute.parse(card?.url.orEmpty())

        val articleRoute = assertIs<DeeplinkRoute.Article>(route)
        assertEquals(MicroBlogKey("tweet-123", accountKey.host), articleRoute.articleKey)
        assertEquals("Article title", card?.title)
    }

    @Test
    fun renderArticle_outputsGenericArticleBlocksAndImageBlocks() {
        val articleImageUrl = "https://pbs.twimg.com/article/image.jpg"
        val tweet =
            createArticleTweet(
                id = "tweet-456",
                user = createUser(id = "user-456", screenName = "flare_dev"),
                article =
                    TwitterArticleResult(
                        title = "Longform title",
                        previewText = "Longform preview",
                        coverMedia =
                            TwitterArticleMedia(
                                mediaId = "cover",
                                mediaInfo =
                                    TwitterArticleMediaInfo(
                                        originalImgUrl = "https://pbs.twimg.com/article/cover.jpg",
                                        originalImgWidth = 1200,
                                        originalImgHeight = 630,
                                    ),
                            ),
                        mediaEntities =
                            listOf(
                                TwitterArticleMedia(
                                    mediaId = "media-1",
                                    mediaInfo =
                                        TwitterArticleMediaInfo(
                                            originalImgUrl = articleImageUrl,
                                            originalImgWidth = 800,
                                            originalImgHeight = 600,
                                        ),
                                ),
                            ),
                        contentState =
                            TwitterArticleContentState(
                                blocks =
                                    listOf(
                                        TwitterArticleBlock(
                                            key = "text-block",
                                            text = "Hello link",
                                            type = "header-one",
                                            entityRanges =
                                                listOf(
                                                    TwitterArticleEntityRange(
                                                        key = 0,
                                                        offset = 6,
                                                        length = 4,
                                                    ),
                                                ),
                                            inlineStyleRanges =
                                                listOf(
                                                    TwitterArticleInlineStyleRange(
                                                        offset = 0,
                                                        length = 5,
                                                        style = "bold",
                                                    ),
                                                ),
                                        ),
                                        TwitterArticleBlock(
                                            key = "media-block",
                                            type = "atomic",
                                            entityRanges =
                                                listOf(
                                                    TwitterArticleEntityRange(
                                                        key = 1,
                                                        offset = 0,
                                                        length = 1,
                                                    ),
                                                ),
                                        ),
                                    ),
                                entityMap =
                                    listOf(
                                        TwitterArticleEntityEntry(
                                            key = "0",
                                            value =
                                                TwitterArticleEntity(
                                                    type = "LINK",
                                                    data = TwitterArticleEntityData(url = "https://example.com/link"),
                                                ),
                                        ),
                                        TwitterArticleEntityEntry(
                                            key = "1",
                                            value =
                                                TwitterArticleEntity(
                                                    type = "MEDIA",
                                                    data =
                                                        TwitterArticleEntityData(
                                                            caption = "Image caption",
                                                            mediaItems =
                                                                listOf(
                                                                    TwitterArticleMediaItem(mediaId = "media-1"),
                                                                ),
                                                        ),
                                                ),
                                        ),
                                    ),
                            ),
                    ),
            )

        val article = tweet.renderArticle(accountKey) ?: error("Expected article")

        assertEquals("tweet-456@example.com", article.key)
        assertEquals("Longform title", article.title)
        assertEquals(listOf("en"), article.sourceLanguages)
        assertEquals("https://example.com/flare_dev/status/tweet-456", article.sourceUrl)
        assertEquals(Instant.parse("2018-10-10T20:19:24Z"), article.publishDate?.value)
        assertEquals("https://pbs.twimg.com/article/cover.jpg", article.cover?.url)
        val author = assertIs<UiArticleAuthor.Profile>(article.author)
        assertEquals("flare_dev", author.profile.handle.raw)

        val textBlock = assertIs<UiArticleBlock.Text>(article.content.blocks[0])
        assertEquals(1, textBlock.content.block.headingLevel)
        val textRuns = textBlock.content.runs.filterIsInstance<RenderRun.Text>()
        assertTrue(textRuns.any { it.text == "Hello" && it.style.bold })
        assertTrue(textRuns.any { it.text == "link" && it.style.link == "https://example.com/link" })
        assertTrue(textBlock.richText.renderRuns.none { it is RenderContent.BlockImage })

        val imageBlock = assertIs<UiArticleBlock.Image>(article.content.blocks[1])
        assertEquals(articleImageUrl, imageBlock.media.url)
        assertEquals(800f, imageBlock.media.width)
        assertEquals(600f, imageBlock.media.height)
        assertEquals("Image caption", imageBlock.media.description)
    }

    @Test
    fun renderArticle_resolvesFirstImageByEntityKeyInsteadOfListPosition() {
        val tweet =
            createArticleTweet(
                id = "2090996210215924046",
                article =
                    XQT_JSON.decodeFromString<TwitterArticleResult>(
                        """
                        {
                          "title": "Article with unordered entities",
                          "content_state": {
                            "blocks": [{"key": "6k58m", "type": "atomic", "entityRanges": [{"key": 0, "offset": 0, "length": 1}]}],
                            "entityMap": [
                              {"key": "12", "value": {"type": "MEDIA", "data": {"mediaItems": [{"mediaId": "last-image"}]}}},
                              {"key": "0", "value": {"type": "MEDIA", "data": {"mediaItems": [{"mediaId": "first-image"}]}}}
                            ]
                          },
                          "media_entities": [
                            {"media_id": "last-image", "media_info": {"original_img_url": "https://pbs.twimg.com/media/last.jpg"}},
                            {"media_id": "first-image", "media_info": {"original_img_url": "https://pbs.twimg.com/media/HQSwpCkWkAANe5x.jpg"}}
                          ]
                        }
                        """.trimIndent(),
                    ),
            )

        val article = tweet.renderArticle(accountKey) ?: error("Expected article")
        val image = assertIs<UiArticleBlock.Image>(article.content.blocks.single())
        assertEquals("https://pbs.twimg.com/media/HQSwpCkWkAANe5x.jpg", image.media.url)
    }

    @Test
    fun renderArticle_rendersApiVideoWithPlayableVariant() {
        val tweet =
            createArticleTweet(
                id = "2090996210215924046",
                article =
                    XQT_JSON.decodeFromString<TwitterArticleResult>(
                        """
                        {
                          "title": "Article with video",
                          "content_state": {
                            "blocks": [{"key": "3mcte", "type": "atomic", "entityRanges": [{"key": 3, "offset": 0, "length": 1}]}],
                            "entityMap": [
                              {"key": "3", "value": {"type": "MEDIA", "data": {
                                "caption": "Video caption",
                                "mediaItems": [{"mediaId": "2090991421415178240", "mediaCategory": "AmplifyVideo"}]
                              }}}
                            ]
                          },
                          "media_entities": [{
                            "media_id": "2090991421415178240",
                            "media_info": {
                              "__typename": "ApiVideo",
                              "preview_image": {
                                "original_img_url": "https://pbs.twimg.com/video-thumbnail.jpg",
                                "original_img_width": 720,
                                "original_img_height": 1562
                              },
                              "variants": [
                                {"bit_rate": 9000000, "content_type": "video/mp4"},
                                {"bit_rate": 8000000, "content_type": "video/mp4", "url": " "},
                                {"bit_rate": 632000, "content_type": "video/mp4", "url": "https://video.twimg.com/low.mp4"},
                                {"bit_rate": 2176000, "content_type": "video/mp4", "url": "https://video.twimg.com/high.mp4"},
                                {"content_type": "application/x-mpegURL", "url": "https://video.twimg.com/playlist.m3u8"}
                              ]
                            }
                          }]
                        }
                        """.trimIndent(),
                    ),
            )

        val article = tweet.renderArticle(accountKey) ?: error("Expected article")
        val video = assertIs<UiArticleBlock.Video>(article.content.blocks.single())
        assertEquals("https://video.twimg.com/high.mp4", video.media.url)
        assertEquals("https://pbs.twimg.com/video-thumbnail.jpg", video.media.thumbnailUrl)
        assertEquals(720f, video.media.width)
        assertEquals(1562f, video.media.height)
        assertEquals("Video caption", video.media.description)
    }

    @Test
    fun renderContent_legacyTweet_rendersCorrectly() {
        val legacy =
            TweetLegacy(
                idStr = "123",
                fullText = "Hello World https://t.co/xyz",
                displayTextRange = listOf(0, 28),
                entities =
                    Entities(
                        urls =
                            listOf(
                                XqtUrl(
                                    url = "https://t.co/xyz",
                                    expandedUrl = "https://example.com",
                                    displayUrl = "example.com",
                                    indices = listOf(12, 28),
                                ),
                            ),
                    ),
                createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                favoriteCount = 10,
                favorited = false,
                isQuoteStatus = false,
                lang = "en",
                quoteCount = 5,
                replyCount = 2,
                retweetCount = 3,
                retweeted = false,
            )
        val tweet =
            Tweet(
                restId = "123",
                legacy = legacy,
                noteTweet = null,
            )

        val result = tweet.renderContent(accountKey)
        assertEquals("Hello World example.com", result.innerText)
        val linkRun = result.allTextRuns().last()
        assertEquals("example.com", linkRun.text)
        assertEquals("https://example.com", linkRun.style.link)
    }

    @Test
    fun renderContent_legacyTweetWithoutDisplayRange_decodesHtmlEntities() {
        val tweet =
            Tweet(
                restId = "123",
                legacy =
                    TweetLegacy(
                        idStr = "123",
                        fullText = "A &amp; B",
                        displayTextRange = emptyList(),
                        entities = Entities(),
                        createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                        favoriteCount = 0,
                        favorited = false,
                        isQuoteStatus = false,
                        lang = "en",
                        quoteCount = 0,
                        replyCount = 0,
                        retweetCount = 0,
                        retweeted = false,
                    ),
            )

        val result = tweet.renderContent(accountKey)

        assertEquals("A & B", result.innerText)
    }

    @Test
    fun renderContent_noteTweet_rendersCorrectly() {
        val text = "Check out #Flare and @user at https://flare.app! It represents \$FLR. This is Bold and Italic text."

        val noteTweet =
            NoteTweet(
                isExpandable = true,
                noteTweetResults =
                    NoteTweetResult(
                        result =
                            NoteTweetResultData(
                                id = "note_id",
                                text = text,
                                entitySet =
                                    Entities(
                                        hashtags = listOf(Hashtag(text = "Flare", indices = listOf(10, 16))),
                                        userMentions = listOf(UserMention(screenName = "user", name = "User", indices = listOf(21, 26))),
                                        urls =
                                            listOf(
                                                XqtUrl(
                                                    url = "https://flare.app",
                                                    expandedUrl = "https://flare.app/expanded",
                                                    displayUrl = "flare.app",
                                                    indices = listOf(30, 47),
                                                ),
                                            ),
                                        symbols =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model
                                                    .Symbol(text = "FLR", indices = listOf(63, 67)),
                                            ),
                                    ),
                                richtext =
                                    NoteTweetResultRichText(
                                        richtextTags =
                                            listOf(
                                                NoteTweetResultRichTextTag(
                                                    fromIndex = 77,
                                                    toIndex = 81,
                                                    richtextTypes = listOf(NoteTweetResultRichTextTag.RichtextTypes.bold),
                                                ),
                                                NoteTweetResultRichTextTag(
                                                    fromIndex = 86,
                                                    toIndex = 92,
                                                    richtextTypes = listOf(NoteTweetResultRichTextTag.RichtextTypes.italic),
                                                ),
                                            ),
                                    ),
                            ),
                    ),
            )

        val tweet =
            Tweet(
                restId = "123",
                noteTweet = noteTweet,
            )

        val result = tweet.renderContent(accountKey)
        val textRuns = result.allTextRuns()

        assertTrue(result.innerText.contains("Check out "))
        assertTrue(textRuns.any { it.text.contains("#Flare") })
        assertTrue(textRuns.any { it.text.contains("@user") })
        assertTrue(textRuns.any { it.text == "flare.app" && it.style.link == "https://flare.app/expanded" })
        assertTrue(result.innerText.contains("\$FLR"))
        assertTrue(textRuns.any { it.text == "Bold" && it.style.bold })
        assertTrue(textRuns.any { it.text == "Italic" && it.style.italic })
    }

    @Test
    fun renderContent_noteTweet_decodesHtmlEntitiesWithoutShiftingEntities() {
        val url = "https://t.co/xyz"
        val text = "A &amp; B $url &lt;tag&gt; &#39;quoted&#39;"
        val urlStart = text.indexOf(url)
        val tweet =
            Tweet(
                restId = "123",
                noteTweet =
                    NoteTweet(
                        isExpandable = true,
                        noteTweetResults =
                            NoteTweetResult(
                                result =
                                    NoteTweetResultData(
                                        id = "note_id",
                                        text = text,
                                        entitySet =
                                            Entities(
                                                urls =
                                                    listOf(
                                                        XqtUrl(
                                                            url = url,
                                                            expandedUrl = "https://example.com",
                                                            displayUrl = "example.com",
                                                            indices = listOf(urlStart, urlStart + url.length),
                                                        ),
                                                    ),
                                            ),
                                    ),
                            ),
                    ),
            )

        val result = tweet.renderContent(accountKey)
        val linkRun = result.allTextRuns().first { it.style.link != null }

        assertEquals("A & B example.com <tag> 'quoted'", result.innerText)
        assertEquals("example.com", linkRun.text)
        assertEquals("https://example.com", linkRun.style.link)
    }

    @Test
    fun renderContent_noteTweet_withNewlines_rendersBrTags() {
        val text = "Line 1\nLine 2"
        val noteTweet =
            NoteTweet(
                isExpandable = true,
                noteTweetResults =
                    NoteTweetResult(
                        result =
                            NoteTweetResultData(
                                id = "note_id",
                                text = text,
                                entitySet = Entities(),
                            ),
                    ),
            )
        val tweet =
            Tweet(
                restId = "123",
                noteTweet = noteTweet,
            )

        val result = tweet.renderContent(accountKey)
        assertEquals("Line 1\nLine 2", result.raw)
    }

    @Test
    fun renderStatus_noteTweet_withInlineMedia_hidesStatusImages() {
        val text = "Text with media."
        val mediaId = "media_123"
        val mediaUrl = "https://example.com/image.jpg"

        val noteTweet =
            NoteTweet(
                isExpandable = true,
                noteTweetResults =
                    NoteTweetResult(
                        result =
                            NoteTweetResultData(
                                id = "note_id",
                                text = text,
                                entitySet =
                                    Entities(
                                        media =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model.Media(
                                                    idStr = mediaId,
                                                    mediaUrlHttps = mediaUrl,
                                                    type = dev.dimension.flare.data.network.xqt.model.Media.Type.photo,
                                                    originalInfo =
                                                        dev.dimension.flare.data.network.xqt.model
                                                            .MediaOriginalInfo(100, 100),
                                                    displayUrl = "example.com/image",
                                                    expandedUrl = mediaUrl,
                                                    url = mediaUrl,
                                                    indices = listOf(0, 5), // dummy
                                                    sizes =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSizes(
                                                            large =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            medium =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            small =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            thumb =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                        ),
                                                ),
                                            ),
                                    ),
                                media =
                                    dev.dimension.flare.data.network.xqt.model.NoteTweetResultMedia(
                                        inlineMedia =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model.NoteTweetResultMediaInlineMedia(
                                                    index = 0,
                                                    mediaId = mediaId,
                                                ),
                                            ),
                                    ),
                            ),
                    ),
            )
        // Also provide legacy entities so that normally images WOULD appear
        val legacy =
            TweetLegacy(
                idStr = "123",
                fullText = "Legacy text",
                displayTextRange = listOf(0, 10),
                createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                entities =
                    Entities(
                        media =
                            listOf(
                                dev.dimension.flare.data.network.xqt.model.Media(
                                    idStr = mediaId,
                                    mediaUrlHttps = mediaUrl,
                                    type = dev.dimension.flare.data.network.xqt.model.Media.Type.photo,
                                    originalInfo =
                                        dev.dimension.flare.data.network.xqt.model
                                            .MediaOriginalInfo(100, 100),
                                    displayUrl = "example.com/image",
                                    expandedUrl = mediaUrl,
                                    url = mediaUrl,
                                    indices = listOf(0, 5),
                                    sizes =
                                        dev.dimension.flare.data.network.xqt.model.MediaSizes(
                                            large =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            medium =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            small =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            thumb =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                        ),
                                ),
                            ),
                    ),
                favoriteCount = 0,
                favorited = false,
                isQuoteStatus = false,
                lang = "en",
                quoteCount = 0,
                replyCount = 0,
                retweetCount = 0,
                retweeted = false,
            )

        val tweet =
            Tweet(
                restId = "123",
                noteTweet = noteTweet,
                legacy = legacy,
            )

        val statusContent = tweet.renderStatus(accountKey)

        // Assert images list is empty
        assertTrue(statusContent.images.isEmpty(), "Images should be empty when inline media is present")
    }

    @Test
    fun renderContent_noteTweet_withInlineMedia_rendersFigureTags() {
        val text = "Text before media. Text after media."
        val mediaId = "media_123"
        val mediaUrl = "https://example.com/image.jpg"

        // Indices:
        // Text before media. : 0..18
        // Insert at 18
        // Text after media. : 18..36

        val noteTweet =
            NoteTweet(
                isExpandable = true,
                noteTweetResults =
                    NoteTweetResult(
                        result =
                            NoteTweetResultData(
                                id = "note_id",
                                text = text,
                                entitySet = Entities(),
                                media =
                                    dev.dimension.flare.data.network.xqt.model.NoteTweetResultMedia(
                                        inlineMedia =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model.NoteTweetResultMediaInlineMedia(
                                                    index = 19,
                                                    mediaId = mediaId,
                                                ),
                                            ),
                                    ),
                            ),
                    ),
            )
        val tweet =
            Tweet(
                restId = "123",
                noteTweet = noteTweet,
                legacy =
                    TweetLegacy(
                        idStr = "123",
                        fullText = "Legacy text",
                        favoriteCount = 0,
                        favorited = false,
                        isQuoteStatus = false,
                        lang = "en",
                        quoteCount = 0,
                        replyCount = 0,
                        retweetCount = 0,
                        retweeted = false,
                        displayTextRange = listOf(0, 10),
                        createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                        entities =
                            Entities(
                                media =
                                    listOf(
                                        dev.dimension.flare.data.network.xqt.model.Media(
                                            idStr = mediaId,
                                            mediaUrlHttps = mediaUrl,
                                            type = dev.dimension.flare.data.network.xqt.model.Media.Type.photo,
                                            originalInfo =
                                                dev.dimension.flare.data.network.xqt.model
                                                    .MediaOriginalInfo(100, 100),
                                            displayUrl = "example.com/image",
                                            expandedUrl = mediaUrl,
                                            url = mediaUrl,
                                            indices = listOf(19, 36),
                                            sizes =
                                                dev.dimension.flare.data.network.xqt.model.MediaSizes(
                                                    large =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                            100,
                                                            dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                            100,
                                                        ),
                                                    medium =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                            100,
                                                            dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                            100,
                                                        ),
                                                    small =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                            100,
                                                            dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                            100,
                                                        ),
                                                    thumb =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                            100,
                                                            dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                            100,
                                                        ),
                                                ),
                                        ),
                                    ),
                            ),
                    ),
            )

        val result = tweet.renderContent(accountKey)
        assertTrue(result.innerText.contains("Text before media."))
        assertTrue(result.innerText.contains("Text after media."))
        assertTrue(result.renderRuns.any { it is RenderContent.BlockImage && it.url == mediaUrl })
    }

    @Test
    fun renderContent_complexEntities_rendersCorrectly() {
        // Text: "Start 🫠 @user End"
        // Indices (UTF-16):
        // "Start " -> 0..5 (6 chars)
        // "🫠" -> 6..7 (2 chars, 1 code point)
        // " " -> 8 (1 char)
        // "@user" -> 9..13 (5 chars)
        // " " -> 14 (1 char)
        // "End" -> 15..17 (3 chars)
        val text = "Start 🫠 @user End"

        val mediaId = "media_123"
        val mediaUrl = "https://example.com/image.jpg"

        val noteTweet =
            NoteTweet(
                isExpandable = true,
                noteTweetResults =
                    NoteTweetResult(
                        result =
                            NoteTweetResultData(
                                id = "note_id",
                                text = text,
                                entitySet =
                                    Entities(
                                        userMentions =
                                            listOf(
                                                UserMention(
                                                    screenName = "user",
                                                    name = "User",
                                                    indices = listOf(8, 13),
                                                ),
                                            ),
                                        media =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model.Media(
                                                    idStr = mediaId,
                                                    mediaUrlHttps = mediaUrl,
                                                    type = dev.dimension.flare.data.network.xqt.model.Media.Type.photo,
                                                    originalInfo =
                                                        dev.dimension.flare.data.network.xqt.model
                                                            .MediaOriginalInfo(100, 100),
                                                    displayUrl = "example.com/image",
                                                    expandedUrl = mediaUrl,
                                                    url = mediaUrl,
                                                    indices = listOf(0, 5), // dummy
                                                    sizes =
                                                        dev.dimension.flare.data.network.xqt.model.MediaSizes(
                                                            large =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            medium =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            small =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                            thumb =
                                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                                    100,
                                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                                    100,
                                                                ),
                                                        ),
                                                ),
                                            ),
                                    ),
                                media =
                                    dev.dimension.flare.data.network.xqt.model.NoteTweetResultMedia(
                                        inlineMedia =
                                            listOf(
                                                dev.dimension.flare.data.network.xqt.model.NoteTweetResultMediaInlineMedia(
                                                    index = 14, // UTF-16 index before " " (Space before End)
                                                    mediaId = mediaId,
                                                ),
                                            ),
                                    ),
                                richtext =
                                    NoteTweetResultRichText(
                                        richtextTags =
                                            listOf(
                                                NoteTweetResultRichTextTag(
                                                    fromIndex = 0,
                                                    toIndex = 5,
                                                    richtextTypes = listOf(NoteTweetResultRichTextTag.RichtextTypes.bold),
                                                ),
                                                NoteTweetResultRichTextTag(
                                                    fromIndex = 15,
                                                    toIndex = 18,
                                                    richtextTypes = listOf(NoteTweetResultRichTextTag.RichtextTypes.italic),
                                                ),
                                            ),
                                    ),
                            ),
                    ),
            )
        // Legacy needed for resolving media URL in inline media processing
        val legacy =
            TweetLegacy(
                idStr = "123",
                fullText = "Legacy text",
                displayTextRange = listOf(0, 10),
                createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                favoriteCount = 0,
                favorited = false,
                isQuoteStatus = false,
                lang = "en",
                quoteCount = 0,
                replyCount = 0,
                retweetCount = 0,
                retweeted = false,
                entities =
                    Entities(
                        media =
                            listOf(
                                dev.dimension.flare.data.network.xqt.model.Media(
                                    idStr = mediaId,
                                    mediaUrlHttps = mediaUrl,
                                    type = dev.dimension.flare.data.network.xqt.model.Media.Type.photo,
                                    originalInfo =
                                        dev.dimension.flare.data.network.xqt.model
                                            .MediaOriginalInfo(100, 100),
                                    displayUrl = "example.com/image",
                                    expandedUrl = mediaUrl,
                                    url = mediaUrl,
                                    indices = listOf(0, 5),
                                    sizes =
                                        dev.dimension.flare.data.network.xqt.model.MediaSizes(
                                            large =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            medium =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            small =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                            thumb =
                                                dev.dimension.flare.data.network.xqt.model.MediaSize(
                                                    100,
                                                    dev.dimension.flare.data.network.xqt.model.MediaSize.Resize.crop,
                                                    100,
                                                ),
                                        ),
                                ),
                            ),
                    ),
            )

        val tweet =
            Tweet(
                restId = "123",
                noteTweet = noteTweet,
                legacy = legacy,
            )

        val result = tweet.renderContent(accountKey)
        val textRuns = result.allTextRuns()
        assertTrue(textRuns.any { it.text == "Start" && it.style.bold }, "Start should be bold")
        assertTrue(result.innerText.contains("🫠"), "Emoji preserved")
        assertTrue(textRuns.any { it.text == "@user" && it.style.link != null }, "User mention linked")
        assertTrue(result.renderRuns.any { it is RenderContent.BlockImage && it.url == mediaUrl }, "Media figure present")
        assertTrue(textRuns.any { it.text == "End" && it.style.italic }, "End should be italic")
    }

    @Test
    fun renderStatus_viewCount_addsViewCountAction() {
        val tweet = createPlainTweet(views = TweetView(state = TweetView.State.enabledWithCount, count = "12345"))

        val viewCount =
            tweet
                .renderStatus(accountKey)
                .actions
                .filterIsInstance<ActionMenu.Item>()
                .single { it.actionFamily == PostActionFamily.ViewCount }

        assertEquals(12345L, viewCount.count?.value)
    }

    @Test
    fun renderStatus_viewCountWithoutNumber_hasNoViewCountAction() {
        listOf(
            null,
            TweetView(state = TweetView.State.Enabled),
            TweetView(state = TweetView.State.enabledWithCount, count = "abc"),
        ).forEach { views ->
            val actions =
                createPlainTweet(views = views)
                    .renderStatus(accountKey)
                    .actions
                    .filterIsInstance<ActionMenu.Item>()

            assertTrue(actions.none { it.actionFamily == PostActionFamily.ViewCount })
        }
    }

    @Test
    fun decodeTweet_unknownViewState_keepsTweet() {
        val tweet =
            XQT_JSON.decodeFromString(
                Tweet.serializer(),
                """{"rest_id":"1","views":{"state":"SomethingNew","count":"10"}}""",
            )

        assertEquals("1", tweet.restId)
        assertEquals("10", tweet.views?.count)
    }

    @Test
    fun renderStatus_birdwatchPivot_addsCommunityNoteWithLinks() {
        val pivot =
            XQT_JSON.parseToJsonElement(
                """
                {
                  "destinationUrl": "https://x.com/i/birdwatch/n/1",
                  "title": "Readers added context",
                  "subtitle": {
                    "text": "See https://example.com for details",
                    "entities": [
                      {"fromIndex": 4, "toIndex": 23, "ref": {"type": "TimelineUrl", "url": "https://t.co/abc", "urlType": "ExternalUrl"}}
                    ]
                  },
                  "footer": {"text": "", "entities": []},
                  "iconType": "SomethingNew"
                }
                """.trimIndent(),
            )

        val note = assertNotNull(createPlainTweet(birdwatchPivot = pivot).renderStatus(accountKey).kagariCommunityNote)
        val runs = note.text.allTextRuns()

        assertEquals("Readers added context", note.title)
        assertEquals("https://x.com/i/birdwatch/n/1", note.url)
        assertEquals("See https://example.com for details", note.text.innerText)
        assertEquals(listOf("See ", "https://example.com", " for details"), runs.map { it.text })
        assertEquals("https://t.co/abc", runs[1].style.link)
    }

    @Test
    fun decodeTweet_brokenBirdwatchPivot_keepsTweetWithoutNote() {
        val tweet =
            XQT_JSON.decodeFromString(
                Tweet.serializer(),
                """{"rest_id":"1","birdwatch_pivot":{"subtitle":5}}""",
            )

        assertEquals("1", tweet.restId)
        assertNull(tweet.renderKagariCommunityNote())
        assertNull(createPlainTweet().renderStatus(accountKey).kagariCommunityNote)
    }

    @Test
    fun renderStatus_replyToOwnConversationRoot_offersHideAndShowReply() {
        val reply =
            createPlainTweet().let {
                it.copy(
                    legacy =
                        it.legacy?.copy(
                            conversationIdStr = "100",
                            in_reply_to_status_id_str = "100",
                            in_reply_to_user_id_str = accountKey.id,
                        ),
                )
            }

        val events = reply.renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        listOf(true, false).forEach { hide ->
            assertTrue(events.contains(ClickEvent.Deeplink(hideReplyRoute(hide))))
        }
    }

    @Test
    fun renderStatus_replyInSomeoneElsesConversation_hasNoHideReply() {
        val reply =
            createPlainTweet().let {
                it.copy(
                    legacy =
                        it.legacy?.copy(
                            conversationIdStr = "100",
                            in_reply_to_status_id_str = "200",
                            in_reply_to_user_id_str = accountKey.id,
                        ),
                )
            }

        val events = reply.renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        listOf(true, false).forEach { hide ->
            assertFalse(events.contains(ClickEvent.Deeplink(hideReplyRoute(hide))))
        }
    }

    @Test
    fun renderStatus_ownPinnedTweet_offersOnlyUnpin() {
        val events = createOwnTweet(pinnedIds = listOf("123")).renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        assertTrue(events.contains(ClickEvent.Deeplink(pinRoute(pin = false))))
        assertFalse(events.contains(ClickEvent.Deeplink(pinRoute(pin = true))))
    }

    @Test
    fun renderStatus_ownTweetWithUnknownPin_offersPinAndUnpin() {
        val events = createOwnTweet(pinnedIds = null).renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        listOf(true, false).forEach { pin ->
            assertTrue(events.contains(ClickEvent.Deeplink(pinRoute(pin))))
        }
    }

    @Test
    fun renderStatus_someoneElsesTweet_hasNoPin() {
        val events = createPlainTweet().renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        listOf(true, false).forEach { pin ->
            assertFalse(events.contains(ClickEvent.Deeplink(pinRoute(pin))))
        }
    }

    @Test
    fun renderStatus_mutedConversation_offersOnlyUnmute() {
        val tweet = createPlainTweet().let { it.copy(legacy = it.legacy?.copy(conversationMuted = true)) }
        val events = tweet.renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        assertTrue(events.contains(ClickEvent.Deeplink(muteThreadRoute(mute = false))))
        assertFalse(events.contains(ClickEvent.Deeplink(muteThreadRoute(mute = true))))
    }

    @Test
    fun renderStatus_unknownConversationMute_offersMuteAndUnmute() {
        val events = createPlainTweet().renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        listOf(true, false).forEach { mute ->
            assertTrue(events.contains(ClickEvent.Deeplink(muteThreadRoute(mute))))
        }
    }

    @Test
    fun renderStatus_threadMute_pointsAtTheConversation() {
        val tweet = createPlainTweet().let { it.copy(legacy = it.legacy?.copy(conversationIdStr = "100")) }
        val events = tweet.renderStatus(accountKey).moreMenuItems().map { it.clickEvent }

        assertTrue(events.contains(ClickEvent.Deeplink(muteThreadRoute(mute = true).copy(rootUri = "100"))))
    }

    @Test
    fun decodeTweetLegacy_readsConversationMuted() {
        val legacy =
            XQT_JSON.decodeFromString<TweetLegacy>(
                """{"id_str":"1","full_text":"","display_text_range":[0,0],"entities":{},"created_at":"Wed Oct 10 20:19:24 +0000 2018","favorite_count":0,"favorited":false,"is_quote_status":false,"lang":"en","quote_count":0,"reply_count":0,"retweet_count":0,"retweeted":false,"conversation_muted":true}""",
            )

        assertEquals(true, legacy.conversationMuted)
    }

    @Test
    fun renderStatus_openPoll_canBeVotedOn() {
        val poll = assertNotNull(createPollTweet().renderStatus(accountKey).poll)

        assertEquals("card://9", poll.id)
        assertTrue(poll.canVote)
    }

    @Test
    fun renderStatus_pollWithSelectedChoice_showsOwnVoteAndCannotVoteAgain() {
        val poll = assertNotNull(createPollTweet("selected_choice" to "2").renderStatus(accountKey).poll)

        assertEquals(listOf(1), poll.ownVotes)
        assertFalse(poll.canVote)
    }

    @Test
    fun renderStatus_finalPoll_cannotBeVotedOn() {
        val tweet =
            createPollTweet().let { tweet ->
                val card = assertNotNull(tweet.card?.legacy)
                tweet.copy(
                    card =
                        TweetCard(
                            card.copy(
                                bindingValues =
                                    card.bindingValues +
                                        TweetCardLegacyBindingValue(
                                            key = "counts_are_final",
                                            value = TweetCardLegacyBindingValueData(type = "BOOLEAN", booleanValue = true),
                                        ),
                            ),
                        ),
                )
            }

        assertFalse(assertNotNull(tweet.renderStatus(accountKey).poll).canVote)
    }

    private fun createPollTweet(vararg extra: Pair<String, String>): Tweet {
        val strings = listOf("choice1_label" to "A", "choice1_count" to "3", "choice2_label" to "B", "choice2_count" to "1") + extra
        return createPlainTweet().copy(
            card =
                TweetCard(
                    TweetCardLegacy(
                        bindingValues =
                            strings.map { (key, value) ->
                                TweetCardLegacyBindingValue(
                                    key = key,
                                    value = TweetCardLegacyBindingValueData(type = "STRING", stringValue = value),
                                )
                            },
                        name = "poll2choice_text_only",
                        url = "card://9",
                    ),
                ),
        )
    }

    private fun muteThreadRoute(mute: Boolean) =
        KagariMuteThreadRoute(
            statusKey = MicroBlogKey("123", accountKey.host),
            accountType = AccountType.Specific(accountKey),
            rootUri = "123",
            mute = mute,
        )

    private fun createOwnTweet(pinnedIds: List<String>?): Tweet {
        val me = createUser(id = accountKey.id).let { it.copy(legacy = it.legacy.copy(pinnedTweetIdsStr = pinnedIds)) }
        return createPlainTweet().copy(core = UserResultCore(UserResults(me)))
    }

    private fun pinRoute(pin: Boolean) =
        KagariPinPostRoute(
            statusKey = MicroBlogKey("123", accountKey.host),
            accountType = AccountType.Specific(accountKey),
            pin = pin,
        )

    private fun hideReplyRoute(hide: Boolean) =
        KagariHideReplyRoute(
            statusKey = MicroBlogKey("123", accountKey.host),
            accountType = AccountType.Specific(accountKey),
            hide = hide,
        )

    private fun UiTimelineV2.Post.moreMenuItems(): List<ActionMenu.Item> =
        actions
            .filterIsInstance<ActionMenu.Group>()
            .first {
                it.displayItem.text == ActionMenu.Item.Text.Localized(ActionMenu.Item.Text.Localized.Type.More)
            }.actions
            .filterIsInstance<ActionMenu.Item>()

    private fun createPlainTweet(
        views: TweetView? = null,
        birdwatchPivot: JsonElement? = null,
    ): Tweet =
        Tweet(
            restId = "123",
            views = views,
            birdwatchPivot = birdwatchPivot,
            legacy =
                TweetLegacy(
                    idStr = "123",
                    fullText = "hello",
                    displayTextRange = emptyList(),
                    entities = Entities(),
                    createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                    favoriteCount = 0,
                    favorited = false,
                    isQuoteStatus = false,
                    lang = "en",
                    quoteCount = 0,
                    replyCount = 0,
                    retweetCount = 0,
                    retweeted = false,
                ),
        )

    private fun createArticleTweet(
        id: String,
        article: TwitterArticleResult,
        user: User = createUser(),
    ): Tweet =
        Tweet(
            restId = id,
            core = UserResultCore(UserResults(user)),
            article = TwitterArticle(TwitterArticleResults(article)),
            legacy =
                TweetLegacy(
                    idStr = id,
                    fullText = "",
                    displayTextRange = listOf(0, 0),
                    entities = Entities(),
                    createdAt = "Wed Oct 10 20:19:24 +0000 2018",
                    favoriteCount = 0,
                    favorited = false,
                    isQuoteStatus = false,
                    lang = "en",
                    quoteCount = 0,
                    replyCount = 0,
                    retweetCount = 0,
                    retweeted = false,
                    userIdStr = user.restId,
                ),
        )

    private fun createUser(
        id: String = "user-123",
        screenName: String = "article_author",
    ): User =
        User(
            restId = id,
            legacy =
                UserLegacy(
                    name = screenName,
                    screenName = screenName,
                    profileImageUrlHttps = "https://pbs.twimg.com/profile_images/$screenName.jpg",
                ),
        )

    private fun dev.dimension.flare.ui.render.UiRichText.allTextRuns(): List<RenderRun.Text> =
        renderRuns
            .filterIsInstance<RenderContent.Text>()
            .flatMap { it.runs }
            .filterIsInstance<RenderRun.Text>()
}
