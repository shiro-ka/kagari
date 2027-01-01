<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { appHref, appUrl } from '$lib/routing';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { untrack } from 'svelte';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import TimelineList from '$lib/components/UiTimeline/TimelineList.svelte';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { kagariSearchKindLabel } from '$lib/search/searchKind';
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { createKagariSearchTabsPresenterController } from '@flare/web-presenters/kagariSearchTabs.svelte';
	import type {
		PagingState as TimelinePagingState,
		UiProfile as TimelineUiProfile,
		UiTimelineV2,
	} from '@flare/web-presenters/timeline.svelte';

	const requestedAccount = $derived(appUrl(page.url).searchParams.get('account'));
	const searchQuerySegment = $derived(appUrl(page.url).searchParams.get('q') ?? '');
	const search = useReactiveRetainedPresenter(
		() => `search:tabs:${requestedAccount ?? ''}`,
		() =>
			createKagariSearchTabsPresenterController(
				requestedAccount && requestedAccount !== 'guest' && !requestedAccount.startsWith('guest@')
					? parseMicroBlogKey(requestedAccount)
					: null,
				searchQuerySegment
			),
		{ ttlMs: 0 }
	);

	let query = $state(appUrl(page.url).searchParams.get('q') ?? '');
	const hasQuery = $derived(searchQuerySegment.trim().length > 0);
	const deepLink = useDeepLink();
	const kagariSingleHashtag = $derived(/^[#＃][^\s#＃]+$/u.test(searchQuerySegment.trim()) ? searchQuerySegment.trim() : null);
	const selectedTab = $derived(search.tabs[search.selectedIndex] ?? null);
	const showsUsers = $derived(selectedTab?.kind === 'Users');
	const refreshing = $derived(
		(search.users.type === 'Success' && search.users.isRefreshing) ||
			(search.status.type === 'Success' && search.status.isRefreshing)
	);

	$effect(() => {
		const next = searchQuerySegment;
		untrack(() => {
			query = next;
			search.search(next);
		});
	});

	function submitSearch(): void {
		const next = query.trim();
		query = next;
		const params = new URLSearchParams();
		if (requestedAccount) params.set('account', requestedAccount);
		if (next) params.set('q', next);
		const queryString = params.toString();
		void goto(appHref(queryString ? `/search?${queryString}` : '/search'), {
			reset: false,
			replace: true,
		});
	}

	function kagariPostWithTag(tag: string): void {
		const params = new URLSearchParams();
		params.set('text', `${tag} `);
		deepLink.openRoute(`/compose?${params.toString()}`);
	}

	function selectTab(index: number): void {
		if (index === search.selectedIndex) return;
		search.select(index);
		window.scrollTo({ top: 0 });
	}

	function userIndexes(): number[] {
		const state = search.users;
		if (state.type !== 'Success') return [];
		return Array.from({ length: state.itemCount }, (_, index) => index);
	}
</script>

<div class="search-page">
	<AppTopBar>
		{#snippet start()}
			<AppBackButton iconSize={14} />
			<form class="search-shell" role="search" onsubmit={(event) => { event.preventDefault(); submitSearch(); }}>
				<label class="input input-bordered input-sm search-input rounded-box">
					<FaIcon name="Search" size={14} />
					<input
						bind:value={query}
						type="search"
						placeholder={m.discoverSearchPlaceholder()}
						aria-label={m.discoverSearchPlaceholder()}
					/>
				</label>
			</form>
		{/snippet}

		{#snippet bottom()}
			<div class="search-tab-bar">
				<div class="search-tabs" role="tablist" aria-label={m.kagariSearchTabsTitle()}>
					{#each search.tabs as tab, index (tab.key)}
						<button
							class="search-tab"
							class:active={index === search.selectedIndex}
							type="button"
							role="tab"
							aria-selected={index === search.selectedIndex}
							onclick={() => selectTab(index)}
						>
							{#if tab.mixed}
								<FaIcon name="Rss" size={13} />
								<span>{m.kagariSearchMixedTab()}</span>
							{:else}
								<img class="search-tab-avatar" src={tab.profile?.avatar?.url} alt={tab.profile?.handle.display ?? ''} />
								<span>{tab.kind ? kagariSearchKindLabel(tab.kind) : ''}</span>
							{/if}
						</button>
					{/each}
				</div>
				<a
					class="btn btn-ghost btn-square btn-sm rounded-box"
					href={appHref('/search/tabs')}
					aria-label={m.kagariSearchTabsEdit()}
					title={m.kagariSearchTabsEdit()}
				>
					<FaIcon name="Edit" size={13} />
				</a>
			</div>
			{#if refreshing}
				<progress class="progress progress-primary block h-0.5 w-full"></progress>
			{/if}
		{/snippet}
	</AppTopBar>

	<section class="search-content">
		{#if search.tabs.length === 0}
			<p class="py-8 text-center text-base-content/60">{m.kagariSearchTabsEmpty()}</p>
		{:else if hasQuery}
			{#if kagariSingleHashtag}
				<button class="btn btn-sm btn-soft btn-primary rounded-box kagari-post-with-tag" type="button" onclick={() => kagariPostWithTag(kagariSingleHashtag)}>
					<FaIcon name="Edit" size={13} />
					<span>{m.kagariPostWithTag({ tag: kagariSingleHashtag })}</span>
				</button>
			{/if}
			{#if search.hasNoResults}
				<p class="py-8 text-center text-base-content/60">{m.searchNoResults()}</p>
			{/if}
			{#if showsUsers}
				<div class="user-list">
					{#if search.users.type === 'Loading'}
						{#each Array.from({ length: 6 }) as _, index (index)}
							<div class="user-card card rounded-box border border-kagari-line bg-base-100">
								{@render UserSkeleton()}
							</div>
						{/each}
					{:else if search.users.type === 'Error'}
						<div class="alert alert-error rounded-box">
							<KagariErrorText text={m.kagariLoadFailed()} detail={search.users.message} />
						</div>
					{:else}
						{#each userIndexes() as index (index)}
							{@const user = search.users.type === 'Success' ? search.users.peek(index) : null}
							<div class="user-card card rounded-box border border-kagari-line bg-base-100" use:loadWhenVisible={{ state: search.users, index }}>
								{#if user}
									<UserDisplay user={user as unknown as TimelineUiProfile} variant="compact" />
								{:else}
									{@render UserSkeleton()}
								{/if}
							</div>
						{/each}
					{/if}
				</div>
			{:else}
				<TimelineList listState={search.status as unknown as TimelinePagingState<UiTimelineV2>} />
			{/if}
		{/if}
	</section>
</div>

{#snippet UserSkeleton()}
	<div class="user-skeleton">
		<div class="skeleton h-11 w-11 rounded-full"></div>
		<div class="grid min-w-0 flex-1 gap-2">
			<div class="skeleton h-4 w-32"></div>
			<div class="skeleton h-3 w-24"></div>
		</div>
	</div>
{/snippet}

<style>
	.search-page {
		display: grid;
		min-height: 100vh;
		min-width: 0;
		grid-template-rows: auto minmax(0, 1fr);
		background: var(--color-base-200);
	}

	.search-shell {
		display: flex;
		width: 100%;
		min-width: 0;
		align-items: center;
		gap: 0.4rem;
	}

	.search-input {
		flex: 1 1 auto;
		min-width: 0;
	}

	.search-input input {
		min-width: 0;
	}

	.search-tab-bar {
		display: flex;
		min-width: 0;
		align-items: center;
		gap: 0.25rem;
		padding: 0 0.5rem 0.35rem 0.75rem;
	}

	.search-tabs {
		display: flex;
		flex: 1 1 auto;
		min-width: 0;
		gap: 0.25rem;
		overflow-x: auto;
		scrollbar-width: none;
	}

	.search-tabs::-webkit-scrollbar {
		display: none;
	}

	.search-tab {
		display: inline-flex;
		flex: 0 0 auto;
		align-items: center;
		gap: 0.4rem;
		min-height: 2rem;
		padding: 0.25rem 0.75rem 0.25rem 0.4rem;
		border: 0;
		border-radius: 999px;
		background: transparent;
		color: color-mix(in oklab, var(--color-base-content) 70%, transparent);
		cursor: pointer;
		font-size: 0.85rem;
		font-weight: 650;
		white-space: nowrap;
	}

	.search-tab:hover {
		background: var(--color-base-200);
	}

	.search-tab.active {
		background: var(--color-primary);
		color: var(--color-primary-content);
	}

	.search-tab-avatar {
		width: 1.4rem;
		height: 1.4rem;
		flex: 0 0 auto;
		border-radius: 999px;
		object-fit: cover;
		background: var(--color-base-300);
	}

	.search-content {
		display: grid;
		align-content: start;
		min-width: 0;
		gap: 0.75rem;
		padding: 0.75rem;
	}

	.kagari-post-with-tag {
		justify-self: start;
	}

	.user-list {
		display: grid;
		grid-template-columns: repeat(auto-fill, minmax(16rem, 1fr));
		gap: 0.5rem;
	}

	.user-card {
		min-width: 0;
		overflow: hidden;
	}

	.user-skeleton {
		display: flex;
		align-items: center;
		gap: 0.6rem;
		min-height: 3.75rem;
		padding: 0.6rem 0.75rem;
	}

	:global(.search-page .timeline-list.card-mode),
	:global(.search-page .card-mode .timeline-list-body),
	:global(.search-page .timeline-loading-placeholder-list.card-mode),
	:global(.search-page .card-mode .timeline-placeholder-body) {
		background: transparent;
	}

	:global(.search-page .card-mode .timeline-list-body),
	:global(.search-page .card-mode .timeline-placeholder-body) {
		padding: 0;
	}
</style>
