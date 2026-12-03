<script lang="ts">
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { TimelineDisplayMode } from '$lib/environment/environmentSettings.svelte';
	import type { MicroBlogKey, PagingState, UiTimelineV2 } from '@flare/web-presenters/timeline.svelte';
	import type { TimelineReadingState } from '@flare/web-presenters/timelineItem.svelte';
	import { scrollParent, trackReadingPosition } from '$lib/timeline/readingPosition';
	import { tick, untrack } from 'svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import PostLoadingPlaceholder from './post/PostLoadingPlaceholder.svelte';
	import { defaultTimelineAppearance } from './post/postUtils';
	import TimelineItem from './TimelineItem.svelte';
	import TimelineLoadingPlaceholderList from './TimelineLoadingPlaceholderList.svelte';

	let {
		listState,
		detailStatusKey = null,
		loadGap = null,
		reading = null,
		newestAtBottom = false,
	}: {
		listState: PagingState<UiTimelineV2>;
		detailStatusKey?: MicroBlogKey | null;
		loadGap?: ((index: number) => void) | null;
		reading?: TimelineReadingState | null;
		newestAtBottom?: boolean;
	} = $props();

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
	const cardStyleItems = $derived(!galleryMode && displayMode !== 'Plain');
	const itemIndexes = $derived(
		listState.type === 'Success'
			? Array.from({ length: listState.itemCount }, (_, index) => index)
			: []
	);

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

	function viewEdges(scroller: HTMLElement | null): [number, number] {
		if (!scroller) return [0, window.innerHeight];
		const top = scroller.getBoundingClientRect().top;
		return [top, top + scroller.clientHeight];
	}

	function distanceFromNewest(list: HTMLElement, scroller: HTMLElement | null): number {
		const [top, bottom] = viewEdges(scroller);
		const rect = list.getBoundingClientRect();
		return newestAtBottom ? rect.bottom - bottom : top - rect.top;
	}

	function firstVisibleIndex(list: HTMLElement, scroller: HTMLElement | null): number {
		const [top, bottom] = viewEdges(scroller);
		for (const row of list.querySelectorAll<HTMLElement>('[data-timeline-index]')) {
			const rect = row.getBoundingClientRect();
			if (newestAtBottom ? rect.top < bottom : rect.bottom > top) return Number(row.dataset.timelineIndex);
		}
		return 0;
	}

	function scrollToNewest() {
		const list = listElement;
		if (!list) return;
		const scroller = scrollParent(list);
		(scroller ?? window).scrollBy(0, newestAtBottom ? distanceFromNewest(list, scroller) : -distanceFromNewest(list, scroller));
	}

	function showNewest() {
		newPostCount = 0;
		reading?.showLatest();
		scrollToNewest();
	}

	$effect(() => {
		const list = listElement;
		if (!list) return;
		const scroller = scrollParent(list);
		const target: HTMLElement | Window = scroller ?? window;
		let frame = 0;
		const measure = () => {
			cancelAnimationFrame(frame);
			frame = requestAnimationFrame(() => {
				atNewestEdge = distanceFromNewest(list, scroller) <= NEWEST_EDGE_SLOP;
				if (atNewestEdge) newPostCount = 0;
				else newPostCount = Math.min(newPostCount, firstVisibleIndex(list, scroller));
			});
		};
		target.addEventListener('scroll', measure, { passive: true });
		return () => {
			target.removeEventListener('scroll', measure);
			cancelAnimationFrame(frame);
		};
	});

	$effect(() => {
		if (listState.type === 'Empty') {
			previousKeys = new Set();
			return;
		}
		if (listState.type !== 'Success') return;
		const keys: string[] = [];
		for (let index = 0; index < listState.itemCount; index++) {
			const key = listState.peek(index)?.itemKey;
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

	let requestedListKey = '';
	let requestedVisibleIndexes = new Set<number>();

	$effect(() => {
		const key = listState.type === 'Success' ? `success:${listState.itemCount}` : listState.type;
		if (key === requestedListKey) return;

		requestedListKey = key;
		requestedVisibleIndexes = new Set<number>();
	});

	function requestItem(index: number) {
		if (galleryMode || listState.type !== 'Success' || requestedVisibleIndexes.has(index)) {
			return;
		}

		requestedVisibleIndexes.add(index);
		listState.get(index);
	}

	function loadWhenVisible(node: HTMLElement, index: number) {
		let currentIndex = index;
		let observer: IntersectionObserver | null = null;

		if (typeof IntersectionObserver === 'undefined') {
			queueMicrotask(() => requestItem(currentIndex));
			return {
				update(nextIndex: number) {
					currentIndex = nextIndex;
					queueMicrotask(() => requestItem(currentIndex));
				},
			};
		}

		observer = new IntersectionObserver(
			(entries) => {
				if (entries.some((entry) => entry.isIntersecting)) {
					requestItem(currentIndex);
				}
			},
			{
				root: null,
				threshold: 0,
			}
		);
		observer.observe(node);

		return {
			update(nextIndex: number) {
				currentIndex = nextIndex;
			},
			destroy() {
				observer?.disconnect();
			},
		};
	}
</script>

<div
	class:card-mode={cardStyleItems}
	class:plain-mode={!cardStyleItems}
	class="timeline-list"
	use:trackReadingPosition={{ reading, listState, newestAtBottom }}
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
	{#if showNewPosts && !newestAtBottom}
		{@render newPostsButton()}
	{/if}
	{#if listState.type === 'Loading'}
		<TimelineLoadingPlaceholderList />
	{:else if listState.type === 'Error'}
		<div class="timeline-list-state">
			<div class="alert alert-error">
				<span>{listState.message ?? m.timelineUnableToLoadTimeline()}</span>
			</div>
		</div>
	{:else if listState.type === 'Empty'}
		<div class="timeline-list-empty">
			<span>{m.timelineEmpty()}</span>
		</div>
	{:else if galleryMode}
		<div class="timeline-gallery-slot"></div>
	{:else}
		<div class="timeline-list-body" class:newest-at-bottom={newestAtBottom}>
			{#each itemIndexes as index (index)}
				{@const item = listState.peek(index)}
				<article
					class:card-row={cardStyleItems}
					class:plain-row={!cardStyleItems}
					class="timeline-row"
					data-timeline-index={index}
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

			{#if listState.appendState.type === 'Loading'}
				<div class="timeline-append-state">
					<progress class="progress progress-primary timeline-append-progress"></progress>
				</div>
			{:else if listState.appendState.type === 'Error'}
				<div class="timeline-append-state">
					<div class="alert alert-error timeline-append-error">
						<span>{listState.appendState.message ?? m.timelineUnableToLoadMorePosts()}</span>
						<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{:else if listState.appendState.endOfPaginationReached && (detailStatusKey === null || listState.itemCount === 0 || listState.peek(0)?.type !== 'User')}
				<div class="timeline-append-end">{m.timelineNoMorePosts()}</div>
			{/if}
		</div>
	{/if}
	{#if showNewPosts && newestAtBottom}
		{@render newPostsButton()}
	{/if}
</div>

<style>
	.new-posts {
		position: sticky;
		top: 0.75rem;
		z-index: 5;
		display: flex;
		height: 0;
		justify-content: center;
		overflow: visible;
	}

	.new-posts-bottom {
		top: auto;
		bottom: calc(0.75rem + 2rem);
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

	.timeline-gallery-slot {
		min-height: 100%;
		min-width: 0;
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
		border: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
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
