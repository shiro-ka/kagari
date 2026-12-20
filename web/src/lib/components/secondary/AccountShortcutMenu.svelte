<script lang="ts">
	import { appHref, appUrl } from '$lib/routing';
	import { page } from '$app/state';
	import type {
		SecondaryTabsPresenterTab,
		UiTimelineTabItem,
	} from '@flare/web-presenters/secondaryTabs.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { localizedUiString } from '$lib/i18n/uiStrings';

	let {
		tabs,
		selectedTimelineKey = null,
		onTimelineSelected,
		onPicked,
	}: {
		tabs: SecondaryTabsPresenterTab[];
		selectedTimelineKey?: string | null;
		onTimelineSelected: (tab: UiTimelineTabItem) => void;
		onPicked?: () => void;
	} = $props();

	function tabKey(tab: SecondaryTabsPresenterTab): string {
		if (tab.timelineTabItem) return `timeline:${tab.timelineTabItem.key}`;
		return tab.href ? `route:${tab.href}` : `route:${tab.title}:${tab.icon}`;
	}

	function isHrefActive(href: string): boolean {
		const pathname = appUrl(page.url).pathname;
		return pathname === href || pathname.startsWith(`${href}/`);
	}
</script>

<ul class="menu menu-sm account-shortcut-menu gap-1 p-0">
	{#each tabs as tab (tabKey(tab))}
		<li>
			{#if tab.timelineTabItem}
				<button
					class="justify-start"
					type="button"
					class:menu-active={selectedTimelineKey === tab.timelineTabItem.key}
					onclick={() => {
						if (tab.timelineTabItem) {
							onTimelineSelected(tab.timelineTabItem);
							onPicked?.();
						}
					}}
				>
					<FaIcon name={tab.icon} size={16} />
					<span>{localizedUiString(tab.title)}</span>
				</button>
			{:else if tab.href}
				<a
					class="justify-start"
					class:menu-active={isHrefActive(tab.href)}
					href={appHref(tab.href)}
					aria-current={isHrefActive(tab.href) ? 'page' : undefined}
					onclick={() => onPicked?.()}
				>
					<FaIcon name={tab.icon} size={16} />
					<span>{localizedUiString(tab.title)}</span>
				</a>
			{/if}
		</li>
	{/each}
</ul>

<style>
	.account-shortcut-menu,
	.account-shortcut-menu li,
	.account-shortcut-menu li > a,
	.account-shortcut-menu li > button {
		box-sizing: border-box;
		width: 100%;
		max-width: none;
	}
</style>
