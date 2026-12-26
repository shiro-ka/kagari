<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { formatMicroBlogKey, parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createUserDmConversationPresenterController } from '@flare/web-presenters/userDmConversation.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const routeUserKey = $derived(page.params.userKey ?? '');
	const lookup = useReactiveRetainedPresenter(
		() => `dm-to:${routeAccountKey}:${routeUserKey}`,
		() =>
			createUserDmConversationPresenterController(
				parseAccountType(routeAccountKey),
				parseMicroBlogKey(routeUserKey)
			)
	);

	$effect(() => {
		const roomKey = lookup.roomKey;
		if (roomKey.type !== 'Success') return;
		void goto(
			appHref(
				`/${encodeURIComponent(routeAccountKey)}/dm/${encodeURIComponent(formatMicroBlogKey(roomKey.data))}`
			),
			{ replaceState: true }
		);
	});
</script>

<svelte:head>
	<title>{m.dmListTitle()} | kagari</title>
</svelte:head>

<div class="dm-redirect bg-base-100">
	<AppTopBar title={m.dmListTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>
	<div class="dm-redirect-state">
		{#if lookup.roomKey.type === 'Error'}
			<div class="alert alert-error">
				<KagariErrorText text={m.kagariLoadFailed()} detail={lookup.roomKey.message} />
				<button class="btn btn-sm" type="button" onclick={() => location.reload()}>{m.actionRetry()}</button>
			</div>
		{:else}
			<span class="loading loading-spinner loading-md"></span>
		{/if}
	</div>
</div>

<style>
	.dm-redirect {
		min-height: 100vh;
	}

	.dm-redirect-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 1rem;
	}
</style>
