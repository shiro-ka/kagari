import type { UiTimelineV2 } from '@flare/web-presenters/timeline.svelte';
import type { TimelineReadingState } from '@flare/web-presenters/timelineItem.svelte';

export type TimelineViewportMeasure = {
	distanceFromNewest: number;
	firstVisibleIndex: () => number;
};

type ReadingParams = {
	reading: TimelineReadingState | null;
	items: readonly (UiTimelineV2 | null)[] | null;
	newestAtBottom: boolean;
	ordered: boolean;
	onMeasure?: (measure: TimelineViewportMeasure) => void;
	positionKey?: string | null;
};

type RememberedPosition = { key: string | null; index: number; offset: number };

const rememberedPositions = new Map<string, RememberedPosition>();

export function scrollParent(node: HTMLElement): HTMLElement | null {
	for (let element = node.parentElement; element; element = element.parentElement) {
		const overflow = getComputedStyle(element).overflowY;
		if (overflow === 'auto' || overflow === 'scroll') return element;
	}
	return null;
}

function viewEdges(scroller: HTMLElement | null): [number, number] {
	if (!scroller) {
		const bar = document.querySelector('.app-top-bar-header');
		return [Math.max(0, bar?.getBoundingClientRect().bottom ?? 0), window.innerHeight];
	}
	const top = scroller.getBoundingClientRect().top;
	return [top, top + scroller.clientHeight];
}

export function distanceFromNewest(list: HTMLElement, scroller: HTMLElement | null, newestAtBottom: boolean): number {
	const [top, bottom] = viewEdges(scroller);
	const rect = list.getBoundingClientRect();
	return newestAtBottom ? rect.bottom - bottom : top - rect.top;
}

function firstMatching(rows: readonly HTMLElement[], ordered: boolean, visible: (rect: DOMRect) => boolean): number {
	if (!ordered) {
		for (let index = 0; index < rows.length; index++) {
			if (visible(rows[index].getBoundingClientRect())) return index;
		}
		return -1;
	}
	let low = 0;
	let high = rows.length;
	while (low < high) {
		const middle = (low + high) >> 1;
		if (visible(rows[middle].getBoundingClientRect())) high = middle;
		else low = middle + 1;
	}
	return low < rows.length ? low : -1;
}

export function trackReadingPosition(node: HTMLElement, initial: ReadingParams) {
	let params = initial;
	const scroller = scrollParent(node);
	const scrollTarget: HTMLElement | Window = scroller ?? window;
	let restoring = false;
	let frame = 0;
	let trackingFrame = false;
	let settle: ReturnType<typeof setTimeout> | undefined;
	let restoreFrame = 0;
	let startedAtNewest = false;
	let remembered = initial.positionKey ? (rememberedPositions.get(initial.positionKey) ?? null) : null;

	const viewTop = () => (scroller ? scroller.getBoundingClientRect().top : 0);
	const viewBottom = () =>
		scroller ? scroller.getBoundingClientRect().top + scroller.clientHeight : window.innerHeight;

	let rowCache: HTMLElement[] | null = null;
	const rowWatcher = new MutationObserver(() => {
		rowCache = null;
	});
	rowWatcher.observe(node, { childList: true, subtree: true });

	function rows(): HTMLElement[] {
		return (rowCache ??= Array.from(node.querySelectorAll<HTMLElement>('[data-timeline-index]')));
	}

	function rowOffset(rect: DOMRect): number {
		return params.newestAtBottom ? viewBottom() - rect.bottom : rect.top - viewTop();
	}

	function firstVisible(list: readonly HTMLElement[] = rows()): [number, number] | null {
		const items = params.items;
		if (!items) return null;
		const top = viewTop();
		const bottom = viewBottom();
		const isVisible = (rect: DOMRect) => (params.newestAtBottom ? rect.top < bottom : rect.bottom > top);
		const start = firstMatching(list, params.ordered, isVisible);
		if (start < 0) return null;
		for (let position = start; position < list.length; position++) {
			const row = list[position];
			const rect = row.getBoundingClientRect();
			if (!isVisible(rect)) continue;
			const index = Number(row.dataset.timelineIndex);
			const item = items[index];
			if (!item || item.type === 'Gap') continue;
			return [index, rowOffset(rect)];
		}
		return null;
	}

	function measure(list: () => HTMLElement[]) {
		const onMeasure = params.onMeasure;
		if (!onMeasure) return;
		const newestAtBottom = params.newestAtBottom;
		onMeasure({
			distanceFromNewest: distanceFromNewest(node, scroller, newestAtBottom),
			firstVisibleIndex: () => {
				const [top, bottom] = viewEdges(scroller);
				const all = list();
				const position = firstMatching(all, params.ordered, (rect) =>
					newestAtBottom ? rect.top < bottom : rect.bottom > top
				);
				return position < 0 ? 0 : Number(all[position].dataset.timelineIndex);
			},
		});
	}

	function onScroll() {
		const reading = params.reading;
		const tracking = !restoring && reading !== null;
		if (tracking && reading.restorePosition) reading.restorationFinished();
		trackingFrame ||= tracking;
		cancelAnimationFrame(frame);
		frame = requestAnimationFrame(() => {
			const track = trackingFrame;
			trackingFrame = false;
			measure(rows);
			if (!track) return;
			const position = firstVisible();
			if (position) params.reading?.viewportChanged(position[0], position[1]);
		});
		if (!tracking && !params.positionKey) return;
		clearTimeout(settle);
		settle = setTimeout(() => {
			const position = firstVisible();
			if (!position) return;
			remember(position);
			if (!tracking || !params.reading) return;
			params.reading.positionChanged(position[0], position[1]);
			params.reading.savePosition();
		}, 250);
	}

	function remember([index, offset]: [number, number]) {
		if (!params.positionKey || remembered) return;
		rememberedPositions.set(params.positionKey, { key: params.items?.[index]?.itemKey ?? null, index, offset });
	}

	function rememberedTarget(): { index: number; offset: number } | null {
		const items = params.items;
		if (!remembered || !items) return null;
		const { key, index, offset } = remembered;
		const found = key ? items.findIndex((item) => item?.itemKey === key) : -1;
		if (found >= 0) return { index: found, offset };
		if (index < items.length) return { index, offset };
		remembered = null;
		return null;
	}

	function scrollQuietly(scroll: () => void) {
		restoring = true;
		scroll();
		setTimeout(() => {
			restoring = false;
		}, 100);
	}

	function startAtNewest() {
		if (startedAtNewest || !params.newestAtBottom || !params.items) return;
		startedAtNewest = true;
		if (params.reading?.restorePosition || remembered) return;
		scrollQuietly(() => scrollTarget.scrollBy(0, node.getBoundingClientRect().bottom - viewBottom()));
	}

	function restore() {
		startAtNewest();
		const reading = params.reading;
		const pending = reading?.restorePosition ?? null;
		const target = pending ?? rememberedTarget();
		if (!target || !params.items?.[target.index]) return;
		const row = node.querySelector<HTMLElement>(`[data-timeline-index="${target.index}"]`);
		if (!row) return;
		const delta = rowOffset(row.getBoundingClientRect()) - target.offset;
		scrollQuietly(() => scrollTarget.scrollBy(0, params.newestAtBottom ? -delta : delta));
		remembered = null;
		if (pending) reading?.restorationFinished();
	}

	function scheduleRestore() {
		cancelAnimationFrame(restoreFrame);
		restoreFrame = requestAnimationFrame(restore);
	}

	function onVisibilityChange() {
		if (document.visibilityState === 'hidden') params.reading?.savePosition();
	}

	scrollTarget.addEventListener('scroll', onScroll, { passive: true });
	document.addEventListener('visibilitychange', onVisibilityChange);
	scheduleRestore();

	return {
		update(next: ReadingParams) {
			params = next;
			scheduleRestore();
		},
		destroy() {
			rowWatcher.disconnect();
			scrollTarget.removeEventListener('scroll', onScroll);
			document.removeEventListener('visibilitychange', onVisibilityChange);
			cancelAnimationFrame(frame);
			cancelAnimationFrame(restoreFrame);
			clearTimeout(settle);
			params.reading?.savePosition();
		},
	};
}
