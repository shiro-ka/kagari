<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import RichText from '$lib/components/RichText.svelte';
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { coversSensitiveMedia } from '$lib/timeline/sensitiveMedia';
	import type { UiTimelineV2, UiTimelineV2Post } from '@flare/web-presenters/timeline.svelte';
	import PostAvatar from './post/PostAvatar.svelte';
	import {
		defaultTimelineAppearance,
		kagariMediaCoverText,
		mediaAlt,
		mediaAspect,
		mediaPreview,
		postKey,
	} from './post/postUtils';
	import TimelineItem from './TimelineItem.svelte';

	let { item }: { item: UiTimelineV2 } = $props();

	const environmentSettings = useEnvironmentSettings();
	const deepLink = useDeepLink();
	const timelineAppearanceState = $derived(environmentSettings.timelineAppearance());
	const globalAppearanceState = $derived(environmentSettings.globalAppearance());
	const kagariShowsWarnedLabels = $derived(
		globalAppearanceState.type === 'Success' && globalAppearanceState.data.kagariShowWarnedLabels
	);
	const appSettingsState = $derived(environmentSettings.appSettings());
	const appearance = $derived(
		timelineAppearanceState.type === 'Success' ? timelineAppearanceState.data : defaultTimelineAppearance
	);
	const showOriginalWithTranslation = $derived(
		appSettingsState.type === 'Success' ? appSettingsState.data.translateConfig.showOriginalWithTranslation : false
	);

	const post = $derived.by((): UiTimelineV2Post | null => {
		if (item.type === 'Post') return item as unknown as UiTimelineV2Post;
		if (item.type === 'TimelinePostItem') {
			const timelinePostItem = item as Extract<UiTimelineV2, { type: 'TimelinePostItem' }>;
			return timelinePostItem.presentation.repost ?? timelinePostItem.post;
		}
		return null;
	});

	let revealedKey = $state<string | null>(null);
	const firstMedia = $derived(post && appearance.showMedia && post.images.length > 0 ? post.images[0] : null);
	const hideSensitive = $derived(
		post !== null &&
			post.sensitive &&
			coversSensitiveMedia(post, appearance.showSensitiveContent, kagariShowsWarnedLabels) &&
			revealedKey !== postKey(post)
	);
	const visibleContents = $derived(
		post === null
			? []
			: post.translationDisplayState === 'Translated' && post.content.translation
				? showOriginalWithTranslation
					? [post.content.original, post.content.translation]
					: [post.content.translation]
				: [post.content.original]
	);
	const clickable = $derived(post !== null && deepLink.canPerformClickEvent(post.clickEvent));

	function open(): void {
		if (post && clickable) deepLink.performClickEvent(post.clickEvent);
	}

	function openByKey(event: KeyboardEvent): void {
		if (event.key !== 'Enter' || event.target !== event.currentTarget) return;
		event.preventDefault();
		open();
	}

	function reveal(event: MouseEvent): void {
		event.stopPropagation();
		if (post) revealedKey = postKey(post);
	}
</script>

{#snippet tileContent(post: UiTimelineV2Post)}
		{#if firstMedia}
			<div class="gallery-media" style={`aspect-ratio: ${mediaAspect(firstMedia)};`}>
				<img src={mediaPreview(firstMedia)} alt={mediaAlt(firstMedia) ?? ''} loading="lazy" />
				{#if post.images.length > 1}
					<span class="gallery-count">
						<FaIcon name="Image" size={12} />
						{post.images.length}
					</span>
				{/if}
				{#if hideSensitive}
					<button class="gallery-sensitive" type="button" onclick={reveal}>
						<FaIcon name="Image" size={16} />
						<span>{kagariMediaCoverText(post)}</span>
					</button>
				{/if}
			</div>
		{/if}
		<div class="gallery-body">
			{#each visibleContents as content}
				{#if !content.isEmpty}
					<RichText text={content} className="gallery-text" maxLines={2} />
				{/if}
			{/each}
			{#if post.user}
				<div class="gallery-user">
					<PostAvatar user={post.user} placement="quote" avatarShape={appearance.avatarShape} />
					<RichText text={post.user.name} className="gallery-user-name" maxLines={1} />
				</div>
			{/if}
		</div>
{/snippet}

{#if post && clickable}
	<div
		class="gallery-tile clickable rounded-box bg-base-100"
		role="button"
		tabindex="0"
		onclick={open}
		onkeydown={openByKey}
	>
		{@render tileContent(post)}
	</div>
{:else if post}
	<div class="gallery-tile rounded-box bg-base-100">
		{@render tileContent(post)}
	</div>
{:else}
	<div class="gallery-tile rounded-box bg-base-100">
		<TimelineItem {item} />
	</div>
{/if}

<style>
	.gallery-tile {
		display: grid;
		min-width: 0;
		overflow: hidden;
		border: 1px solid var(--kagari-line);
		color: var(--color-base-content);
	}

	.gallery-tile.clickable {
		cursor: pointer;
	}

	.gallery-media {
		position: relative;
		width: 100%;
		max-width: 100%;
		max-height: 36rem;
		overflow: hidden;
		background: var(--color-base-200);
	}

	.gallery-media img {
		display: block;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.gallery-count {
		position: absolute;
		top: 0.5rem;
		right: 0.5rem;
		display: flex;
		align-items: center;
		gap: 0.25rem;
		padding: 0.28rem 0.4rem;
		border-radius: var(--radius-box);
		background: hsl(0 0% 0% / 0.68);
		color: white;
		font-size: 0.7rem;
		font-weight: 800;
		line-height: 1;
	}

	.gallery-sensitive {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
		align-content: center;
		gap: 0.3rem;
		border: 0;
		background: color-mix(in oklab, var(--color-base-100) 54%, transparent);
		backdrop-filter: blur(18px);
		color: var(--color-base-content);
		cursor: pointer;
		font-size: 0.8rem;
		font-weight: 750;
	}

	.gallery-body {
		display: grid;
		min-width: 0;
		gap: 0.35rem;
		padding: 0.5rem 0.6rem 0.6rem;
	}

	.gallery-body :global(.gallery-text) {
		font-size: 0.85rem;
		line-height: 1.4;
	}

	.gallery-user {
		display: flex;
		min-width: 0;
		align-items: center;
		gap: 0.4rem;
	}

	.gallery-user :global(.gallery-user-name) {
		min-width: 0;
		font-size: 0.78rem;
		font-weight: 700;
	}
</style>
