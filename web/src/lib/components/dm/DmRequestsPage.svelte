<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseAccountType } from '$lib/routeKeys';
	import { createKagariDmRequestsPresenterController } from '@flare/web-presenters/kagariDmRequests.svelte';
	import DmRoomList from './DmRoomList.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const requests = useReactiveRetainedPresenter(
		() => `dm-requests:${routeAccountKey}`,
		() => createKagariDmRequestsPresenterController(parseAccountType(routeAccountKey))
	);
</script>

<svelte:head>
	<title>{m.kagariDmRequests()} | kagari</title>
</svelte:head>

<div class="dm-requests-page bg-base-200">
	<AppTopBar title={m.kagariDmRequests()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="dm-requests-content">
		<DmRoomList items={requests.rooms} {routeAccountKey} emptyText={m.kagariDmRequestsEmpty()} />
	</div>
</div>

<style>
	.dm-requests-page {
		min-height: 100vh;
	}

	.dm-requests-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}
</style>
