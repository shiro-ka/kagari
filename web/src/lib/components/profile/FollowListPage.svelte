<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariFollowListPresenterController } from '@flare/web-presenters/kagariFollowList.svelte';
	import type { UiProfile as TimelineUiProfile } from '@flare/web-presenters/timeline.svelte';

	let { fans }: { fans: boolean } = $props();

	const routeAccountKey = $derived(page.params.accountKey ?? null);
	const routeUserKey = $derived(page.params.userKey ?? '');
	const followList = useReactiveRetainedPresenter(
		() => `follow-list:${JSON.stringify([routeAccountKey, routeUserKey, fans])}`,
		() =>
			createKagariFollowListPresenterController(
				parseAccountType(routeAccountKey),
				parseMicroBlogKey(routeUserKey),
				fans
			)
	);
	const listState = $derived(followList.listState);
	const itemIndexes = $derived(
		listState.type === 'Success' ? Array.from({ length: listState.itemCount }, (_, index) => index) : []
	);
</script>

<svelte:head>
	<title>{fans ? m.profileStatFollowers() : m.profileStatFollowing()} | kagari</title>
</svelte:head>

<div class="follow-list-page bg-base-200">
	<AppTopBar title={fans ? m.profileStatFollowers() : m.profileStatFollowing()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="follow-list-content">
		{#if listState.type === 'Loading'}
			<div class="follow-list-state">
				<span class="loading loading-spinner loading-md"></span>
			</div>
		{:else if listState.type === 'Error'}
			<div class="follow-list-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={listState.message} />
					<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
				</div>
			</div>
		{:else if listState.type === 'Empty'}
			<div class="follow-list-state">
				<span>{m.timelineEmpty()}</span>
			</div>
		{:else}
			<div class="list rounded-box border border-kagari-line bg-base-100">
				{#each itemIndexes as index (index)}
					{@const user = listState.peek(index)}
					<div class="list-row follow-list-row" use:loadWhenVisible={{ state: listState, index }}>
						{#if user}
							<UserDisplay user={user as unknown as TimelineUiProfile} />
						{:else}
							<div class="skeleton follow-list-placeholder"></div>
						{/if}
					</div>
				{/each}
			</div>

			{#if listState.appendState.type === 'Loading'}
				<div class="follow-list-state">
					<span class="loading loading-spinner loading-sm"></span>
				</div>
			{:else if listState.appendState.type === 'Error'}
				<div class="follow-list-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={listState.appendState.message} />
						<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{/if}
		{/if}
	</div>
</div>

<style>
	.follow-list-page {
		min-height: 100vh;
	}

	.follow-list-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.follow-list-row {
		display: block;
		padding: 0.75rem 1rem;
	}

	.follow-list-placeholder {
		height: 2.75rem;
	}

	.follow-list-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
