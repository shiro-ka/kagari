<script lang="ts">
    import FaIcon from "$lib/components/FaIcon.svelte";
    import { useDeepLink } from "$lib/deeplink/deepLink.svelte";
    import { useEnvironmentSettings } from "$lib/environment/environmentSettings.svelte";
    import { m } from "$lib/paraglide/messages.js";
    import { coversSensitiveMedia } from "$lib/timeline/sensitiveMedia";
    import type { UiTimelineV2Message, UiTimelineV2Post, UiTimelineV2TimelinePostItem } from "@flare/web-presenters/timeline.svelte";
    import PostActions from "./post/PostActions.svelte";
    import PostAvatar from "./post/PostAvatar.svelte";
    import PostBody from "./post/PostBody.svelte";
    import PostCard from "./post/PostCard.svelte";
    import PostHeader from "./post/PostHeader.svelte";
    import PostKagariEmbed from "./post/PostKagariEmbed.svelte";
    import PostMisskeyUrlCard from "./post/PostMisskeyUrlCard.svelte";
    import PostMediaGrid from "./post/PostMediaGrid.svelte";
    import PostPoll from "./post/PostPoll.svelte";
    import PostQuote from "./post/PostQuote.svelte";
    import PostReactions from "./post/PostReactions.svelte";
    import RichText from "$lib/components/RichText.svelte";
    import PostTopMessage from "./post/PostTopMessage.svelte";
    import UiTimelinePost from "./Post.svelte";
    import {
        defaultTimelineAppearance,
        hasActionControls,
        kagariFilteredText,
        kagariMediaCoverText,
        KAGARI_PIXIV_PLATFORM_ID,
        postKey,
        shouldIgnorePostContainerClick,
    } from "./post/postUtils";

    let {
        post,
        isQuote = false,
        forceHideActions = false,
        showParents = true,
        message = null,
        inlineParents = [],
        quotes = [],
        withLeadingPadding = false,
        isParent = false,
        isDetail = false,
        showMedia = true,
    }: {
        post: UiTimelineV2Post;
        isQuote?: boolean;
        forceHideActions?: boolean;
        showParents?: boolean;
        message?: UiTimelineV2Message | null;
        inlineParents?: UiTimelineV2TimelinePostItem[];
        quotes?: UiTimelineV2Post[];
        withLeadingPadding?: boolean;
        isParent?: boolean;
        isDetail?: boolean;
        showMedia?: boolean;
    } = $props();

    const environmentSettings = useEnvironmentSettings();
    const deepLink = useDeepLink();
    const timelineAppearanceState = $derived(
        environmentSettings.timelineAppearance(),
    );
    const appSettingsState = $derived(environmentSettings.appSettings());
    const globalAppearanceState = $derived(environmentSettings.globalAppearance());
    const kagariShowsWarnedLabels = $derived(
        globalAppearanceState.type === "Success" && globalAppearanceState.data.kagariShowWarnedLabels,
    );
    const showPostInMediaViewer = $derived(
        globalAppearanceState.type === "Success"
            ? globalAppearanceState.data.showPostInMediaViewer
            : true,
    );
    const pixivOpensPost = $derived(
        globalAppearanceState.type === "Success"
            ? globalAppearanceState.data.kagariPixivOpenPostOnMediaClick
            : false,
    );
    const showOriginalWithTranslation = $derived(
        appSettingsState.type === "Success"
            ? appSettingsState.data.translateConfig.showOriginalWithTranslation
            : false,
    );
    const appearance = $derived(
        timelineAppearanceState.type === "Success"
            ? timelineAppearanceState.data
            : defaultTimelineAppearance,
    );

    // svelte-ignore state_referenced_locally -- reset logic below handles prop changes.
    let lastPostKey = $state(postKey(post));
    const currentPostKey = $derived(postKey(post));
    let contentExpanded = $state(false);
    let bodyExpanded = $state(false);
    let mediaExpanded = $state(false);
    let sensitiveRevealed = $state(false);
    let kagariRevealed = $state(false);
    let selectedPollOptions = $state<number[]>([]);

    $effect(() => {
        const nextKey = postKey(post);
        if (lastPostKey !== nextKey) {
            lastPostKey = nextKey;
            contentExpanded = false;
            bodyExpanded = false;
            mediaExpanded = false;
            sensitiveRevealed = false;
            kagariRevealed = false;
            selectedPollOptions = [];
            embedReplacesCard = false;
        }
    });

    const showSideAvatar = $derived(
        !isDetail &&
            (!appearance.fullWidthPost || withLeadingPadding) &&
            !isQuote &&
            post.user !== null,
    );
    const visibleContentWarnings = $derived(
        post.contentWarning
            ? post.translationDisplayState === "Translated" && post.contentWarning.translation
                ? showOriginalWithTranslation
                    ? [post.contentWarning.original, post.contentWarning.translation]
                    : [post.contentWarning.translation]
                : [post.contentWarning.original]
            : [],
    );
    const visibleContents = $derived(
        post.translationDisplayState === "Translated" && post.content.translation
            ? showOriginalWithTranslation
                ? [post.content.original, post.content.translation]
                : [post.content.translation]
            : [post.content.original],
    );
    const hasContentWarning = $derived(
        visibleContentWarnings.some((content) => !content.isEmpty),
    );
    const contentVisible = $derived(
        !hasContentWarning || contentExpanded || appearance.expandContentWarning,
    );
    const lineLimit = $derived(Math.max(appearance.lineLimit || 5, 1));
    const shouldShowMediaGrid = $derived(
        showMedia && post.images.length > 0 && (appearance.showMedia || mediaExpanded),
    );
    const kagariFoldText = $derived(isDetail ? null : kagariFilteredText(post));
    const coverSensitive = $derived(
        post.sensitive &&
            coversSensitiveMedia(post, appearance.showSensitiveContent, kagariShowsWarnedLabels),
    );
    const hideSensitiveMedia = $derived(
        shouldShowMediaGrid &&
            coverSensitive &&
            !sensitiveRevealed,
    );
    let embedReplacesCard = $state(false);
    const showsCardSlot = $derived(
        appearance.showLinkPreview &&
            post.images.length === 0 &&
            quotes.length === 0 &&
            !embedReplacesCard,
    );
    const visibleCard = $derived(post.card && showsCardSlot ? post.card : null);
    const misskeyCardUrl = $derived(
        !post.card && !isQuote && showsCardSlot && post.kagariEmbed?.type === "MisskeyUrlPreview"
            ? post.kagariEmbed.url
            : null,
    );
    const visibleActions = $derived(
        !forceHideActions &&
            !isQuote &&
            (isDetail || appearance.postActionStyle !== "Hidden") &&
            hasActionControls(post.actions),
    );
    const postClickable = $derived(!isDetail && deepLink.canPerformClickEvent(post.clickEvent));

    function votePoll(): void {
        if (!post.poll || selectedPollOptions.length === 0) return;
        deepLink.vote(post.poll, selectedPollOptions);
        selectedPollOptions = [];
    }

    function togglePollOption(index: number, multiple: boolean): void {
        selectedPollOptions = multiple
            ? selectedPollOptions.includes(index)
                ? selectedPollOptions.filter((item) => item !== index)
                : [...selectedPollOptions, index]
            : [index];
    }

    const mediaOpensPost = $derived(
        postClickable &&
            ((pixivOpensPost && post.platformId === KAGARI_PIXIV_PLATFORM_ID) ||
                post.mediaClickPolicy === "OpenPostClickEvent"),
    );

    function openPostFromMedia(): void {
        deepLink.performClickEvent(post.clickEvent);
    }

    function performPostClick(event: MouseEvent): void {
        if (!postClickable || shouldIgnorePostContainerClick(event)) return;

        event.stopPropagation();
        deepLink.performClickEvent(post.clickEvent);
    }

    function performPostKeydown(event: KeyboardEvent): void {
        if (!postClickable || event.defaultPrevented || event.key !== "Enter") {
            return;
        }
        if (event.target !== event.currentTarget) return;

        event.preventDefault();
        event.stopPropagation();
        deepLink.performClickEvent(post.clickEvent);
    }
</script>

{#snippet viewerPost()}
    <UiTimelinePost {post} {quotes} showMedia={false} isDetail={true} showParents={false} />
{/snippet}

{#snippet quoteViewerPost(quote: UiTimelineV2Post)}
    <UiTimelinePost post={quote} showMedia={false} isDetail={true} showParents={false} />
{/snippet}

{#if kagariFoldText && !kagariRevealed}
    <button
        class="timeline-post kagari-fold"
        class:quote={isQuote}
        class:parent={isParent}
        type="button"
        onclick={() => (kagariRevealed = true)}
    >
        <span class="kagari-fold-text">{kagariFoldText}</span>
        <span class="kagari-fold-action text-button">{m.postShow()}</span>
    </button>
{:else}
<div
    class:quote={isQuote}
    class:parent={isParent}
    class:detail={isDetail}
    class:full-width={!showSideAvatar}
    class:clickable={postClickable}
    class="timeline-post"
    role="link"
    aria-disabled={postClickable ? undefined : true}
    tabindex={postClickable ? 0 : undefined}
    onclick={performPostClick}
    onkeydown={performPostKeydown}
>
    {#if message && !isQuote}
        <PostTopMessage
            {message}
            sideAvatarVisible={showSideAvatar}
        />
    {/if}

    {#if showParents && !isQuote && inlineParents.length > 0}
        <div class="parent-stack">
            {#each inlineParents as parent (postKey(parent.post))}
                <div class="parent-container">
                    <UiTimelinePost
                        post={parent.presentation.repost ?? parent.post}
                        quotes={parent.presentation.quotes}
                        withLeadingPadding={true}
                        isParent={true}
                    />
                    <div class="divider divider-horizontal parent-thread-line" aria-hidden="true"></div>
                </div>
            {/each}
        </div>
    {/if}

    <div class="post-grid" class:with-avatar={showSideAvatar}>
        {#if showSideAvatar && post.user}
            <PostAvatar
                user={post.user}
                placement="side"
                avatarShape={appearance.avatarShape}
            />
        {/if}

        <div class="post-content">
            <PostHeader
                {post}
                {appearance}
                sideAvatarVisible={showSideAvatar}
                quoteHeader={isQuote}
                detailHeader={isDetail}
            />

            <div class="content-stack">
                {#if post.replyToHandle}
                    <div class="reply-row">
                        <FaIcon name="Reply" size={12} />
                        <span>{m.postReplyTo({ handle: post.replyToHandle })}</span>
                    </div>
                {/if}

                {#if post.kagariLabelBadges.length > 0 && !isQuote}
                    <div class="label-badges">
                        {#each post.kagariLabelBadges as badge}
                            <span class="label-badge rounded-box bg-base-200">{badge}</span>
                        {/each}
                    </div>
                {/if}

                {#if hasContentWarning}
                    <div class="content-warning rounded-box border border-kagari-line">
                        {#each visibleContentWarnings as contentWarning}
                            {#if !contentWarning.isEmpty}
                                <RichText
                                    text={contentWarning}
                                    className="warning-text"
                                />
                            {/if}
                        {/each}
                        {#if !appearance.expandContentWarning}
                            <button
                                class="btn btn-link btn-xs h-auto min-h-0 rounded-box p-0 text-button"
                                type="button"
                                onclick={() => (contentExpanded = !contentExpanded)}
                            >
                                {contentExpanded ? m.postShowLess() : m.postShowMore()}
                            </button>
                        {/if}
                    </div>
                {/if}

                {#if contentVisible && visibleContents.some((content) => !content.isEmpty)}
                    <div class="post-text">
                        <PostBody
                            contents={visibleContents}
                            {lineLimit}
                            {isDetail}
                            bind:expanded={bodyExpanded}
                        />
                    </div>
                {/if}

                {#if post.poll}
                    <PostPoll
                        poll={post.poll}
                        selectedOptions={selectedPollOptions}
                        onToggleOption={togglePollOption}
                        onVote={votePoll}
                    />
                {/if}

                {#if showMedia && post.images.length > 0}
                    {#if shouldShowMediaGrid}
                        <div class="media-shell">
                            {#key currentPostKey}
                                <PostMediaGrid
                                    media={post.images}
                                    {appearance}
                                    quoteMedia={isQuote}
                                    aside={showPostInMediaViewer ? viewerPost : null}
                                    onOpenPost={mediaOpensPost ? openPostFromMedia : null}
                                />
                            {/key}
                            {#if hideSensitiveMedia}
                                <button
                                    class="sensitive-overlay"
                                    type="button"
                                    onclick={() => (sensitiveRevealed = true)}
                                >
                                    <FaIcon name="Image" size={18} />
                                    <span>{kagariMediaCoverText(post)}</span>
                                    <span class="btn btn-primary btn-xs rounded-box sensitive-overlay-action">
                                        {m.postShow()}
                                    </span>
                                </button>
                            {:else if coverSensitive}
                                <button
                                    class="btn btn-neutral btn-square btn-xs rounded-box hide-sensitive-button"
                                    type="button"
                                    title={m.postHideSensitiveMedia()}
                                    onclick={() => (sensitiveRevealed = false)}
                                >
                                    <FaIcon name="Image" size={13} />
                                </button>
                            {/if}
                        </div>
                    {:else}
                        <button
                            class="btn btn-soft btn-sm rounded-box show-media-button"
                            type="button"
                            onclick={() => (mediaExpanded = true)}
                        >
                            <FaIcon name="Image" size={13} />
                            <span>{m.postShowMedia()}</span>
                        </button>
                    {/if}
                {/if}

                {#if visibleCard}
                    <PostCard card={visibleCard} {appearance} />
                {:else if misskeyCardUrl}
                    {#key `${currentPostKey}:${misskeyCardUrl}`}
                        <PostMisskeyUrlCard accountType={post.accountType} url={misskeyCardUrl} {appearance} />
                    {/key}
                {/if}

                {#if post.kagariEmbed && !isQuote}
                    {#key currentPostKey}
                        <PostKagariEmbed
                            embed={post.kagariEmbed}
                            accountType={post.accountType}
                            bind:replacesCard={embedReplacesCard}
                        />
                    {/key}
                {/if}

                {#if quotes.length > 0 && !isQuote}
                    <div class="quote-box rounded-box border border-kagari-line">
                        {#each quotes as quote, index (postKey(quote))}
                            <div class="quote-item">
                                <PostQuote {quote} {appearance} {showOriginalWithTranslation} viewerPost={showPostInMediaViewer ? quoteViewerPost : null} />
                            </div>
                            {#if index < quotes.length - 1}
                                <div class="divider quote-divider" aria-hidden="true"></div>
                            {/if}
                        {/each}
                    </div>
                {/if}

                {#if post.sourceChannel && !isQuote}
                    <div class="source-channel">
                        <FaIcon name="Channel" size={12} />
                        <span>{post.sourceChannel.name}</span>
                    </div>
                {/if}

                {#if appearance.showEmojiReactions && post.emojiReactions.length > 0 && !isQuote}
                    {#key currentPostKey}
                        <PostReactions reactions={post.emojiReactions} accountType={post.accountType} statusKey={post.statusKey} {isDetail} />
                    {/key}
                {/if}

                {#if isDetail}
                    <div class="detail-time-row">
                        <time class="detail-time" datetime={post.createdAt.full} title={post.createdAt.full}>
                            {post.createdAt.full}
                        </time>
                        {#if post.kagariEditedAt && post.kagariEditHistory}
                            {@const history = post.kagariEditHistory}
                            <button
                                class="detail-edited"
                                type="button"
                                title={post.kagariEditedAt.full}
                                onclick={() => deepLink.performClickEvent(history)}
                            >
                                {m.kagariStatusEdited()}
                            </button>
                        {/if}
                    </div>
                {/if}

                {#if visibleActions}
                    <PostActions
                        actions={post.actions}
                        {appearance}
                        detailActions={isDetail}
                        onLongPress={(action) =>
                            deepLink.state.performLongClick(
                                post.accountType as Parameters<typeof deepLink.state.performLongClick>[0],
                                post.statusKey,
                                action.updateKey,
                            )}
                    />
                {/if}
            </div>
        </div>
    </div>
</div>
{/if}

<style>
    .timeline-post {
        --post-padding-x: 1rem;
        --post-padding-y: 0.75rem;
        --post-padding-bottom: 0.25rem;
        --post-gap: 0.25rem;
        --post-avatar-gap: 0.5rem;
        --avatar-size: 2.75rem;
        --post-avatar-circle-radius: 999px;
        --top-message-icon-size: 0.9375rem;
        --post-top-message-gap: 0.5rem;
        --post-parent-gap: 0.25rem;
        --post-corner-radius: var(--radius-box);
        --post-small-corner-radius: var(--radius-box);
        --post-quote-padding: 0.5rem;
        --post-embedded-radius: var(--radius-box);
        --post-bg: var(--color-base-100);
        --post-bg-soft: var(--color-base-200);
        --post-bg-muted: color-mix(
            in oklab,
            var(--color-base-200) 72%,
            transparent
        );
        --post-text: var(--color-base-content);
        --post-text-weak: color-mix(
            in oklab,
            var(--color-base-content) 52%,
            transparent
        );
        --post-text-muted: color-mix(
            in oklab,
            var(--color-base-content) 58%,
            transparent
        );
        --post-text-subtle: color-mix(
            in oklab,
            var(--color-base-content) 72%,
            transparent
        );
        --post-text-readable: color-mix(
            in oklab,
            var(--color-base-content) 90%,
            transparent
        );
        --post-primary: var(--color-primary);
        --post-primary-content: var(--color-primary-content);
        --post-primary-soft: color-mix(
            in oklab,
            var(--color-primary) 12%,
            transparent
        );
        --post-primary-avatar: color-mix(
            in oklab,
            var(--color-primary) 16%,
            transparent
        );
        --post-secondary-avatar: color-mix(
            in oklab,
            var(--color-secondary) 16%,
            transparent
        );
        --post-error: var(--color-error);
        background: var(--post-bg);
        color: var(--post-text);
        padding: var(--post-padding-y) var(--post-padding-x)
            var(--post-padding-bottom);
    }

    .timeline-post.clickable {
        cursor: pointer;
    }

    .timeline-post:focus-visible {
        outline: 2px solid var(--color-primary);
        outline-offset: -2px;
    }

    .timeline-post.detail {
        --post-padding-x: 1rem;
        --post-padding-y: 1rem;
        --post-padding-bottom: 0.75rem;
        --post-gap: 0.5rem;
        --post-avatar-gap: 0.75rem;
    }

    .timeline-post.quote {
        --post-padding-x: 0;
        --post-padding-y: 0;
        --post-padding-bottom: 0;
        --post-embedded-radius: var(--radius-box);
        --avatar-size: 2rem;
        border: 0;
        background: transparent;
        box-shadow: none;
    }

    .timeline-post.parent {
        --post-padding-x: 0;
        --post-padding-y: 0;
        --post-padding-bottom: 0;
    }

    .parent-stack {
        display: grid;
    }

    .parent-container {
        position: relative;
        min-width: 0;
        padding-bottom: var(--post-parent-gap);
    }

    .parent-thread-line {
        --divider-m: 0;
        position: absolute;
        top: var(--avatar-size);
        bottom: 0;
        left: calc(var(--avatar-size) / 2);
        z-index: 1;
        width: 1px;
        height: auto;
        margin: 0;
        pointer-events: none;
    }

    .parent-thread-line::before {
        width: 1px;
    }

    .parent-thread-line::after {
        display: none;
    }

    .post-grid {
        display: grid;
        min-width: 0;
        gap: var(--post-gap) var(--post-avatar-gap);
    }

    .post-grid.with-avatar {
        grid-template-columns: var(--avatar-size) minmax(0, 1fr);
    }

    .post-content {
        min-width: 0;
    }

    .content-stack {
        display: grid;
        grid-template-columns: minmax(0, 1fr);
        gap: var(--post-gap);
        margin-top: var(--post-gap);
    }

    .reply-row,
    .source-channel {
        display: flex;
        min-width: 0;
        align-items: center;
        gap: 0.35rem;
        color: var(--post-text-muted);
        font-size: 0.8rem;
    }

    .label-badges {
        display: flex;
        min-width: 0;
        flex-wrap: wrap;
        gap: 0.25rem;
    }

    .label-badge {
        max-width: 100%;
        overflow: hidden;
        padding: 0.1rem 0.4rem;
        color: var(--post-text-muted);
        font-size: 0.75rem;
        text-overflow: ellipsis;
        white-space: nowrap;
    }

    .content-warning {
        display: grid;
        width: fit-content;
        max-width: 100%;
        gap: 0.4rem;
        background: var(--post-bg-muted);
        color: var(--post-text-readable);
        padding: 0.55rem 0.65rem;
    }

    .text-button {
        width: fit-content;
        color: var(--post-primary);
        font-size: 0.84rem;
        font-weight: 700;
    }

    .text-button:hover {
        text-decoration: underline;
    }

    .post-text {
        display: grid;
        gap: var(--post-gap);
        color: var(--post-text-readable);
        font-size: 0.96rem;
        line-height: 1.5;
        overflow-wrap: anywhere;
    }

    .timeline-post.detail .post-text {
        font-size: 1rem;
        line-height: 1.55;
    }

    .detail-time-row {
        display: flex;
        align-items: baseline;
        gap: 0.5rem;
    }

    .detail-time {
        display: block;
        width: fit-content;
        color: var(--post-text-muted);
        font-size: 0.82rem;
        line-height: 1.35;
    }

    .detail-edited {
        color: var(--post-text-muted);
        font-size: 0.82rem;
        line-height: 1.35;
        text-decoration: underline;
        cursor: pointer;
    }

    .detail-edited:hover {
        color: var(--post-text);
    }

    .show-media-button {
        width: fit-content;
        color: var(--post-text-subtle);
        font-size: 0.82rem;
        font-weight: 700;
    }

    .media-shell {
        position: relative;
        overflow: hidden;
        border-radius: var(--post-embedded-radius);
        background: var(--post-bg-soft);
    }

    .kagari-fold {
        display: flex;
        width: 100%;
        align-items: center;
        gap: 0.75rem;
        padding: var(--post-padding-y) var(--post-padding-x);
        text-align: start;
        font-size: 0.8rem;
        cursor: pointer;
    }

    .kagari-fold-text {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        color: var(--post-text-muted);
    }

    .sensitive-overlay {
        position: absolute;
        inset: 0;
        display: grid;
        place-items: center;
        align-content: center;
        gap: 0.3rem;
        border: 0;
        background: color-mix(in oklab, var(--post-bg) 54%, transparent);
        backdrop-filter: blur(18px);
        color: var(--post-text);
        cursor: pointer;
        font-weight: 750;
    }

    .sensitive-overlay-action {
        font-size: 0.74rem;
        letter-spacing: 0;
    }

    .hide-sensitive-button {
        position: absolute;
        top: 0.55rem;
        left: 0.55rem;
    }

    .quote-box {
        overflow: hidden;
    }

    .quote-item {
        --post-embedded-radius: var(--radius-box);
        padding: var(--post-quote-padding);
    }

    .quote-divider {
        --divider-m: 0;
        height: 1px;
        margin: 0;
    }

    .quote-divider::before,
    .quote-divider::after {
        height: 1px;
    }

    @media (max-width: 520px) {
        .timeline-post {
            --post-padding-x: 0.85rem;
        }
    }
</style>
