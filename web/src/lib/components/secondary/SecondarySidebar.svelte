<script lang="ts">
	import { appVersion } from '$lib/appVersion';
	import { appHref } from '$lib/routing';
	import { goto } from '$app/navigation';
	import type {
		SecondaryTabsPresenterState,
		UiTimelineTabItem,
	} from '@flare/web-presenters/secondaryTabs.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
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

	let searchQuery = $state('');
	const secondaryItems = $derived(
		secondaryTabs.items.type === 'Success' ? secondaryTabs.items.data : []
	);

	function submitSearch(): void {
		const next = searchQuery.trim();
		const params = new URLSearchParams();
		if (next) params.set('q', next);
		const queryString = params.toString();
		void goto(appHref(queryString ? `/search?${queryString}` : '/search'));
	}
</script>

<aside class="secondary-sidebar border-l border-kagari-line bg-base-300" aria-label={m.secondarySidebarAriaLabel()}>
	<div class="secondary-scroll flex flex-col gap-4 pb-4 pl-4 pr-3">
		<form
			class="secondary-search"
			role="search"
			onsubmit={(event) => {
				event.preventDefault();
				submitSearch();
			}}
		>
			<label class="input input-bordered input-sm rounded-box">
				<FaIcon name="Search" size={14} />
				<input
					bind:value={searchQuery}
					type="search"
					placeholder={m.discoverSearchPlaceholder()}
					aria-label={m.discoverSearchPlaceholder()}
				/>
			</label>
		</form>

		<div class="card bg-base-100 shadow-sm">
			<div class="card-body px-2 pb-2 pt-4">
				{#if secondaryTabs.items.type === 'Loading'}
					<div class="secondary-loading p-2">
						<div class="skeleton h-8 w-32"></div>
						<div class="skeleton h-10 w-full"></div>
						<div class="skeleton h-10 w-full"></div>
					</div>
				{:else if secondaryTabs.items.type === 'Success'}
					{#if secondaryItems.length === 0}
						<a class="btn btn-primary btn-sm w-full" href={appHref('/login')}>
							<FaIcon name="Follow" size={16} />
							<span>{m.loginButton()}</span>
						</a>
					{:else}
						{#each secondaryItems as item (item.__webPresenterRef)}
							<div class="collapse collapse-arrow secondary-account">
								<input type="checkbox" aria-label={m.secondaryToggleAccountShortcuts()} />
								<div class="collapse-title secondary-account-title">
									{#if item.user.type === 'Success'}
										<UserDisplay user={item.user.data} variant="sidebar" clickable={false} />
									{:else}
										<div class="secondary-user">
											<div class="avatar placeholder">
												<div class="h-8 w-8 rounded-full bg-base-300"></div>
											</div>
											<div class="secondary-user-copy">
												<span>{m.settingsAccountsTitle()}</span>
											</div>
										</div>
									{/if}
								</div>

								<div class="collapse-content secondary-account-content">
									<AccountShortcutMenu
										tabs={item.tabs}
										{selectedTimelineKey}
										{onTimelineSelected}
									/>
								</div>
							</div>
						{/each}
					{/if}
				{/if}
			</div>
		</div>

		<footer class="secondary-footer">
			{#if appVersion}
				<p>{m.secondaryFooterVersion({ version: appVersion })}</p>
			{/if}
		</footer>
	</div>
</aside>

<style>
	.secondary-sidebar {
		position: sticky;
		top: 0;
		width: min(var(--app-secondary-width, 24rem), 100%);
		height: 100vh;
		min-width: 0;
		align-self: start;
		justify-self: start;
	}

	.secondary-scroll {
		height: 100%;
		overflow: auto;
	}

	.secondary-search {
		display: flex;
		min-height: 3.5rem;
		min-width: 0;
		align-items: center;
	}

	.secondary-search label {
		display: flex;
		width: 100%;
		align-items: center;
		gap: 0.5rem;
		background: var(--color-base-100);
	}

	.secondary-search input {
		min-width: 0;
	}

	.secondary-footer {
		display: grid;
		gap: 0.6rem;
		padding: 0.25rem 0.25rem 0.5rem;
		color: color-mix(in oklab, var(--color-base-content) 56%, transparent);
		font-size: 0.74rem;
		line-height: 1.25;
	}

	.secondary-footer p {
		margin: 0;
		font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
		color: color-mix(in oklab, var(--color-base-content) 44%, transparent);
	}

	.secondary-loading {
		display: grid;
		gap: 0.75rem;
	}

	.secondary-account {
		border-radius: 0;
		margin: 0;
	}

	.secondary-account-title {
		min-height: 0;
		padding: 0.25rem 0.5rem;
	}

	.secondary-account-title :global(.user-display.sidebar) {
		padding: 0;
	}

	.secondary-account-content {
		padding-inline: 0.75rem;
		padding-bottom: 0.75rem;
	}

	.secondary-user {
		display: flex;
		min-width: 0;
		align-items: center;
		gap: 0.625rem;
	}

	.secondary-user-copy {
		display: grid;
		min-width: 0;
		gap: 0.05rem;
	}

	.secondary-user-copy span {
		overflow: hidden;
		font-size: 0.875rem;
		font-weight: 600;
		line-height: 1.2;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	@media (max-width: 760px) {
		.secondary-sidebar {
			display: none;
		}
	}
</style>
