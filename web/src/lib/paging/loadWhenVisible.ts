import type { PagingState } from '@flare/web-presenters/search.svelte';

function requestItem<T>(state: PagingState<T>, index: number): void {
	if (state.type !== 'Success') return;
	state.get(index);
}

export function loadWhenVisible<T>(node: HTMLElement, params: { state: PagingState<T>; index: number }) {
	let current = params;
	let observer: IntersectionObserver | null = null;

	const request = () => requestItem(current.state, current.index);

	if (typeof IntersectionObserver === 'undefined') {
		queueMicrotask(request);
		return {
			update(next: { state: PagingState<T>; index: number }) {
				current = next;
				queueMicrotask(request);
			},
		};
	}

	observer = new IntersectionObserver((entries) => {
		if (entries.some((entry) => entry.isIntersecting)) request();
	});
	observer.observe(node);

	return {
		update(next: { state: PagingState<T>; index: number }) {
			current = next;
		},
		destroy() {
			observer?.disconnect();
		},
	};
}
