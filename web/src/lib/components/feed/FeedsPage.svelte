<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { parseAccountType } from '$lib/routeKeys';
	import { createKagariFeedsPresenterController } from '@flare/web-presenters/kagariFeeds.svelte';
	import FeedRow from './FeedRow.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const feeds = useReactiveRetainedPresenter(
		() => `feeds:${routeAccountKey}`,
		() => createKagariFeedsPresenterController(parseAccountType(routeAccountKey))
	);
	const myFeeds = $derived(feeds.myFeeds);
	const popularFeeds = $derived(feeds.popularFeeds);
	const myIndexes = $derived(
		myFeeds.type === 'Success' ? Array.from({ length: myFeeds.itemCount }, (_, index) => index) : []
	);
	const popularIndexes = $derived(
		popularFeeds.type === 'Success' ? Array.from({ length: popularFeeds.itemCount }, (_, index) => index) : []
	);

	let query = $state('');

	function feedHref(id: string): string {
		return appHref(`/${encodeURIComponent(routeAccountKey)}/feeds/${encodeURIComponent(id)}`);
	}

	function submitSearch(event: SubmitEvent) {
		event.preventDefault();
		feeds.search(query.trim());
	}
</script>

<svelte:head>
	<title>{m.kagariFeedsTitle()} | kagari</title>
</svelte:head>

<div class="feeds-page bg-base-200">
	<AppTopBar title={m.kagariFeedsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="feeds-content">
		<section class="feeds-section">
			<h2 class="feeds-heading">{m.kagariFeedsMine()}</h2>
			{#if myFeeds.type === 'Loading'}
				<div class="feeds-state"><span class="loading loading-spinner loading-md"></span></div>
			{:else if myFeeds.type === 'Error'}
				<div class="feeds-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={myFeeds.message} />
						<button class="btn btn-sm" type="button" onclick={() => myFeeds.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{:else if myFeeds.type === 'Empty'}
				<div class="feeds-state"><span>{m.kagariFeedsMineEmpty()}</span></div>
			{:else}
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each myIndexes as index (index)}
						{@const feed = myFeeds.peek(index)}
						<li class="list-row feeds-row" use:loadWhenVisible={{ state: myFeeds, index }}>
							{#if feed}
								<FeedRow {feed} href={feedHref(feed.id)} />
							{:else}
								<div class="skeleton feeds-placeholder"></div>
							{/if}
						</li>
					{/each}
				</ul>
			{/if}
		</section>

		<section class="feeds-section">
			<h2 class="feeds-heading">{m.kagariFeedsDiscover()}</h2>
			<form class="feeds-search" onsubmit={submitSearch}>
				<input
					class="input w-full"
					type="search"
					placeholder={m.kagariFeedsSearch()}
					aria-label={m.kagariFeedsSearch()}
					bind:value={query}
				/>
			</form>
			{#if popularFeeds.type === 'Loading'}
				<div class="feeds-state"><span class="loading loading-spinner loading-md"></span></div>
			{:else if popularFeeds.type === 'Error'}
				<div class="feeds-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={popularFeeds.message} />
						<button class="btn btn-sm" type="button" onclick={() => popularFeeds.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{:else if popularFeeds.type === 'Empty'}
				<div class="feeds-state"><span>{m.kagariFeedsDiscoverEmpty()}</span></div>
			{:else}
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each popularIndexes as index (index)}
						{@const candidate = popularFeeds.peek(index)}
						<li class="list-row feeds-row" use:loadWhenVisible={{ state: popularFeeds, index }}>
							{#if candidate}
								<FeedRow feed={candidate.feed} href={feedHref(candidate.feed.id)}>
									{#if candidate.subscribed}
										<button class="btn btn-sm" type="button" onclick={() => feeds.unsubscribe(candidate.feed.id)}>
											{m.kagariFeedUnsubscribe()}
										</button>
									{:else}
										<button
											class="btn btn-sm btn-primary"
											type="button"
											onclick={() => feeds.subscribe(candidate.feed.id)}
										>
											{m.kagariFeedSubscribe()}
										</button>
									{/if}
								</FeedRow>
							{:else}
								<div class="skeleton feeds-placeholder"></div>
							{/if}
						</li>
					{/each}
				</ul>
				{#if popularFeeds.appendState.type === 'Loading'}
					<div class="feeds-state"><span class="loading loading-spinner loading-sm"></span></div>
				{:else if popularFeeds.appendState.type === 'Error'}
					<div class="feeds-state">
						<div class="alert alert-error">
							<KagariErrorText text={m.kagariLoadFailed()} detail={popularFeeds.appendState.message} />
							<button class="btn btn-sm" type="button" onclick={() => popularFeeds.retry()}>{m.actionRetry()}</button>
						</div>
					</div>
				{/if}
			{/if}
		</section>
	</div>
</div>

<style>
	.feeds-page {
		min-height: 100vh;
	}

	.feeds-content {
		display: grid;
		gap: 1.5rem;
		padding: 1rem;
	}

	.feeds-section {
		display: grid;
		gap: 0.75rem;
	}

	.feeds-heading {
		font-weight: 700;
	}

	.feeds-row {
		display: block;
		padding: 0;
	}

	.feeds-placeholder {
		height: 2.75rem;
		margin: 0.75rem 1rem;
	}

	.feeds-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
