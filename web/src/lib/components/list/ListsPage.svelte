<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { parseAccountType } from '$lib/routeKeys';
	import { createAllListPresenterController } from '@flare/web-presenters/allList.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const lists = useReactiveRetainedPresenter(
		() => `lists:${routeAccountKey}`,
		() => createAllListPresenterController(parseAccountType(routeAccountKey))
	);
	const items = $derived(lists.items);
	const itemIndexes = $derived(
		items.type === 'Success' ? Array.from({ length: items.itemCount }, (_, index) => index) : []
	);

	function listHref(id: string): string {
		return appHref(`/${encodeURIComponent(routeAccountKey)}/lists/${encodeURIComponent(id)}`);
	}
</script>

<svelte:head>
	<title>{m.kagariListsTitle()} | kagari</title>
</svelte:head>

<div class="lists-page bg-base-200">
	<AppTopBar title={m.kagariListsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="lists-content">
		{#if items.type === 'Loading'}
			<div class="lists-state">
				<span class="loading loading-spinner loading-md"></span>
			</div>
		{:else if items.type === 'Error'}
			<div class="lists-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={items.message} />
					<button class="btn btn-sm" type="button" onclick={() => lists.refresh()}>{m.actionRetry()}</button>
				</div>
			</div>
		{:else if items.type === 'Empty'}
			<div class="lists-state">
				<span>{m.kagariListsEmpty()}</span>
			</div>
		{:else}
			<ul class="list rounded-box border border-kagari-line bg-base-100">
				{#each itemIndexes as index (index)}
					{@const list = items.peek(index)}
					<li class="list-row lists-row" use:loadWhenVisible={{ state: items, index }}>
						{#if list}
							<a class="lists-link" href={listHref(list.id)}>
								{#if list.avatar}
									<img class="lists-avatar rounded-box" src={list.avatar} alt="" loading="lazy" />
								{:else}
									<span class="lists-avatar lists-avatar-fallback rounded-box bg-base-200">
										<FaIcon name="List" size={18} />
									</span>
								{/if}
								<span class="lists-copy">
									<span class="lists-title">{list.title}</span>
									{#if list.description}
										<span class="lists-description">{list.description}</span>
									{/if}
								</span>
							</a>
						{:else}
							<div class="skeleton lists-placeholder"></div>
						{/if}
					</li>
				{/each}
			</ul>

			{#if items.appendState.type === 'Loading'}
				<div class="lists-state">
					<span class="loading loading-spinner loading-sm"></span>
				</div>
			{:else if items.appendState.type === 'Error'}
				<div class="lists-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={items.appendState.message} />
						<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{/if}
		{/if}
	</div>
</div>

<style>
	.lists-page {
		min-height: 100vh;
	}

	.lists-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.lists-row {
		display: block;
		padding: 0;
	}

	.lists-link {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
		padding: 0.75rem 1rem;
	}

	.lists-avatar {
		flex: none;
		width: 2.75rem;
		height: 2.75rem;
		object-fit: cover;
	}

	.lists-avatar-fallback {
		display: grid;
		place-items: center;
	}

	.lists-copy {
		display: grid;
		min-width: 0;
	}

	.lists-title {
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.lists-description {
		font-size: 0.85rem;
		opacity: 0.7;
		overflow-wrap: anywhere;
	}

	.lists-placeholder {
		height: 2.75rem;
		margin: 0.75rem 1rem;
	}

	.lists-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
