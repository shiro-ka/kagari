import type { IconType, UiTimelineTabItem } from '@flare/web-presenters/homeTimelineWithTabs.svelte';

export function tabIconName(tab: UiTimelineTabItem): string {
	switch (tab.icon.type) {
		case 'Material':
			return tab.icon.icon;
		case 'Mixed':
			return tab.icon.icon;
		default:
			return 'List';
	}
}

export function tabImageSource(icon: IconType): string | null {
	switch (icon.type) {
		case 'Url':
			return icon.url;
		case 'FavIcon':
			return `https://icons.duckduckgo.com/ip3/${icon.host}.ico`;
		default:
			return null;
	}
}
