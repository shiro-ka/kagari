import { createContext } from 'svelte';
import type {
	ClickEvent as DeepLinkClickEvent,
	WebDeepLinkPresenterState,
} from '@flare/web-presenters/deepLink.svelte';
import type { ClickEvent, UiPoll } from '@flare/web-presenters/timeline.svelte';

export type DeepLinkContext = {
	state: WebDeepLinkPresenterState;
	handle: (url: string) => void;
	openRoute: (route: string) => void;
	openLink: (url: string) => void;
	performClickEvent: (clickEvent: ClickEvent) => void;
	canPerformClickEvent: (clickEvent: unknown) => clickEvent is ClickEvent;
	canHandle: (clickEvent: unknown) => boolean;
	supportedMenu: <T extends MenuNode>(actions: T[]) => T[];
	vote: (poll: UiPoll, selectedOptions: number[]) => void;
};

type MenuNode = { type: 'Divider' } | { type: 'Group'; actions: MenuNode[] } | { type: 'Item'; clickEvent: unknown };

export const [useDeepLink, provideDeepLink] = createContext<DeepLinkContext>();

const SUPPORTED_URL_CACHE_LIMIT = 4096;

export function createDeepLinkContext(
	state: WebDeepLinkPresenterState,
	openRoute: (route: string) => void,
	openLink: (url: string) => void
): DeepLinkContext {
	return {
		state,
		handle: (url: string) => {
			state.handle(url);
		},
		openRoute,
		openLink,
		performClickEvent: (clickEvent: ClickEvent) => {
			if (!canPerform(clickEvent)) return;
			state.performClickEvent(clickEvent as unknown as DeepLinkClickEvent);
		},
		canPerformClickEvent: canPerform,
		canHandle,
		supportedMenu: <T extends MenuNode>(actions: T[]) => supportedMenu(actions, canHandle),
		vote: (poll: UiPoll, selectedOptions: number[]) => {
			state.vote(poll as unknown as Parameters<WebDeepLinkPresenterState['vote']>[0], selectedOptions);
		},
	};

	const supportedUrls = new Map<string, boolean>();

	function supported(clickEvent: Extract<ClickEvent, { type: 'Deeplink' }>): boolean {
		const url = clickEvent.url;
		const cached = supportedUrls.get(url);
		if (cached !== undefined) return cached;
		const result = state.canHandle(clickEvent as unknown as DeepLinkClickEvent);
		if (supportedUrls.size >= SUPPORTED_URL_CACHE_LIMIT) supportedUrls.clear();
		supportedUrls.set(url, result);
		return result;
	}

	function canPerform(clickEvent: unknown): clickEvent is ClickEvent {
		return canPerformClickEvent(clickEvent) && supported(clickEvent);
	}

	function canHandle(clickEvent: unknown): boolean {
		if (!canPerformClickEvent(clickEvent)) return true;
		return supported(clickEvent);
	}
}

function supportedMenu<T extends MenuNode>(actions: T[], canHandle: (clickEvent: unknown) => boolean): T[] {
	const kept: T[] = [];
	for (const action of actions) {
		if (action.type === 'Item') {
			if (canHandle(action.clickEvent)) kept.push(action);
		} else if (action.type === 'Group') {
			const children = supportedMenu(action.actions, canHandle);
			if (children.some((child) => child.type !== 'Divider')) kept.push({ ...action, actions: children });
		} else if (kept.length > 0 && kept.at(-1)?.type !== 'Divider') {
			kept.push(action);
		}
	}
	while (kept.at(-1)?.type === 'Divider') kept.pop();
	return kept;
}

function canPerformClickEvent(clickEvent: unknown): clickEvent is Extract<ClickEvent, { type: 'Deeplink' }> {
	if (clickEvent === null || typeof clickEvent !== 'object') return false;

	const type = (clickEvent as { type?: unknown }).type;
	return type === 'Deeplink';
}
