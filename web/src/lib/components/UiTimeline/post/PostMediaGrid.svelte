<script lang="ts">
	import type { Snippet } from 'svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import MediaViewer from '$lib/components/media/MediaViewer.svelte';
	import type { TimelineAppearance } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiMedia } from '@flare/web-presenters/timeline.svelte';
	import { mediaAlt, mediaAspect, mediaPreview } from './postUtils';

	let {
		media,
		appearance,
		quoteMedia = false,
		aside = null,
		onOpenPost = null,
	}: {
		media: UiMedia[];
		appearance: TimelineAppearance;
		quoteMedia?: boolean;
		aside?: Snippet | null;
		onOpenPost?: (() => void) | null;
	} = $props();

	const componentId = $props.id();

	let viewerIndex = $state<number | null>(null);

	const visibleMedia = $derived(appearance.limitMediaGridToNine ? media.slice(0, 9) : media);
	const overflowCount = $derived(media.length - visibleMedia.length);
	const carousel = $derived(
		!quoteMedia && appearance.mediaLayout === 'Carousel' && media.length > 1
	);
	const singleLimited = $derived(
		media.length === 1 &&
			appearance.expandMediaSize &&
			appearance.limitSingleMediaHeight &&
			media[0].type !== 'Audio'
	);

	function ratioOf(item: UiMedia): number {
		if (item.type === 'Audio') return 1;
		return Math.max(item.width, 1) / Math.max(item.height, 1);
	}

	function singleRatio(item: UiMedia): number {
		const ratio = ratioOf(item);
		return item.type === 'Video' ? ratio : Math.max(ratio, 9 / 21);
	}

	function openViewer(event: MouseEvent, index: number) {
		event.preventDefault();
		event.stopPropagation();
		if (onOpenPost) {
			onOpenPost();
			return;
		}
		viewerIndex = index;
	}

	function altPopoverToken(index: number): string {
		return `post-media-alt-${componentId.replace(/[^a-zA-Z0-9_-]/g, '-')}-${index}`;
	}

	function altPopoverId(index: number): string {
		return `${altPopoverToken(index)}-popover`;
	}

	function altAnchorName(index: number): string {
		return `--${altPopoverToken(index)}-anchor`;
	}

	function mediaTypeName(item: UiMedia): string {
		switch (item.type) {
			case 'Video':
				return m.kagariMediaVideo();
			case 'Gif':
				return m.mediaGif();
			case 'Audio':
				return m.mediaAudio();
			default:
				return m.kagariMediaImage();
		}
	}
</script>

{#if carousel}
	<div class="media-carousel-wrap">
		<div class="media-carousel">
			{#each visibleMedia as item, index}
				{@render MediaItem(item, index, `--item-ratio: ${ratioOf(item)};`)}
			{/each}
		</div>
	</div>
{:else}
	<div
		class={`media-grid media-count-${Math.min(visibleMedia.length, 9)}`}
		class:quote-media={quoteMedia}
		class:single-actual-ratio={media.length === 1 && appearance.expandMediaSize}
		class:single-limited={singleLimited}
		style={media.length === 1
			? `--single-media-ratio: ${singleLimited ? singleRatio(media[0]) : mediaAspect(media[0])};`
			: undefined}
	>
		{#each visibleMedia as item, index}
			{@render MediaItem(item, index, undefined)}
		{/each}
	</div>
{/if}

{#if viewerIndex !== null}
	<MediaViewer {media} index={viewerIndex} {aside} onClose={() => (viewerIndex = null)} />
{/if}

{#snippet MediaItem(item: UiMedia, index: number, style: string | undefined)}
	{@const altText = mediaAlt(item)}
	<figure class={`media-item media-${item.type.toLowerCase()}`} {style}>
		{#if item.type === 'Audio'}
			{#if item.previewUrl}
				<img src={item.previewUrl} alt="" loading="lazy" />
			{/if}
			<figcaption class="audio-caption">
				<FaIcon name="Messages" size={18} />
				<span>{m.mediaAudio()}</span>
				<small>{item.url}</small>
			</figcaption>
		{:else}
			<img src={mediaPreview(item)} alt={item.description ?? ''} loading="lazy" />
		{/if}

		<button
			class="media-open"
			type="button"
			aria-label={altText ?? mediaTypeName(item)}
			onclick={(event) => openViewer(event, index)}
		></button>

		{#if item.type === 'Video'}
			<span class="media-badge" role="img" aria-label={m.kagariMediaVideo()}>
				<FaIcon name="Video" size={12} />
			</span>
		{:else if item.type === 'Gif'}
			<span class="media-badge">{m.mediaGif()}</span>
		{/if}

		{#if altText}
			{@const popoverId = altPopoverId(index)}
			{@const anchorName = altAnchorName(index)}
			<button
				class="btn btn-neutral btn-xs rounded-box border-0 alt-badge"
				type="button"
				title={altText}
				aria-label={altText}
				aria-describedby={popoverId}
				aria-haspopup="dialog"
				popovertarget={popoverId}
				style={`anchor-name: ${anchorName};`}
				onclick={(event) => event.stopPropagation()}
			>
				{m.mediaAlt()}
			</button>
			<div
				class="dropdown-content alt-popover rounded-box border border-kagari-line bg-base-100 p-3 text-sm leading-relaxed text-base-content shadow-sm"
				popover="auto"
				role="dialog"
				id={popoverId}
				tabindex="-1"
				aria-label={m.mediaAlt()}
				style={`position-anchor: ${anchorName};`}
				onclick={(event) => event.stopPropagation()}
				onkeydown={(event) => event.stopPropagation()}
			>
				{altText}
			</div>
		{/if}
		{#if index === visibleMedia.length - 1 && overflowCount > 0}
			<span class="media-overflow">+{overflowCount}</span>
		{/if}
	</figure>
{/snippet}

<style>
	.media-grid {
		display: grid;
		gap: 4px;
		overflow: hidden;
		border-radius: inherit;
		background: var(--post-bg-soft);
		aspect-ratio: 16 / 9;
	}

	.media-grid.quote-media {
		border-radius: var(--post-corner-radius);
	}

	.media-count-1.single-actual-ratio {
		aspect-ratio: var(--single-media-ratio);
	}

	.media-count-2 {
		grid-template-columns: repeat(2, minmax(0, 1fr));
	}

	.media-count-3 {
		grid-template-columns: repeat(2, minmax(0, 1fr));
		grid-template-rows: repeat(2, minmax(0, 1fr));
	}

	.media-count-3 .media-item:first-child {
		grid-row: span 2;
	}

	.media-count-4 {
		grid-template-columns: repeat(2, minmax(0, 1fr));
		grid-template-rows: repeat(2, minmax(0, 1fr));
	}

	.media-count-5,
	.media-count-6,
	.media-count-7,
	.media-count-8,
	.media-count-9 {
		grid-template-columns: repeat(3, minmax(0, 1fr));
		aspect-ratio: auto;
	}

	.media-count-5 .media-item,
	.media-count-6 .media-item,
	.media-count-7 .media-item,
	.media-count-8 .media-item,
	.media-count-9 .media-item {
		aspect-ratio: 1;
	}

	.media-grid.single-limited {
		width: min(100%, calc(min(50vh, 420px) * var(--single-media-ratio)));
		max-height: min(50vh, 420px);
		aspect-ratio: var(--single-media-ratio);
	}

	.media-carousel-wrap {
		container-type: inline-size;
	}

	.media-carousel {
		display: flex;
		height: calc(100cqw * 10 / 16);
		gap: 4px;
		overflow-x: auto;
		overscroll-behavior-x: contain;
		scroll-snap-type: x mandatory;
		scrollbar-width: none;
	}

	.media-carousel .media-item {
		flex: none;
		width: min(80cqw, calc(100cqw * 10 / 16 * var(--item-ratio)));
		height: 100%;
		border-radius: var(--post-small-corner-radius);
		scroll-snap-align: start;
	}

	.media-overflow {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
		background: hsl(0 0% 0% / 0.5);
		color: white;
		font-size: 1.5rem;
		font-weight: 800;
		pointer-events: none;
	}

	.media-item {
		position: relative;
		min-width: 0;
		min-height: 0;
		overflow: hidden;
		background: var(--color-base-300);
	}

	.media-item img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.media-open {
		position: absolute;
		inset: 0;
		cursor: zoom-in;
	}

	.media-audio img {
		filter: saturate(0.85) brightness(0.78);
	}

	.audio-caption {
		position: absolute;
		inset: 0;
		display: grid;
		align-content: end;
		gap: 0.15rem;
		background: linear-gradient(to top, hsl(0 0% 0% / 0.66), transparent 70%);
		color: white;
		padding: 0.75rem;
	}

	.audio-caption span,
	.audio-caption small {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.audio-caption span {
		font-size: 0.82rem;
		font-weight: 800;
	}

	.audio-caption small {
		font-size: 0.72rem;
		opacity: 0.78;
	}

	.media-badge,
	.alt-badge {
		position: absolute;
		border-radius: var(--post-small-corner-radius);
		font-size: 0.7rem;
		font-weight: 800;
		line-height: 1;
	}

	.media-badge {
		left: 0.5rem;
		bottom: 0.5rem;
		display: flex;
		align-items: center;
		gap: 0.25rem;
		background: hsl(0 0% 0% / 0.68);
		color: white;
		padding: 0.28rem 0.4rem;
	}

	.alt-badge {
		right: 0.5rem;
		bottom: 0.5rem;
		box-shadow: none;
		letter-spacing: 0;
		text-shadow: none;
	}

	.alt-popover {
		position-area: top span-left;
		z-index: 20;
		width: max-content;
		max-width: min(18rem, calc(100vw - 2rem));
		white-space: normal;
	}
</style>
