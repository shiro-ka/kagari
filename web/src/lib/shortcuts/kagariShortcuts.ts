import { shortcutSettings } from '$lib/shortcuts/shortcutSettings.svelte';

export type KagariShortcutHandlers = {
	compose: () => void;
	search: () => void;
	help: () => void;
};

export const KAGARI_DECK_SWITCH_EVENT = 'kagari-deck-switch';

const ACTIONS: Record<string, string[]> = {
	l: ['Like', 'Unlike', 'Heart', 'Favourite', 'UnFavourite'],
	r: ['Retweet', 'Unretweet'],
	q: ['Quote'],
	c: ['Reply', 'Comment'],
	b: ['Bookmark', 'Unbookmark'],
};

const LIVE_STAGE = '.content-stage:not(.background-snapshot-host)';

function typing(target: EventTarget | null): boolean {
	if (!(target instanceof HTMLElement)) return false;
	if (target.isContentEditable) return true;
	return target.closest('input, textarea, select, [contenteditable=""], [contenteditable="true"]') !== null;
}

function blocked(): boolean {
	return document.querySelector('dialog[open], [popover]:not([popover="manual"]):popover-open') !== null;
}

function columns(): HTMLElement[] {
	const stage = document.querySelector<HTMLElement>(LIVE_STAGE);
	if (!stage) return [];
	const deck = Array.from(stage.querySelectorAll<HTMLElement>('.deck-column'));
	return deck.length > 0 ? deck : [stage];
}

function mainPost(row: Element): HTMLElement | null {
	return row.querySelector<HTMLElement>('.timeline-post');
}

function rows(column: HTMLElement): HTMLElement[] {
	return Array.from(column.querySelectorAll<HTMLElement>('.timeline-row')).filter((row) => mainPost(row) !== null);
}

function currentRow(): HTMLElement | null {
	const active = document.activeElement;
	if (!(active instanceof HTMLElement)) return null;
	const row = active.closest<HTMLElement>('.timeline-row');
	return row && row.closest(LIVE_STAGE) ? row : null;
}

function currentColumnIndex(all: HTMLElement[]): number {
	const active = document.activeElement;
	const index = all.findIndex((column) => active instanceof Node && column.contains(active));
	return index >= 0 ? index : 0;
}

function firstVisibleRow(column: HTMLElement): HTMLElement | null {
	const list = rows(column);
	const top = column.getBoundingClientRect().top;
	return list.find((row) => row.getBoundingClientRect().bottom > top + 1) ?? list[0] ?? null;
}

function focusRow(row: HTMLElement | null): boolean {
	const post = row ? mainPost(row) : null;
	if (!post) return false;
	if (!post.hasAttribute('tabindex')) post.tabIndex = -1;
	post.focus({ preventScroll: true });
	post.scrollIntoView({ block: 'nearest' });
	return true;
}

function moveRow(step: number): boolean {
	const all = columns();
	const column = all[currentColumnIndex(all)];
	if (!column) return false;
	const row = currentRow();
	if (!row || !column.contains(row)) return focusRow(firstVisibleRow(column));
	const list = rows(column);
	const index = list.indexOf(row);
	return focusRow(list[index + step] ?? null);
}

function focusColumn(index: number): boolean {
	const column = columns()[index];
	if (!column) return false;
	return focusRow(firstVisibleRow(column));
}

function postAction(icons: string[]): boolean {
	const row = currentRow();
	const post = row ? mainPost(row) : null;
	if (!post) return false;
	const button = Array.from(post.querySelectorAll<HTMLElement>('[data-kagari-action]')).find(
		(element) =>
			element.closest('.timeline-post') === post && icons.includes(element.dataset.kagariAction ?? ''),
	);
	if (!button) return false;
	button.click();
	return true;
}

function visibleDeckSwitcher(): HTMLElement | null {
	return (
		Array.from(document.querySelectorAll<HTMLElement>('.deck-switcher')).find(
			(button) => button.getClientRects().length > 0,
		) ?? null
	);
}

function openDeckMenu(): boolean {
	const button = visibleDeckSwitcher();
	if (!button) return false;
	button.click();
	return true;
}

function switchDeck(index: number): boolean {
	if (!visibleDeckSwitcher()) return false;
	window.dispatchEvent(new CustomEvent(KAGARI_DECK_SWITCH_EVENT, { detail: index }));
	return true;
}

function openPost(): boolean {
	const row = currentRow();
	const post = row ? mainPost(row) : null;
	if (!post) return false;
	post.click();
	return true;
}

export function installKagariShortcuts(handlers: KagariShortcutHandlers): () => void {
	function onKeydown(event: KeyboardEvent): void {
		if (event.defaultPrevented || event.isComposing || event.keyCode === 229) return;
		if (!shortcutSettings.enabled) return;
		if (event.ctrlKey || event.metaKey || event.altKey) return;
		if (typing(event.target) || blocked()) return;
		let handled = false;
		const key = event.key;
		const digit = /^Digit([1-9])$/.exec(event.code);
		if (event.shiftKey && digit) handled = switchDeck(Number(digit[1]) - 1);
		else if (key === 'd') handled = openDeckMenu();
		else if (key === 'j' || key === 'ArrowDown') handled = moveRow(1);
		else if (key === 'k' || key === 'ArrowUp') handled = moveRow(-1);
		else if (key === 'ArrowRight' || key === 'ArrowLeft') {
			const all = columns();
			handled = all.length > 1 && focusColumn(currentColumnIndex(all) + (key === 'ArrowRight' ? 1 : -1));
		} else if (/^[1-9]$/.test(key)) handled = focusColumn(Number(key) - 1);
		else if (key === 'o') handled = openPost();
		else if (key in ACTIONS) handled = postAction(ACTIONS[key]);
		else if (key === 'n') {
			handlers.compose();
			handled = true;
		} else if (key === '/') {
			handlers.search();
			handled = true;
		} else if (key === '?') {
			handlers.help();
			handled = true;
		}
		if (handled) event.preventDefault();
	}
	window.addEventListener('keydown', onKeydown);
	return () => window.removeEventListener('keydown', onKeydown);
}
