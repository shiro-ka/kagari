<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { TimelineDisplayMode } from '$lib/environment/environmentSettings.svelte';
	import type { KagariRelogin, MicroBlogKey, PagingState, UiTimelineV2, UiTimelineV2Post } from '@flare/web-presenters/timeline.svelte';
	import { appHref } from '$lib/routing';
	import type { TimelineReadingState } from '@flare/web-presenters/timelineItem.svelte';
	import { distanceFromNewest, scrollParent, trackReadingPosition, type TimelineViewportMeasure } from '$lib/timeline/readingPosition';
	import { tick, untrack } from 'svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import GalleryTile from './GalleryTile.svelte';
	import PostLoadingPlaceholder from './post/PostLoadingPlaceholder.svelte';
	import { defaultTimelineAppearance } from './post/postUtils';
	import TimelineItem from './TimelineItem.svelte';
	import TimelineLoadingPlaceholderList from './TimelineLoadingPlaceholderList.svelte';

	let {
		listState,
		detailStatusKey = null,
		loadGap = null,
		reading = null,
		newestAtBottom: newestAtBottomSetting = false,
		positionKey = null,
	}: {
		listState: PagingState<UiTimelineV2>;
		detailStatusKey?: MicroBlogKey | null;
		loadGap?: ((index: number) => void) | null;
		reading?: TimelineReadingState | null;
		newestAtBottom?: boolean;
		positionKey?: string | null;
	} = $props();

	function reloginHref(relogin: KagariRelogin): string {
		const params = new URLSearchParams({ host: relogin.host, account: relogin.id });
		return appHref(`/login?${params.toString()}`);
	}

	const environmentSettings = useEnvironmentSettings();
	const timelineAppearanceState = $derived(environmentSettings.timelineAppearance());
	const contentPadding = 16;
	const cardItemGap = 16;
	const displayMode = $derived<TimelineDisplayMode>(
		timelineAppearanceState.type === 'Success'
			? timelineAppearanceState.data.timelineDisplayMode
			: defaultTimelineAppearance.timelineDisplayMode
	);
	const galleryMode = $derived(displayMode === 'Gallery');
	const newestAtBottom = $derived(newestAtBottomSetting && !galleryMode);
	const cardStyleItems = $derived(!galleryMode && displayMode !== 'Plain');
	const items = $derived.by<(UiTimelineV2 | null)[] | null>(() => {
		if (listState.type !== 'Success') return null;
		const state = listState;
		return Array.from({ length: state.itemCount }, (_, index) => state.peek(index) ?? null);
	});
	const itemIndexes = $derived(items ? items.map((_, index) => index) : []);

	const NEWEST_EDGE_SLOP = 24;
	let listElement = $state<HTMLDivElement | null>(null);
	let atNewestEdge = $state(true);
	let newPostCount = $state(0);
	let previousKeys = new Set<string>();
	const showNewPosts = $derived(
		listState.type === 'Success' &&
			!atNewestEdge &&
			(reading ? reading.hasNewContent : newPostCount > 0)
	);

	function scrollToNewest() {
		const list = listElement;
		if (!list) return;
		const scroller = scrollParent(list);
		const distance = distanceFromNewest(list, scroller, newestAtBottom);
		if (distance <= 0) return;
		(scroller ?? window).scrollBy(0, newestAtBottom ? distance : -distance);
	}

	function showNewest() {
		newPostCount = 0;
		reading?.showLatest();
		scrollToNewest();
	}

	function viewportMeasured(measure: TimelineViewportMeasure) {
		atNewestEdge = measure.distanceFromNewest <= NEWEST_EDGE_SLOP;
		if (atNewestEdge) newPostCount = 0;
		else newPostCount = Math.min(newPostCount, measure.firstVisibleIndex());
	}

	$effect(() => {
		if (listState.type === 'Empty') {
			previousKeys = new Set();
			return;
		}
		if (!items) return;
		const keys: string[] = [];
		for (const item of items) {
			const key = item?.itemKey;
			if (key) keys.push(key);
		}
		if (keys.length === 0) return;
		untrack(() => {
			if (previousKeys.size > 0) {
				let prepended = 0;
				while (prepended < keys.length && !previousKeys.has(keys[prepended])) prepended++;
				if (prepended > 0 && prepended < keys.length && !reading) {
					if (atNewestEdge) tick().then(scrollToNewest);
					else newPostCount += prepended;
				}
			}
			previousKeys = new Set(keys);
		});
	});

	const GALLERY_GAP = 8;
	let galleryWidth = $state(0);
	const galleryColumnCount = $derived.by(() => {
		const minWidth = galleryWidth >= 600 ? 240 : 160;
		return Math.max(1, Math.floor((galleryWidth - GALLERY_GAP * 2 + GALLERY_GAP) / (minWidth + GALLERY_GAP)));
	});
	const galleryColumns = $derived.by(() => {
		const count = galleryColumnCount;
		const columns: number[][] = Array.from({ length: count }, () => []);
		if (!galleryMode || !items) return columns;
		const heights = new Array<number>(count).fill(0);
		for (let index = 0; index < items.length; index++) {
			let target = 0;
			for (let column = 1; column < count; column++) {
				if (heights[column] < heights[target]) target = column;
			}
			columns[target].push(index);
			heights[target] += galleryTileHeight(items[index]);
		}
		return columns;
	});

	function galleryTileHeight(item: UiTimelineV2 | null | undefined): number {
		let post: UiTimelineV2Post | null = null;
		if (item?.type === 'Post') post = item as unknown as UiTimelineV2Post;
		else if (item?.type === 'TimelinePostItem') {
			const timelinePostItem = item as Extract<UiTimelineV2, { type: 'TimelinePostItem' }>;
			post = timelinePostItem.presentation.repost ?? timelinePostItem.post;
		}
		const media = post?.images[0];
		if (!media || media.type === 'Audio') return 1.6;
		return Math.min(Math.max(media.height, 1) / Math.max(media.width, 1), 2.4) + 0.6;
	}

	let requestedListKey = '';
	let requestedVisibleIndexes = new Set<number>();

	$effect(() => {
		const key = listState.type === 'Success' ? `success:${listState.itemCount}` : listState.type;
		if (key === requestedListKey) return;

		requestedListKey = key;
		requestedVisibleIndexes = new Set<number>();
	});

	function requestItem(index: number) {
		if (listState.type !== 'Success' || requestedVisibleIndexes.has(index)) {
			return;
		}

		requestedVisibleIndexes.add(index);
		listState.get(index);
	}

	const visibleIndexes = new Map<Element, number>();
	let visibilityObserver: IntersectionObserver | null = null;

	function observeVisibility(node: HTMLElement) {
		if (typeof IntersectionObserver === 'undefined') return false;
		visibilityObserver ??= new IntersectionObserver(
			(entries) => {
				for (const entry of entries) {
					if (!entry.isIntersecting) continue;
					const index = visibleIndexes.get(entry.target);
					if (index !== undefined) requestItem(index);
				}
			},
			{
				root: null,
				threshold: 0,
			}
		);
		visibilityObserver.observe(node);
		return true;
	}

	$effect(() => () => {
		visibilityObserver?.disconnect();
		visibilityObserver = null;
		visibleIndexes.clear();
	});

	function loadWhenVisible(node: HTMLElement, index: number) {
		visibleIndexes.set(node, index);

		if (!observeVisibility(node)) {
			queueMicrotask(() => requestItem(index));
			return {
				update(nextIndex: number) {
					visibleIndexes.set(node, nextIndex);
					queueMicrotask(() => requestItem(nextIndex));
				},
				destroy() {
					visibleIndexes.delete(node);
				},
			};
		}

		return {
			update(nextIndex: number) {
				visibleIndexes.set(node, nextIndex);
			},
			destroy() {
				visibilityObserver?.unobserve(node);
				visibleIndexes.delete(node);
			},
		};
	}
</script>

<div
	class:card-mode={cardStyleItems}
	class:plain-mode={!cardStyleItems}
	class="timeline-list"
	use:trackReadingPosition={{ reading, items, newestAtBottom, ordered: !galleryMode, onMeasure: viewportMeasured, positionKey }}
	bind:this={listElement}
	style={`--timeline-content-padding: ${contentPadding}px; --timeline-card-gap: ${cardItemGap}px;`}
>
	{#snippet newPostsButton()}
		<div class="new-posts" class:new-posts-bottom={newestAtBottom}>
			<button class="btn btn-sm btn-primary rounded-full new-posts-button" type="button" onclick={showNewest}>
				<FaIcon name={newestAtBottom ? 'AnglesDown' : 'AnglesUp'} size={13} />
				<span>{reading ? m.timelineViewLatest() : m.timelineNewPosts({ count: newPostCount })}</span>
			</button>
		</div>
	{/snippet}
	{#snippet appendStateView()}
		{#if listState.type === 'Success'}
	{#if listState.appendState.type === 'Loading'}
		<div class="timeline-append-state">
			<progress class="progress progress-primary timeline-append-progress"></progress>
		</div>
	{:else if listState.appendState.type === 'Error'}
		<div class="timeline-append-state">
			<div class="alert alert-error timeline-append-error">
				<KagariErrorText
					text={listState.appendState.relogin ? m.kagariLoginExpired() : m.timelineUnableToLoadMorePosts()}
					detail={listState.appendState.relogin ? null : listState.appendState.message}
				/>
				{#if listState.appendState.relogin}
					<a class="btn btn-sm btn-primary" href={reloginHref(listState.appendState.relogin)}>{m.kagariRelogin()}</a>
				{:else}
					<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
				{/if}
			</div>
		</div>
	{:else if listState.appendState.endOfPaginationReached && (detailStatusKey === null || listState.itemCount === 0 || items?.[0]?.type !== 'User')}
		<div class="timeline-append-end">{m.timelineNoMorePosts()}</div>
	{/if}
		{/if}
	{/snippet}
	{#if showNewPosts && !newestAtBottom}
		{@render newPostsButton()}
	{/if}
	{#if listState.type === 'Loading'}
		<TimelineLoadingPlaceholderList />
	{:else if listState.type === 'Error'}
		<div class="timeline-list-state">
			<div class="alert alert-error">
				<KagariErrorText
					text={listState.relogin ? m.kagariLoginExpired() : m.timelineUnableToLoadTimeline()}
					detail={listState.relogin ? null : listState.message}
				/>
				{#if listState.relogin}
					<a class="btn btn-sm btn-primary" href={reloginHref(listState.relogin)}>{m.kagariRelogin()}</a>
				{:else}
					<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
				{/if}
			</div>
		</div>
	{:else if listState.type === 'Empty'}
		<div class="timeline-list-empty">
			<span>{m.timelineEmpty()}</span>
		</div>
	{:else if galleryMode}
		<div class="timeline-gallery" bind:clientWidth={galleryWidth} style={`--gallery-gap: ${GALLERY_GAP}px;`}>
			<div class="timeline-gallery-columns">
				{#each galleryColumns as column, columnIndex (columnIndex)}
					<div class="timeline-gallery-column">
						{#each column as index (index)}
							{@const item = items?.[index]}
							<div class="timeline-gallery-cell" data-timeline-index={index} use:loadWhenVisible={index}>
								{#if item}
									<GalleryTile {item} />
								{:else}
									<div class="timeline-gallery-placeholder rounded-box"></div>
								{/if}
							</div>
						{/each}
					</div>
				{/each}
			</div>
			{@render appendStateView()}
		</div>
	{:else}
		<div class="timeline-list-body" class:newest-at-bottom={newestAtBottom}>
			{#each itemIndexes as index (index)}
				{@const item = items?.[index]}
				<article
					class:card-row={cardStyleItems}
					class:plain-row={!cardStyleItems}
					class="timeline-row"
					data-timeline-index={index}
					data-kagari-item={item?.itemKey}
					use:loadWhenVisible={index}
				>
					<div class:rounded-box={cardStyleItems} class="timeline-row-content bg-base-100">
						{#if item}
							<TimelineItem {item} {detailStatusKey} onLoadGap={loadGap ? () => loadGap(index) : null} />
						{:else}
							<PostLoadingPlaceholder />
						{/if}
					</div>

					{#if !cardStyleItems && index < listState.itemCount - 1}
						<div class="divider timeline-row-divider"></div>
					{/if}
				</article>
			{/each}

			{@render appendStateView()}
		</div>
	{/if}
	{#if showNewPosts && newestAtBottom}
		{@render newPostsButton()}
	{/if}
</div>

<style>
	.new-posts {
		position: sticky;
		top: calc(var(--app-top-bar-height, 0px) + 0.75rem);
		z-index: 5;
		display: flex;
		height: 0;
		justify-content: center;
		overflow: visible;
	}

	.new-posts-bottom {
		top: auto;
		bottom: calc(var(--app-bottom-bar-height, 0px) + 2.75rem);
	}

	.new-posts-button {
		gap: 0.5rem;
		padding-inline: 1rem;
		box-shadow: 0 2px 8px color-mix(in oklab, var(--color-base-content) 22%, transparent);
	}

	.timeline-list {
		min-height: 100%;
		min-width: 0;
	}

	.timeline-list.card-mode {
		background: var(--color-base-200);
	}

	.timeline-list.plain-mode {
		background: var(--color-base-100);
	}

	.timeline-list-state {
		display: grid;
		min-width: 0;
		gap: 0.5rem;
		padding: var(--timeline-content-padding);
	}

	.timeline-list-empty {
		display: grid;
		min-height: 12rem;
		place-items: center;
		padding: var(--timeline-content-padding);
		color: color-mix(in oklab, var(--color-base-content) 56%, transparent);
		font-size: 0.9rem;
	}

	.timeline-gallery {
		min-height: 100%;
		min-width: 0;
		padding: var(--gallery-gap);
		background: var(--color-base-200);
	}

	.timeline-gallery-columns {
		display: flex;
		align-items: flex-start;
		gap: var(--gallery-gap);
	}

	.timeline-gallery-column {
		display: grid;
		flex: 1 1 0;
		min-width: 0;
		gap: var(--gallery-gap);
	}

	.timeline-gallery-cell {
		min-width: 0;
	}

	.timeline-gallery-placeholder {
		aspect-ratio: 3 / 4;
		background: var(--color-base-100);
	}

	.timeline-list-body {
		position: relative;
		min-width: 0;
		min-height: 100%;
	}

	.card-mode .timeline-list-body {
		display: grid;
		gap: var(--timeline-card-gap);
		padding: var(--timeline-content-padding);
		background: var(--color-base-200);
	}

	.plain-mode .timeline-list-body {
		background: var(--color-base-100);
	}

	.timeline-list-body.newest-at-bottom {
		display: flex;
		flex-direction: column-reverse;
	}

	.timeline-row {
		min-width: 0;
	}

	.timeline-row-content {
		min-width: 0;
		width: 100%;
		overflow: hidden;
	}

	.card-row .timeline-row-content {
		border: 1px solid var(--kagari-line);
	}

	.timeline-row-divider {
		--divider-m: 0;
	}

	.timeline-append-state {
		min-width: 0;
		padding: 0.5rem 0;
	}

	.plain-mode .timeline-append-state {
		padding-inline: var(--timeline-content-padding);
	}

	.timeline-append-progress {
		display: block;
		width: 100%;
		height: 0.15rem;
	}

	.timeline-append-error {
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
	}

	.timeline-append-end {
		min-width: 0;
		padding: 0.5rem var(--timeline-content-padding);
		text-align: center;
		color: color-mix(in oklab, var(--color-base-content) 56%, transparent);
		font-size: 0.9rem;
	}
</style>
