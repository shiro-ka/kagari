<script lang="ts">
	import { appHref, appUrl } from '$lib/routing';
	import { page } from '$app/state';
	import type {
		SecondaryTabsPresenterItem,
		SecondaryTabsPresenterState,
		UiTimelineTabItem,
	} from '@flare/web-presenters/secondaryTabs.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { initials } from '$lib/components/UiTimeline/post/postUtils';
	import AccountShortcutMenu from './AccountShortcutMenu.svelte';

	let {
		secondaryTabs,
		selectedTimelineKey = null,
		onTimelineSelected,
	}: {
		secondaryTabs: SecondaryTabsPresenterState;
		selectedTimelineKey?: string | null;
		onTimelineSelected: (tab: UiTimelineTabItem) => void;
	} = $props();

	const items = $derived(secondaryTabs.items.type === 'Success' ? secondaryTabs.items.data : []);
	let openItem = $state<SecondaryTabsPresenterItem | null>(null);
	let menuElement = $state<HTMLDivElement | null>(null);
	let anchorElement: HTMLElement | null = null;
	let openAtPress = false;

	const links = [
		{ href: '/subscriptions', icon: 'Rss', title: () => m.settingsRssManagementTitle() },
		{ href: '/drafts', icon: 'FileLines', title: () => m.draftBoxTitle() },
		{ href: '/history', icon: 'ClockRotateLeft', title: () => m.settingsLocalHistoryTitle() },
		{ href: '/settings', icon: 'Settings', title: () => m.settingsTitle() },
	] as const;

	function isHrefActive(href: string): boolean {
		const pathname = appUrl(page.url).pathname;
		return pathname === href || pathname.startsWith(`${href}/`);
	}

	function userName(item: SecondaryTabsPresenterItem): string {
		return item.user.type === 'Success'
			? item.user.data.name.innerText || item.user.data.handle.display
			: m.settingsAccountsTitle();
	}

	function placeMenu(): void {
		if (!menuElement || !anchorElement) return;
		const anchor = anchorElement.getBoundingClientRect();
		const menu = menuElement.getBoundingClientRect();
		const top = Math.max(8, Math.min(anchor.bottom - menu.height, window.innerHeight - menu.height - 8));
		menuElement.style.left = `${anchor.right + 8}px`;
		menuElement.style.top = `${top}px`;
	}

	function toggleMenu(item: SecondaryTabsPresenterItem, event: MouseEvent): void {
		if (!menuElement) return;
		const wasOpen = openAtPress || (openItem === item && menuElement.matches(':popover-open'));
		openAtPress = false;
		if (wasOpen) {
			closeMenu();
			return;
		}
		anchorElement = event.currentTarget as HTMLElement;
		openItem = item;
		if (!menuElement.matches(':popover-open')) menuElement.showPopover();
		requestAnimationFrame(placeMenu);
	}

	function closeMenu(): void {
		if (menuElement?.matches(':popover-open')) menuElement.hidePopover();
	}
</script>

<div class="sidebar-footer">
	<ul class="menu menu-lg rail-menu w-full items-center gap-2 p-2">
		{#each links as link (link.href)}
			<li>
				<a
					class:active-primary={isHrefActive(link.href)}
					class="rounded-box"
					href={appHref(link.href)}
					aria-label={link.title()}
					aria-current={isHrefActive(link.href) ? 'page' : undefined}
					data-tip={link.title()}
				>
					<FaIcon name={link.icon} size={18} />
				</a>
			</li>
		{/each}
	</ul>

	{#if items.length > 0}
		<div class="sidebar-accounts">
			{#each items as item (item.__webPresenterRef)}
				<button
					class:account-open={openItem === item}
					class="sidebar-account"
					type="button"
					aria-label={userName(item)}
					aria-haspopup="menu"
					data-tip={userName(item)}
					onpointerdown={() => (openAtPress = openItem === item)}
					onclick={(event) => toggleMenu(item, event)}
				>
					{#if item.user.type === 'Success' && item.user.data.avatar?.url}
						<img src={item.user.data.avatar.url} alt="" loading="lazy" />
					{:else}
						<span>{initials(item.user.type === 'Success' ? item.user.data.name.innerText : '')}</span>
					{/if}
				</button>
			{/each}
		</div>
	{/if}
</div>

<div
	class="sidebar-account-menu rounded-box border border-kagari-line bg-base-100 shadow"
	popover="auto"
	bind:this={menuElement}
	ontoggle={(event) => {
		if ((event as ToggleEvent).newState === 'closed') openItem = null;
	}}
>
	{#if openItem}
		<p class="sidebar-account-menu-title">{userName(openItem)}</p>
		<AccountShortcutMenu
			tabs={openItem.tabs}
			{selectedTimelineKey}
			{onTimelineSelected}
			onPicked={closeMenu}
		/>
	{/if}
</div>

<style>
	.sidebar-footer {
		display: flex;
		width: 100%;
		margin-top: auto;
		flex-direction: column;
		align-items: center;
		padding-bottom: 0.75rem;
	}

	.sidebar-accounts {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 0.5rem;
		padding-top: 0.25rem;
	}

	.sidebar-account {
		display: grid;
		width: 2.5rem;
		height: 2.5rem;
		place-items: center;
		overflow: visible;
		border: 2px solid transparent;
		border-radius: 999px;
		background: var(--color-base-200);
		padding: 0;
		cursor: pointer;
		color: var(--color-base-content);
		font-weight: 700;
	}

	.sidebar-account.account-open {
		border-color: var(--color-primary);
	}

	.sidebar-account img {
		width: 100%;
		height: 100%;
		border-radius: 999px;
		object-fit: cover;
	}

	.sidebar-account-menu {
		position: fixed;
		inset: auto;
		width: 15rem;
		max-height: calc(100vh - 1rem);
		margin: 0;
		overflow: auto;
		padding: 0.5rem;
		color: var(--color-base-content);
	}

	.sidebar-account-menu-title {
		margin: 0;
		overflow: hidden;
		padding: 0.25rem 0.5rem 0.5rem;
		font-size: 0.875rem;
		font-weight: 700;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
</style>
