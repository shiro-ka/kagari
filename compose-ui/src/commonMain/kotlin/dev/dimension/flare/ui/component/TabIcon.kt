package dev.dimension.flare.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Brands
import compose.icons.fontawesomeicons.brands.Twitter
import dev.dimension.flare.compose.ui.Res
import dev.dimension.flare.compose.ui.all_rss_feeds_title
import dev.dimension.flare.compose.ui.antenna_title
import dev.dimension.flare.compose.ui.bluesky_login_auth_factor_token_hint
import dev.dimension.flare.compose.ui.bluesky_login_fix_delegation_scopes_button
import dev.dimension.flare.compose.ui.bluesky_login_oauth_button
import dev.dimension.flare.compose.ui.bluesky_login_password_hint
import dev.dimension.flare.compose.ui.bluesky_login_use_password_button
import dev.dimension.flare.compose.ui.bluesky_login_username_hint
import dev.dimension.flare.compose.ui.cancel_button
import dev.dimension.flare.compose.ui.channel_title
import dev.dimension.flare.compose.ui.dm_list_title
import dev.dimension.flare.compose.ui.fanbox_recommended_creators_title
import dev.dimension.flare.compose.ui.fanbox_supported_title
import dev.dimension.flare.compose.ui.home_tab_bookmarks_title
import dev.dimension.flare.compose.ui.home_tab_discover_title
import dev.dimension.flare.compose.ui.home_tab_favorite_title
import dev.dimension.flare.compose.ui.home_tab_featured_title
import dev.dimension.flare.compose.ui.home_tab_feeds_title
import dev.dimension.flare.compose.ui.home_tab_following_title
import dev.dimension.flare.compose.ui.home_tab_for_you_title
import dev.dimension.flare.compose.ui.home_tab_home_title
import dev.dimension.flare.compose.ui.home_tab_list_title
import dev.dimension.flare.compose.ui.home_tab_me_title
import dev.dimension.flare.compose.ui.home_tab_notifications_title
import dev.dimension.flare.compose.ui.home_tab_popular_title
import dev.dimension.flare.compose.ui.illustrations_title
import dev.dimension.flare.compose.ui.kagari_misskey_with_files
import dev.dimension.flare.compose.ui.kagari_misskey_with_renotes
import dev.dimension.flare.compose.ui.kagari_misskey_with_replies
import dev.dimension.flare.compose.ui.kagari_pixiv_bookmark_switchable_title
import dev.dimension.flare.compose.ui.kagari_pixiv_following_switchable_title
import dev.dimension.flare.compose.ui.kagari_pixiv_private_following_title
import dev.dimension.flare.compose.ui.kagari_pixiv_public_bookmarks_title
import dev.dimension.flare.compose.ui.kagari_pixiv_public_following_title
import dev.dimension.flare.compose.ui.kagari_pixiv_ranking_day_title
import dev.dimension.flare.compose.ui.kagari_pixiv_ranking_week_r18g_title
import dev.dimension.flare.compose.ui.kagari_pixiv_recommended_title
import dev.dimension.flare.compose.ui.kagari_pixiv_tab_section_ranking
import dev.dimension.flare.compose.ui.kagari_pixiv_tab_section_ranking_r18
import dev.dimension.flare.compose.ui.kagari_pixiv_tab_section_user
import dev.dimension.flare.compose.ui.kagari_profile_tab_starter_packs
import dev.dimension.flare.compose.ui.kagari_profile_tab_videos
import dev.dimension.flare.compose.ui.kagari_tab_bluesky_discover
import dev.dimension.flare.compose.ui.kagari_timeline_switch_all
import dev.dimension.flare.compose.ui.kagari_timeline_switch_media_only
import dev.dimension.flare.compose.ui.kagari_timeline_switch_no_reposts
import dev.dimension.flare.compose.ui.kagari_timeline_switch_private
import dev.dimension.flare.compose.ui.kagari_timeline_switch_public
import dev.dimension.flare.compose.ui.liked_title
import dev.dimension.flare.compose.ui.login_button
import dev.dimension.flare.compose.ui.manga_title
import dev.dimension.flare.compose.ui.mastodon_tab_local_title
import dev.dimension.flare.compose.ui.mastodon_tab_public_title
import dev.dimension.flare.compose.ui.media_title
import dev.dimension.flare.compose.ui.mixed_timeline_title
import dev.dimension.flare.compose.ui.nostr_login_account_hint
import dev.dimension.flare.compose.ui.nostr_login_amber_button
import dev.dimension.flare.compose.ui.nostr_login_qr_button
import dev.dimension.flare.compose.ui.nostr_login_title
import dev.dimension.flare.compose.ui.pixiv_private_bookmarks_title
import dev.dimension.flare.compose.ui.pixiv_private_favourites_title
import dev.dimension.flare.compose.ui.pixiv_private_following_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_ai_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_female_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_male_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_manga_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_r18_ai_title
import dev.dimension.flare.compose.ui.pixiv_ranking_day_r18_title
import dev.dimension.flare.compose.ui.pixiv_ranking_month_title
import dev.dimension.flare.compose.ui.pixiv_ranking_week_original_title
import dev.dimension.flare.compose.ui.pixiv_ranking_week_r18_title
import dev.dimension.flare.compose.ui.pixiv_ranking_week_rookie_title
import dev.dimension.flare.compose.ui.pixiv_ranking_week_title
import dev.dimension.flare.compose.ui.plugin_login_qr_new_code
import dev.dimension.flare.compose.ui.plugin_login_qr_retry_save
import dev.dimension.flare.compose.ui.posts_title
import dev.dimension.flare.compose.ui.posts_with_replies_title
import dev.dimension.flare.compose.ui.profile_tab_articles
import dev.dimension.flare.compose.ui.profile_tab_highlights
import dev.dimension.flare.compose.ui.rss_title
import dev.dimension.flare.compose.ui.service_select_next_button
import dev.dimension.flare.compose.ui.settings_title
import dev.dimension.flare.compose.ui.social_title
import dev.dimension.flare.compose.ui.status_detail_all_reactions
import dev.dimension.flare.compose.ui.status_detail_by_popularity
import dev.dimension.flare.compose.ui.status_detail_by_time
import dev.dimension.flare.compose.ui.status_detail_comments
import dev.dimension.flare.compose.ui.status_detail_liked_by
import dev.dimension.flare.compose.ui.status_detail_likes
import dev.dimension.flare.compose.ui.status_detail_oldest
import dev.dimension.flare.compose.ui.status_detail_quotes
import dev.dimension.flare.compose.ui.status_detail_reactions
import dev.dimension.flare.compose.ui.status_detail_recency
import dev.dimension.flare.compose.ui.status_detail_relevance
import dev.dimension.flare.compose.ui.status_detail_replies
import dev.dimension.flare.compose.ui.status_detail_reposted_by
import dev.dimension.flare.compose.ui.tab_settings_default
import dev.dimension.flare.compose.ui.tab_settings_filter_repost
import dev.dimension.flare.compose.ui.weibo_friends_circle_title
import dev.dimension.flare.compose.ui.weibo_private_following_title
import dev.dimension.flare.data.model.AvatarShape
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.model.tab.UiTimelineTabItem
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.xqtHost
import dev.dimension.flare.ui.component.platform.PlatformText
import dev.dimension.flare.ui.component.platform.PlatformTextStyle
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiStrings
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.model.onError
import dev.dimension.flare.ui.model.onLoading
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.home.FavIconPresenter
import dev.dimension.flare.ui.presenter.home.UserPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.PlatformContentColor
import dev.dimension.flare.ui.theme.PlatformTheme
import moe.tlaster.precompose.molecule.producePresenter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val FavIconShape = RoundedCornerShape(4.dp)

public val LocalExternalTextResolver: androidx.compose.runtime.ProvidableCompositionLocal<(UiText.ExternalRef) -> String> =
    staticCompositionLocalOf { { text: UiText.ExternalRef -> text.fallbackText() } }

@Composable
public fun UiText.resolveText(): String =
    when (this) {
        is UiText.Localized -> stringResource(string.res)
        is UiText.Raw -> string
        is UiText.ExternalRef -> LocalExternalTextResolver.current(this)
    }

@Composable
public fun Text(
    text: UiText,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    style: TextStyle = PlatformTextStyle.current,
) {
    PlatformText(
        text =
            text.resolveText(),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        style = style,
        maxLines = 1,
    )
}

@Composable
public fun TabIcon(
    tabItem: UiTimelineTabItem,
    icon: IconType = tabItem.icon,
    title: UiText = tabItem.title,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    iconOnly: Boolean = false,
    color: Color = PlatformContentColor.current,
) {
    TabIcon(
        icon = icon,
        title = title,
        modifier = modifier,
        size = size,
        iconOnly = iconOnly,
        color = color,
    )
}

@Composable
public fun TabIcon(
    icon: IconType,
    title: UiText,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = false,
    color: Color = PlatformContentColor.current,
    size: Dp = 24.dp,
) {
    TabIcon(icon, title.resolveText(), modifier, iconOnly, color, size)
}

@Composable
public fun TabIcon(
    icon: IconType,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = false,
    color: Color = PlatformContentColor.current,
    size: Dp = 24.dp,
) {
    when (icon) {
        is IconType.Avatar -> {
            val userState by producePresenter(key = "avatar:${icon.accountKey}") {
                remember(icon.accountKey) {
                    UserPresenter(
                        AccountType.Specific(icon.accountKey),
                        icon.accountKey,
                    )
                }.invoke()
            }
            userState.user
                .onSuccess {
                    AvatarComponent(it.avatar, size = size, modifier = modifier)
                }.onLoading {
                    AvatarComponent(null, size = size, modifier = modifier.placeholder(true))
                }
        }

        is IconType.Material -> {
            FAIcon(
                imageVector = icon.icon.toImageVector(),
                contentDescription = contentDescription,
                modifier =
                    modifier
                        .size(size),
                tint = color,
            )
        }

        is IconType.Mixed -> {
            if (iconOnly) {
                FAIcon(
                    imageVector = icon.icon.toImageVector(),
                    contentDescription = contentDescription,
                    modifier =
                        modifier
                            .size(size),
                    tint = color,
                )
            } else {
                val userState by producePresenter(key = "avatar:${icon.accountKey}") {
                    remember(icon.accountKey) {
                        UserPresenter(
                            AccountType.Specific(icon.accountKey),
                            icon.accountKey,
                        )
                    }.invoke()
                }
                Box(
                    modifier = modifier,
                ) {
                    userState.user
                        .onSuccess {
                            AvatarComponent(it.avatar, size = size)
                        }.onLoading {
                            AvatarComponent(
                                null,
                                size = size,
                                modifier = Modifier.placeholder(true),
                            )
                        }
                    FAIcon(
                        imageVector = icon.icon.toImageVector(),
                        contentDescription = contentDescription,
                        modifier =
                            Modifier
                                .size(size / 2)
                                .align(Alignment.BottomEnd)
                                .background(PlatformTheme.colorScheme.card, shape = CircleShape)
                                .padding(2.dp),
                    )
                }
            }
        }

        is IconType.Url -> {
            NetworkImage(
                remember(icon.url) { icon.url.toUiImage(proxy = ProxyRef.Global) },
                contentDescription = contentDescription,
                modifier =
                    modifier
                        .size(size)
                        .clip(FavIconShape),
                contentScale = ContentScale.Fit,
            )
        }

        is IconType.FavIcon -> {
            FavIcon(icon.host, modifier, contentDescription?.let(UiText::Raw), size)
        }

        is IconType.Logo -> {
            FAIcon(
                imageVector = icon.icon.toImageVector(),
                contentDescription = contentDescription,
                modifier =
                    modifier
                        .size(size),
                tint = icon.icon.brandColor ?: color,
            )
        }

        is IconType.Badged -> {
            if (iconOnly) {
                TabIcon(
                    icon = icon.icon,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    iconOnly = true,
                    color = color,
                    size = size,
                )
            } else {
                val badgeShape =
                    when (LocalTimelineAppearance.current.avatarShape) {
                        AvatarShape.CIRCLE -> CircleShape
                        AvatarShape.SQUARE -> RoundedCornerShape(22)
                    }
                val badgeRing = size / 16
                val badgeOffsetX = size / 3
                Box(
                    modifier = modifier.padding(end = badgeOffsetX),
                ) {
                    TabIcon(
                        icon = icon.icon,
                        contentDescription = contentDescription,
                        color = color,
                        size = size,
                    )
                    val badge = icon.badge
                    val filledLogo = badge is IconType.Logo && (badge.icon == UiIcon.Pixiv || badge.icon == UiIcon.Fanbox)
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = badgeOffsetX, y = size / 12)
                                .background(PlatformTheme.colorScheme.card, shape = badgeShape)
                                .padding(badgeRing)
                                .size(size / 2)
                                .clip(badgeShape)
                                .then(if (filledLogo) Modifier.background(Color.White) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        TabIcon(
                            icon = badge,
                            modifier = if (filledLogo) Modifier.scale(1.2f) else Modifier,
                            iconOnly = true,
                            color = color,
                            size = size / 2,
                        )
                    }
                }
            }
        }
    }
}

private val UiIcon.brandColor: Color?
    get() =
        when (this) {
            UiIcon.Bluesky -> Color(0xFF1185FE)
            UiIcon.Mastodon -> Color(0xFF6364FF)
            UiIcon.Misskey -> Color(0xFF86B300)
            UiIcon.Pixiv, UiIcon.Fanbox -> Color(0xFF0096FA)
            UiIcon.Twitter, UiIcon.X -> Color(0xFF1D9BF0)
            UiIcon.Weibo -> Color(0xFFE6162D)
            UiIcon.Nostr -> Color(0xFF8E30EB)
            else -> null
        }

@Composable
public fun FavIcon(
    host: String,
    modifier: Modifier = Modifier,
    title: UiText? = null,
    size: Dp = 24.dp,
    fallback: @Composable (() -> Unit)? = null,
) {
    if (host == xqtHost) {
        FAIcon(
            imageVector = FontAwesomeIcons.Brands.Twitter,
            contentDescription = title?.resolveText(),
            modifier = modifier.size(size),
            tint = Color(0xFF1D9BF0),
        )
        return
    }
    val iconState by producePresenter(key = "fav:$host") {
        remember(host) {
            FavIconPresenter(
                host,
            )
        }.invoke()
    }
    iconState
        .onSuccess {
            NetworkImage(
                it.toUiImage(proxy = ProxyRef.Global),
                contentDescription = title?.resolveText(),
                modifier =
                    modifier
                        .size(size)
                        .clip(FavIconShape),
                contentScale = ContentScale.Fit,
            )
        }.onLoading {
            Box(
                modifier =
                    modifier
                        .size(size)
                        .clip(FavIconShape)
                        .placeholder(true),
            ) {
            }
        }.onError {
            fallback?.invoke()
        }
}

internal val UiStrings.res: StringResource
    get() =
        when (this) {
            UiStrings.Default -> Res.string.tab_settings_default

            UiStrings.Home -> Res.string.home_tab_home_title

            UiStrings.Notifications -> Res.string.home_tab_notifications_title

            UiStrings.Discover -> Res.string.home_tab_discover_title

            UiStrings.Me -> Res.string.home_tab_me_title

            UiStrings.Settings -> Res.string.settings_title

            UiStrings.MastodonLocal -> Res.string.mastodon_tab_local_title

            UiStrings.MastodonPublic -> Res.string.mastodon_tab_public_title

            UiStrings.Featured -> Res.string.home_tab_featured_title

            UiStrings.ForYou -> Res.string.home_tab_for_you_title

            UiStrings.Popular -> Res.string.home_tab_popular_title

            UiStrings.Bookmark -> Res.string.home_tab_bookmarks_title

            UiStrings.Favourite -> Res.string.home_tab_favorite_title

            UiStrings.Following -> Res.string.home_tab_following_title

            UiStrings.List -> Res.string.home_tab_list_title

            UiStrings.Feeds -> Res.string.home_tab_feeds_title

            UiStrings.DirectMessage -> Res.string.dm_list_title

            UiStrings.Rss -> Res.string.rss_title

            UiStrings.Social -> Res.string.social_title

            UiStrings.Antenna -> Res.string.antenna_title

            UiStrings.MixedTimeline -> Res.string.mixed_timeline_title

            UiStrings.Liked -> Res.string.liked_title

            UiStrings.AllRssFeeds -> Res.string.all_rss_feeds_title

            UiStrings.Posts -> Res.string.posts_title

            UiStrings.PostsWithReplies -> Res.string.posts_with_replies_title

            UiStrings.Highlights -> Res.string.profile_tab_highlights

            UiStrings.Reposts -> Res.string.tab_settings_filter_repost

            UiStrings.Comments -> Res.string.status_detail_comments

            UiStrings.ByPopularity -> Res.string.status_detail_by_popularity

            UiStrings.ByTime -> Res.string.status_detail_by_time

            UiStrings.Replies -> Res.string.status_detail_replies

            UiStrings.Quotes -> Res.string.status_detail_quotes

            UiStrings.Relevance -> Res.string.status_detail_relevance

            UiStrings.Recency -> Res.string.status_detail_recency

            UiStrings.Likes -> Res.string.status_detail_likes

            UiStrings.Oldest -> Res.string.status_detail_oldest

            UiStrings.RepostedBy -> Res.string.status_detail_reposted_by

            UiStrings.LikedBy -> Res.string.status_detail_liked_by

            UiStrings.Reactions -> Res.string.status_detail_reactions

            UiStrings.AllReactions -> Res.string.status_detail_all_reactions

            UiStrings.KagariVideos -> Res.string.kagari_profile_tab_videos

            UiStrings.KagariStarterPacks -> Res.string.kagari_profile_tab_starter_packs

            UiStrings.KagariBlueskyDiscover -> Res.string.kagari_tab_bluesky_discover

            UiStrings.KagariPixivRankingDay -> Res.string.kagari_pixiv_ranking_day_title

            UiStrings.KagariPixivRankingWeekR18G -> Res.string.kagari_pixiv_ranking_week_r18g_title

            UiStrings.KagariPixivTabSectionUser -> Res.string.kagari_pixiv_tab_section_user

            UiStrings.KagariPixivTabSectionRanking -> Res.string.kagari_pixiv_tab_section_ranking

            UiStrings.KagariPixivTabSectionRankingR18 -> Res.string.kagari_pixiv_tab_section_ranking_r18

            UiStrings.KagariPixivFollowingSwitchable -> Res.string.kagari_pixiv_following_switchable_title

            UiStrings.KagariPixivBookmarkSwitchable -> Res.string.kagari_pixiv_bookmark_switchable_title

            UiStrings.KagariTimelineSwitchAll -> Res.string.kagari_timeline_switch_all

            UiStrings.KagariTimelineSwitchPublic -> Res.string.kagari_timeline_switch_public

            UiStrings.KagariTimelineSwitchPrivate -> Res.string.kagari_timeline_switch_private

            UiStrings.KagariTimelineSwitchNoReposts -> Res.string.kagari_timeline_switch_no_reposts

            UiStrings.KagariTimelineSwitchMediaOnly -> Res.string.kagari_timeline_switch_media_only

            UiStrings.KagariMisskeyWithRenotes -> Res.string.kagari_misskey_with_renotes

            UiStrings.KagariMisskeyWithReplies -> Res.string.kagari_misskey_with_replies

            UiStrings.KagariMisskeyWithFiles -> Res.string.kagari_misskey_with_files

            UiStrings.KagariPixivPublicFollowing -> Res.string.kagari_pixiv_public_following_title

            UiStrings.KagariPixivPrivateFollowing -> Res.string.kagari_pixiv_private_following_title

            UiStrings.KagariPixivPublicBookmarks -> Res.string.kagari_pixiv_public_bookmarks_title

            UiStrings.KagariPixivRecommended -> Res.string.kagari_pixiv_recommended_title

            UiStrings.Articles -> Res.string.profile_tab_articles

            UiStrings.WeiboFriendsCircle -> Res.string.weibo_friends_circle_title

            UiStrings.WeiboPrivateFollowing -> Res.string.weibo_private_following_title

            UiStrings.Media -> Res.string.media_title

            UiStrings.Channel -> Res.string.channel_title

            UiStrings.Login -> Res.string.login_button

            UiStrings.Verify -> Res.string.login_button

            UiStrings.Cancel -> Res.string.cancel_button

            UiStrings.Next -> Res.string.service_select_next_button

            UiStrings.Username -> Res.string.bluesky_login_username_hint

            UiStrings.Password -> Res.string.bluesky_login_password_hint

            UiStrings.Otp -> Res.string.bluesky_login_auth_factor_token_hint

            UiStrings.OAuthLogin -> Res.string.bluesky_login_oauth_button

            UiStrings.PasswordLogin -> Res.string.bluesky_login_use_password_button

            UiStrings.QrConnect -> Res.string.nostr_login_qr_button

            UiStrings.QrLoginNewCode -> Res.string.plugin_login_qr_new_code

            UiStrings.QrLoginRetrySave -> Res.string.plugin_login_qr_retry_save

            UiStrings.CredentialImport -> Res.string.nostr_login_title

            UiStrings.ExternalSigner -> Res.string.nostr_login_amber_button

            UiStrings.WebCookieLogin -> Res.string.login_button

            UiStrings.NostrLoginAccount -> Res.string.nostr_login_account_hint

            UiStrings.PixivRankingWeek -> Res.string.pixiv_ranking_week_title

            UiStrings.PixivRankingMonth -> Res.string.pixiv_ranking_month_title

            UiStrings.PixivRankingDayMale -> Res.string.pixiv_ranking_day_male_title

            UiStrings.PixivRankingDayFemale -> Res.string.pixiv_ranking_day_female_title

            UiStrings.PixivRankingWeekOriginal -> Res.string.pixiv_ranking_week_original_title

            UiStrings.PixivRankingWeekRookie -> Res.string.pixiv_ranking_week_rookie_title

            UiStrings.PixivRankingDayManga -> Res.string.pixiv_ranking_day_manga_title

            UiStrings.PixivRankingDayAi -> Res.string.pixiv_ranking_day_ai_title

            UiStrings.PixivRankingDayR18 -> Res.string.pixiv_ranking_day_r18_title

            UiStrings.PixivRankingWeekR18 -> Res.string.pixiv_ranking_week_r18_title

            UiStrings.PixivRankingDayR18Ai -> Res.string.pixiv_ranking_day_r18_ai_title

            UiStrings.Illustrations -> Res.string.illustrations_title

            UiStrings.Manga -> Res.string.manga_title

            UiStrings.FanboxSupported -> Res.string.fanbox_supported_title

            UiStrings.FanboxRecommendedCreators -> Res.string.fanbox_recommended_creators_title

            UiStrings.PixivPrivateFollowing -> Res.string.pixiv_private_following_title

            UiStrings.PixivPrivateBookmarks -> Res.string.pixiv_private_bookmarks_title

            UiStrings.PixivPrivateFavourites -> Res.string.pixiv_private_favourites_title

            UiStrings.BlueskyFixDelegationScopes -> Res.string.bluesky_login_fix_delegation_scopes_button
        }
