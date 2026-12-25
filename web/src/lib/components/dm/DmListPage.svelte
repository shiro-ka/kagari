<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { parseAccountType } from '$lib/routeKeys';
	import { createDmListPresenterController } from '@flare/web-presenters/dmList.svelte';
	import { createKagariDmRequestsPresenterController } from '@flare/web-presenters/kagariDmRequests.svelte';
	import DmRoomList from './DmRoomList.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const rooms = useReactiveRetainedPresenter(
		() => `dm:${routeAccountKey}`,
		() => createDmListPresenterController(parseAccountType(routeAccountKey))
	);
	const requests = useReactiveRetainedPresenter(
		() => `dm-requests:${routeAccountKey}`,
		() => createKagariDmRequestsPresenterController(parseAccountType(routeAccountKey))
	);
	const requestCount = $derived(requests.rooms.type === 'Success' ? requests.rooms.itemCount : 0);
	const requestsFailed = $derived(requests.rooms.type === 'Error');
</script>

<svelte:head>
	<title>{m.dmListTitle()} | kagari</title>
</svelte:head>

<div class="dm-list-page bg-base-200">
	<AppTopBar title={m.dmListTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="dm-list-content">
		{#if requestCount > 0 || requestsFailed}
			<a
				class="dm-list-requests rounded-box border border-kagari-line bg-base-100"
				href={appHref(`/${encodeURIComponent(routeAccountKey)}/dm/requests`)}
			>
				<span class="dm-list-requests-label">{m.kagariDmRequests()}</span>
				{#if requestsFailed}
					<span class="text-error">{m.kagariLoadFailed()} ›</span>
				{:else}
					<span>{requestCount} ›</span>
				{/if}
			</a>
		{/if}
		<DmRoomList items={rooms.items} {routeAccountKey} emptyText={m.kagariDmEmpty()} />
	</div>
</div>

<style>
	.dm-list-page {
		min-height: 100vh;
	}

	.dm-list-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.dm-list-requests {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
		padding: 0.75rem 1rem;
	}

	.dm-list-requests-label {
		color: var(--color-primary);
		font-weight: 700;
	}
</style>
