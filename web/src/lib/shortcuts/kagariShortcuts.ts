import { m } from '$lib/paraglide/messages.js';
import { comboFromEvent } from '$lib/shortcuts/keys';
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
	return document.querySelector('dialog[open], .modal-open, [popover]:not([popover="manual"]):popover-open') !== null;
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

export type KagariShortcutCommand = {
	id: string;
	label: () => string;
	keys: readonly string[];
	numbered?: boolean;
	run: (index: number, handlers: KagariShortcutHandlers) => boolean;
};

const NUMBERS = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];

function moveColumn(step: number): boolean {
	const all = columns();
	return all.length > 1 && focusColumn(currentColumnIndex(all) + step);
}

function call(action: () => void): boolean {
	action();
	return true;
}

export const kagariShortcutCommands: readonly KagariShortcutCommand[] = [
	{ id: 'post.next', label: () => m.kagariShortcutNextPost(), keys: ['j', 'ArrowDown'], run: () => moveRow(1) },
	{ id: 'post.prev', label: () => m.kagariShortcutPrevPost(), keys: ['k', 'ArrowUp'], run: () => moveRow(-1) },
	{ id: 'column.next', label: () => m.kagariShortcutNextColumn(), keys: ['ArrowRight'], run: () => moveColumn(1) },
	{ id: 'column.prev', label: () => m.kagariShortcutPrevColumn(), keys: ['ArrowLeft'], run: () => moveColumn(-1) },
	{ id: 'column.jump', label: () => m.kagariShortcutJumpColumn(), keys: NUMBERS, numbered: true, run: (index) => focusColumn(index) },
	{ id: 'post.open', label: () => m.kagariShortcutOpen(), keys: ['o'], run: () => openPost() },
	{ id: 'post.like', label: () => m.kagariShortcutLike(), keys: ['l'], run: () => postAction(ACTIONS.l) },
	{ id: 'post.repost', label: () => m.kagariShortcutRepost(), keys: ['r'], run: () => postAction(ACTIONS.r) },
	{ id: 'post.quote', label: () => m.kagariShortcutQuote(), keys: ['q'], run: () => postAction(ACTIONS.q) },
	{ id: 'post.reply', label: () => m.kagariShortcutReply(), keys: ['c'], run: () => postAction(ACTIONS.c) },
	{ id: 'post.bookmark', label: () => m.kagariShortcutBookmark(), keys: ['b'], run: () => postAction(ACTIONS.b) },
	{ id: 'compose', label: () => m.kagariShortcutCompose(), keys: ['n'], run: (_, handlers) => call(handlers.compose) },
	{ id: 'search', label: () => m.kagariShortcutSearch(), keys: ['/'], run: (_, handlers) => call(handlers.search) },
	{ id: 'deck.menu', label: () => m.kagariShortcutDeckMenu(), keys: ['d'], run: () => openDeckMenu() },
	{
		id: 'deck.switch',
		label: () => m.kagariShortcutSwitchDeck(),
		keys: NUMBERS.map((key) => `shift+${key}`),
		numbered: true,
		run: (index) => switchDeck(index),
	},
	{ id: 'help', label: () => m.kagariShortcutHelp(), keys: ['?'], run: (_, handlers) => call(handlers.help) },
];

export function kagariShortcutConflict(combo: string, exceptId: string): KagariShortcutCommand | null {
	return (
		kagariShortcutCommands.find(
			(command) => command.id !== exceptId && shortcutSettings.keysFor(command.id, command.keys).includes(combo),
		) ?? null
	);
}

export function installKagariShortcuts(handlers: KagariShortcutHandlers): () => void {
	function onKeydown(event: KeyboardEvent): void {
		if (event.defaultPrevented || !shortcutSettings.enabled) return;
		if (typing(event.target) || blocked()) return;
		const combo = comboFromEvent(event);
		if (!combo) return;
		for (const command of kagariShortcutCommands) {
			const index = shortcutSettings.keysFor(command.id, command.keys).indexOf(combo);
			if (index < 0) continue;
			if (command.run(index, handlers)) event.preventDefault();
			return;
		}
	}
	window.addEventListener('keydown', onKeydown);
	return () => window.removeEventListener('keydown', onKeydown);
}
