<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import TimelineList from '$lib/components/UiTimeline/TimelineList.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseAccountType } from '$lib/routeKeys';
	import { createKagariFeedPresenterController } from '@flare/web-presenters/kagariFeed.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const feedUri = $derived(page.params.feedUri ?? '');
	const feed = useReactiveRetainedPresenter(
		() => `feed:${JSON.stringify([routeAccountKey, feedUri])}`,
		() => createKagariFeedPresenterController(parseAccountType(routeAccountKey), feedUri)
	);
	const info = $derived(feed.info.type === 'Success' ? feed.info.data : null);
	const subscribed = $derived(feed.subscribed.type === 'Success' ? feed.subscribed.data : null);
</script>

<svelte:head>
	<title>{info?.title || m.kagariFeedsTitle()} | kagari</title>
</svelte:head>

<div class="feed-page bg-base-200">
	<AppTopBar title={info?.title || m.kagariFeedsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	{#if info}
		<div class="feed-header bg-base-100">
			<div class="feed-header-main">
				{#if info.avatar}
					<img class="feed-header-avatar rounded-box" src={info.avatar} alt="" />
				{:else}
					<span class="feed-header-avatar feed-header-avatar-fallback rounded-box bg-base-200">
						<FaIcon name="Feeds" size={22} />
					</span>
				{/if}
				<div class="feed-header-copy">
					<span class="feed-header-title">{info.title}</span>
					{#if info.creator}
						<span class="feed-header-sub">{m.kagariFeedBy({ name: info.creator.handle.display })}</span>
					{/if}
				</div>
			</div>
			{#if info.description}
				<p class="feed-header-description">{info.description}</p>
			{/if}
			<div class="feed-header-actions">
				{#if subscribed !== null}
					{#if subscribed}
						<button class="btn btn-sm" type="button" onclick={() => feed.unsubscribe()}>
							{m.kagariFeedUnsubscribe()}
						</button>
					{:else}
						<button class="btn btn-sm btn-primary" type="button" onclick={() => feed.subscribe()}>
							{m.kagariFeedSubscribe()}
						</button>
					{/if}
				{/if}
				<button
					class="btn btn-sm btn-ghost"
					class:feed-liked={info.liked}
					type="button"
					aria-pressed={info.liked}
					aria-label={info.liked ? m.kagariFeedUnlike() : m.kagariFeedLike()}
					onclick={() => (info.liked ? feed.unfavorite() : feed.favorite())}
				>
					<FaIcon name="Heart" size={14} />
					{#if info.likedCount.humanized}
						<span>{m.kagariFeedLikes({ count: info.likedCount.humanized })}</span>
					{/if}
				</button>
			</div>
		</div>
	{:else if feed.info.type === 'Error'}
		<div class="feed-header bg-base-100">
			<p class="text-error">{m.kagariLoadFailed()}</p>
			<div class="feed-header-actions">
				<button class="btn btn-sm" type="button" onclick={() => feed.retry()}>{m.actionRetry()}</button>
			</div>
		</div>
	{/if}

	<TimelineList listState={feed.timeline} />
</div>

<style>
	.feed-page {
		min-height: 100vh;
	}

	.feed-header {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.feed-header-main {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
	}

	.feed-header-avatar {
		flex: none;
		width: 3.5rem;
		height: 3.5rem;
		object-fit: cover;
	}

	.feed-header-avatar-fallback {
		display: grid;
		place-items: center;
	}

	.feed-header-copy {
		display: grid;
		min-width: 0;
	}

	.feed-header-title {
		font-size: 1.1rem;
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.feed-header-sub {
		font-size: 0.85rem;
		opacity: 0.6;
		overflow-wrap: anywhere;
	}

	.feed-header-description {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.feed-header-actions {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.5rem;
	}

	.feed-liked {
		color: var(--color-error);
	}
</style>
