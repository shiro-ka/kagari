import type { PagingState, UiTimelineV2 } from '@flare/web-presenters/timeline.svelte';
import type { TimelineReadingState } from '@flare/web-presenters/timelineItem.svelte';

type ReadingParams = {
	reading: TimelineReadingState | null;
	listState: PagingState<UiTimelineV2>;
};

function scrollParent(node: HTMLElement): HTMLElement | null {
	for (let element = node.parentElement; element; element = element.parentElement) {
		const overflow = getComputedStyle(element).overflowY;
		if (overflow === 'auto' || overflow === 'scroll') return element;
	}
	return null;
}

export function trackReadingPosition(node: HTMLElement, initial: ReadingParams) {
	let params = initial;
	const scroller = scrollParent(node);
	const scrollTarget: HTMLElement | Window = scroller ?? window;
	let restoring = false;
	let frame = 0;
	let settle: ReturnType<typeof setTimeout> | undefined;
	let restoreFrame = 0;

	const viewTop = () => (scroller ? scroller.getBoundingClientRect().top : 0);

	function firstVisible(): [number, number] | null {
		const state = params.listState;
		if (state.type !== 'Success') return null;
		const top = viewTop();
		for (const row of node.querySelectorAll<HTMLElement>('[data-timeline-index]')) {
			const rect = row.getBoundingClientRect();
			if (rect.bottom <= top) continue;
			const index = Number(row.dataset.timelineIndex);
			const item = state.peek(index);
			if (!item || item.type === 'Gap') continue;
			return [index, rect.top - top];
		}
		return null;
	}

	function onScroll() {
		const reading = params.reading;
		if (restoring || !reading) return;
		if (reading.restorePosition) reading.restorationFinished();
		cancelAnimationFrame(frame);
		frame = requestAnimationFrame(() => {
			const position = firstVisible();
			if (position) params.reading?.viewportChanged(position[0], position[1]);
		});
		clearTimeout(settle);
		settle = setTimeout(() => {
			const position = firstVisible();
			if (!position || !params.reading) return;
			params.reading.positionChanged(position[0], position[1]);
			params.reading.savePosition();
		}, 250);
	}

	function restore() {
		const reading = params.reading;
		const target = reading?.restorePosition;
		const state = params.listState;
		if (!reading || !target || state.type !== 'Success' || !state.peek(target.index)) return;
		const row = node.querySelector<HTMLElement>(`[data-timeline-index="${target.index}"]`);
		if (!row) return;
		restoring = true;
		scrollTarget.scrollBy(0, row.getBoundingClientRect().top - viewTop() - target.offset);
		reading.restorationFinished();
		setTimeout(() => {
			restoring = false;
		}, 100);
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
			scrollTarget.removeEventListener('scroll', onScroll);
			document.removeEventListener('visibilitychange', onVisibilityChange);
			cancelAnimationFrame(frame);
			cancelAnimationFrame(restoreFrame);
			clearTimeout(settle);
			params.reading?.savePosition();
		},
	};
}
