import { m } from '$lib/paraglide/messages.js';
import { comboFromEvent } from '$lib/shortcuts/keys';
import { shortcutSettings } from '$lib/shortcuts/shortcutSettings.svelte';

export type KagariShortcutHandlers = {
	compose: () => unknown;
	search: () => unknown;
	help: () => void;
};

export const KAGARI_DECK_SWITCH_EVENT = 'kagari-deck-switch';

const ACTIONS: Record<string, string[]> = {
	l: ['Like', 'Unlike', 'Heart', 'React', 'UnReact', 'Favourite', 'UnFavourite'],
	r: ['Retweet', 'Unretweet'],
	q: ['Quote'],
	c: ['Reply', 'Comment'],
	b: ['Bookmark', 'Unbookmark'],
};

const REPEATABLE = new Set(['post.next', 'post.prev', 'column.next', 'column.prev']);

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
	return row.querySelector<HTMLElement>('.timeline-post, .timeline-feed');
}

function rows(column: HTMLElement): HTMLElement[] {
	const list = Array.from(column.querySelectorAll<HTMLElement>('.timeline-row')).filter((row) => mainPost(row) !== null);
	return column.querySelector('.timeline-list-body.newest-at-bottom') ? list.reverse() : list;
}

let selected: { row: HTMLElement; key: string } | null = null;

const selectedObserver = typeof MutationObserver === 'undefined' ? null : new MutationObserver(() => followSelected());

function select(row: HTMLElement | null): void {
	const key = row?.dataset.kagariItem;
	selected = row && key ? { row, key } : null;
	selectedObserver?.disconnect();
	if (selected) selectedObserver?.observe(selected.row, { attributes: true, attributeFilter: ['data-kagari-item'] });
}

function followSelected(): void {
	if (!selected || selected.row.dataset.kagariItem === selected.key) return;
	const { row, key } = selected;
	const active = document.activeElement;
	select(null);
	if (!(active instanceof HTMLElement) || !row.contains(active)) return;
	const moved = Array.from(row.closest('.timeline-list')?.querySelectorAll<HTMLElement>('.timeline-row') ?? []).find(
		(candidate) => candidate.dataset.kagariItem === key,
	);
	if (!focusPost(moved ?? null)) active.blur();
}

function onFocusIn(event: FocusEvent): void {
	const target = event.target;
	select(target instanceof HTMLElement ? target.closest<HTMLElement>('.timeline-row') : null);
}

function currentRow(): HTMLElement | null {
	followSelected();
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
	const scroller = column.querySelector('.deck-column-body');
	const header = document.querySelector(`${LIVE_STAGE} .app-top-bar-header`);
	const top = scroller
		? scroller.getBoundingClientRect().top
		: Math.max(column.getBoundingClientRect().top, header?.getBoundingClientRect().bottom ?? 0, 0);
	return list.find((row) => row.getBoundingClientRect().bottom > top + 1) ?? list[0] ?? null;
}

function focusPost(row: HTMLElement | null): HTMLElement | null {
	const post = row ? mainPost(row) : null;
	if (!post) return null;
	if (!post.hasAttribute('tabindex')) post.tabIndex = -1;
	post.focus({ preventScroll: true });
	select(row);
	return post;
}

function focusRow(row: HTMLElement | null): boolean {
	const post = focusPost(row);
	post?.scrollIntoView({ block: 'nearest' });
	return post !== null;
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
	const buttons = Array.from(post.querySelectorAll<HTMLElement>('[data-kagari-action]')).filter(
		(element) => element.closest('.timeline-post') === post,
	);
	const button = icons
		.map((icon) => buttons.find((element) => element.dataset.kagariAction === icon))
		.find((element) => element !== undefined);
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
	for (let index = currentColumnIndex(all) + step; index >= 0 && index < all.length; index += step) {
		if (focusColumn(index)) return true;
	}
	return false;
}

function call(action: () => unknown): boolean {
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
			if (event.repeat && !REPEATABLE.has(command.id)) {
				event.preventDefault();
				return;
			}
			if (command.run(index, handlers)) event.preventDefault();
			return;
		}
	}
	window.addEventListener('keydown', onKeydown);
	document.addEventListener('focusin', onFocusIn);
	return () => {
		window.removeEventListener('keydown', onKeydown);
		document.removeEventListener('focusin', onFocusIn);
		select(null);
	};
}
