import type { UiDMItem } from '@flare/web-presenters/dmList.svelte';

export function dmMessagePreview(item: UiDMItem): string {
	const content = item.content;
	switch (content.type) {
		case 'Text':
			return content.text.innerText;
		case 'Status':
			return content.status.content.original.innerText;
		default:
			return '';
	}
}
