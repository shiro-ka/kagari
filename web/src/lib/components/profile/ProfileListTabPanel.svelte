<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import FeedRow from '$lib/components/feed/FeedRow.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import type { KagariProfileListPresenter } from '@flare/web-presenters/profile.svelte';
	import { bindKagariProfileListPresenterController } from '@flare/web-presenters/kagariProfileList.svelte';
	import type { WebPresenterRef as ProfileListWebPresenterRef } from '@flare/web-presenters/kagariProfileList.svelte';
	import { untrack } from 'svelte';

	type ListRow = {
		id: string;
		title: string;
		description?: string | null;
		avatar?: string | null;
		creator?: { handle: { display: string } } | null;
		kagariModeration?: boolean;
	};

	let {
		presenter,
		profileKey,
		tabKey,
		routeAccountKey,
	}: {
		presenter: KagariProfileListPresenter;
		profileKey: string;
		tabKey: string;
		routeAccountKey: string;
	} = $props();

	const list = useRetainedPresenter(
		untrack(() => `profile:kagari-list:${profileKey}:${tabKey}`),
		() => bindKagariProfileListPresenterController(presenter as unknown as ProfileListWebPresenterRef),
		{ keepRecent: true }
	);
	const items = $derived(list.items);
	const itemIndexes = $derived(
		items.type === 'Success' ? Array.from({ length: items.itemCount }, (_, index) => index) : []
	);
	const emptyText = $derived(
		list.kind === 'Feeds'
			? m.kagariProfileListEmptyFeeds()
			: list.kind === 'StarterPacks'
				? m.kagariProfileListEmptyStarterPacks()
				: m.kagariProfileListEmptyLists()
	);

	function itemHref(id: string, moderation: boolean): string {
		const segment =
			list.kind === 'Feeds'
				? 'feeds'
				: list.kind === 'StarterPacks'
					? 'starter-pack'
					: moderation
						? 'modlist'
						: 'lists';
		return appHref(`/${encodeURIComponent(routeAccountKey)}/${segment}/${encodeURIComponent(id)}`);
	}

	function row(value: unknown): ListRow {
		const item = value as ListRow;
		return {
			id: item.id,
			title: item.title,
			description: item.description ?? null,
			avatar: item.avatar ?? null,
			creator: item.creator ?? null,
			kagariModeration: item.kagariModeration ?? false,
		};
	}
</script>

<div class="profile-list-tab-panel">
	{#if items.type === 'Loading'}
		<div class="profile-list-state"><span class="loading loading-spinner loading-md"></span></div>
	{:else if items.type === 'Error'}
		<div class="profile-list-state">
			<div class="alert alert-error">
				<KagariErrorText text={m.kagariLoadFailed()} detail={items.message} />
				<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else if items.type === 'Empty'}
		<div class="profile-list-state"><span>{emptyText}</span></div>
	{:else}
		<ul class="list bg-base-100">
			{#each itemIndexes as index (index)}
				{@const value = items.peek(index)}
				<li class="list-row profile-list-row" use:loadWhenVisible={{ state: items, index }}>
					{#if value}
						{@const item = row(value)}
						<FeedRow
							feed={{
								title: item.title,
								description: item.description ?? null,
								avatar: item.avatar ?? null,
								creator: item.creator ?? null,
							}}
							href={itemHref(item.id, item.kagariModeration ?? false)}
						/>
					{:else}
						<div class="skeleton profile-list-placeholder"></div>
					{/if}
				</li>
			{/each}
		</ul>
		{#if items.appendState.type === 'Loading'}
			<div class="profile-list-state"><span class="loading loading-spinner loading-sm"></span></div>
		{:else if items.appendState.type === 'Error'}
			<div class="profile-list-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={items.appendState.message} />
					<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
				</div>
			</div>
		{/if}
	{/if}
</div>

<style>
	.profile-list-tab-panel {
		min-width: 0;
	}

	.profile-list-row {
		display: block;
		padding: 0;
	}

	.profile-list-placeholder {
		height: 2.75rem;
		margin: 0.75rem 1rem;
	}

	.profile-list-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 1rem;
	}
</style>
