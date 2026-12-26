<script lang="ts">
	import { deckLayout } from '$lib/deck/deckLayout.svelte';
	import { appHref } from '$lib/routing';
	import { createAccountsPresenter, type MicroBlogKey, type UiProfile } from '@flare/web-presenters/accounts.svelte';
	import type { UiTimelineTabItem } from '@flare/web-presenters/homeTimelineWithTabs.svelte';
	import type { TimelineAppearance } from '$lib/environment/environmentSettings.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import HomeTimelineTabPanel from '$lib/components/home/HomeTimelineTabPanel.svelte';
	import KagariDeckSwitcher from '$lib/components/home/KagariDeckSwitcher.svelte';
	import { tabIconName, tabImageSource } from '$lib/components/home/homeTabIcon';
	import { localizedUiText } from '$lib/i18n/uiStrings';
	import { m } from '$lib/paraglide/messages.js';

	let {
		tabs,
		appearanceFor,
		ownsTab,
	}: {
		tabs: UiTimelineTabItem[];
		appearanceFor: (tab: UiTimelineTabItem) => TimelineAppearance | null;
		ownsTab: (tab: UiTimelineTabItem, accountKey: MicroBlogKey) => boolean;
	} = $props();

	let refreshRequests = $state<Record<string, number>>({});
	let refreshing = $state<Record<string, boolean>>({});

	const accountsPresenter = createAccountsPresenter();
	const accounts = $derived(
		accountsPresenter.accounts.type === 'Success' ? accountsPresenter.accounts.data : []
	);

	function ownerProfile(tab: UiTimelineTabItem): UiProfile | null {
		if (accounts.length < 2) return null;
		const profile = accounts.find((item) => ownsTab(tab, item.account.accountKey))?.profile;
		return profile?.type === 'Success' ? profile.data : null;
	}
</script>

<div class="home-deck">
	{#each tabs as tab (tab.key)}
		{@const imageSource = tabImageSource(tab.icon)}
		{@const title = localizedUiText(tab.title)}
		{@const owner = ownerProfile(tab)}
		<section class="deck-column" aria-label={title}>
			<header class="deck-column-header">
				{#if imageSource}
					<img class="deck-column-icon" src={imageSource} alt="" loading="lazy" />
				{:else}
					<FaIcon name={tabIconName(tab)} size={15} />
				{/if}
				<h2 class="deck-column-title">{title}</h2>
				{#if owner}
					<span class="deck-column-owner" role="img" aria-label={owner.handle.display} title={owner.handle.display}>
						{#if owner.avatar}
							<img src={owner.avatar.url} alt="" />
						{/if}
					</span>
				{/if}
				<button
					class="btn btn-ghost btn-square btn-sm rounded-box"
					type="button"
					aria-label={m.timelineRefresh()}
					title={m.timelineRefresh()}
					disabled={refreshing[tab.key] ?? false}
					onclick={() => {
						refreshRequests[tab.key] = (refreshRequests[tab.key] ?? 0) + 1;
					}}
				>
					<FaIcon name="Refresh" size={15} />
				</button>
			</header>
			{#if refreshing[tab.key]}
				<progress class="progress progress-primary block h-0.5 w-full"></progress>
			{/if}
			<div class="deck-column-body">
				<HomeTimelineTabPanel
					{tab}
					home
					appearance={appearanceFor(tab)}
					refreshRequestId={refreshRequests[tab.key] ?? 0}
					autoRefresh
					onRefreshingChange={(isRefreshing) => {
						refreshing[tab.key] = isRefreshing;
					}}
				/>
			</div>
		</section>
	{/each}
	{#if !deckLayout.wide}
		<div class="deck-tools">
			<KagariDeckSwitcher />
			<a
				class="btn btn-ghost btn-square rounded-box"
				href={appHref('/tabs')}
				aria-label={m.tabSettingsTitle()}
				title={m.tabSettingsTitle()}
			>
				<FaIcon name="Sliders" size={16} />
			</a>
		</div>
	{/if}
</div>

<style>
	.home-deck {
		--deck-column-width: 360px;
		display: flex;
		height: 100%;
		min-width: 0;
		overflow-x: auto;
		overflow-y: hidden;
		overscroll-behavior-x: contain;
		background: var(--color-base-300);
		gap: 1px;
	}

	.deck-column {
		display: flex;
		flex: 0 0 var(--deck-column-width);
		width: var(--deck-column-width);
		max-width: 100%;
		min-height: 0;
		flex-direction: column;
		background: var(--color-base-100);
	}

	.deck-column-header {
		display: flex;
		min-height: 3rem;
		align-items: center;
		gap: 0.5rem;
		border-bottom: 1px solid var(--kagari-line);
		padding-inline: 0.75rem 0.375rem;
	}

	.deck-column-icon {
		width: 1rem;
		height: 1rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.deck-column-owner {
		width: 1.25rem;
		height: 1.25rem;
		flex: 0 0 auto;
		overflow: hidden;
		border-radius: 999px;
		background: var(--color-base-300);
	}

	.deck-column-owner img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.deck-column-title {
		flex: 1 1 auto;
		min-width: 0;
		overflow: hidden;
		font-size: 0.95rem;
		font-weight: 600;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.deck-column-body {
		flex: 1 1 auto;
		min-height: 0;
		overflow-y: auto;
		overscroll-behavior-y: contain;
	}

	.deck-tools {
		display: flex;
		flex: 0 0 auto;
		flex-direction: column;
		align-self: flex-start;
		gap: 0.25rem;
		margin: 0.5rem;
	}
</style>
