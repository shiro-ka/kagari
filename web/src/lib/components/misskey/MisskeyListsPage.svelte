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
	import { untrack } from 'svelte';
	import { createKagariWebAntennasPresenterController } from '@flare/web-presenters/kagariWebAntennas.svelte';
	import { createKagariWebChannelsPresenterController } from '@flare/web-presenters/kagariWebChannels.svelte';

	let { kind }: { kind: 'antennas' | 'channels' } = $props();

	type KagariWebChannelListType = 'Following' | 'Favorites' | 'Owned' | 'Featured';
	type Row = {
		id: string;
		title: string;
		image?: string | null;
		description?: string | null;
		isFollowing?: boolean | null;
		isFavorited?: boolean | null;
	};

	const channelTypes: KagariWebChannelListType[] = ['Following', 'Favorites', 'Owned', 'Featured'];

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const isAntennas = untrack(() => kind) === 'antennas';
	const antennas = isAntennas
		? useReactiveRetainedPresenter(
				() => `misskey-antennas:${routeAccountKey}`,
				() => createKagariWebAntennasPresenterController(parseAccountType(routeAccountKey))
			)
		: null;
	const channels = isAntennas
		? null
		: useReactiveRetainedPresenter(
				() => `misskey-channels:${routeAccountKey}`,
				() => createKagariWebChannelsPresenterController(parseAccountType(routeAccountKey))
			);
	const items = $derived(antennas ? antennas.items : channels!.items);
	const itemIndexes = $derived(
		items.type === 'Success' ? Array.from({ length: items.itemCount }, (_, index) => index) : []
	);

	function row(index: number): Row | null {
		if (items.type !== 'Success') return null;
		const item = items.peek(index) as
			| {
					id: string;
					title: string;
					banner?: string | null;
					description?: { innerText: string } | null;
					isFollowing?: boolean | null;
					isFavorited?: boolean | null;
			  }
			| null
			| undefined;
		if (!item) return null;
		return {
			id: item.id,
			title: item.title,
			image: item.banner ?? null,
			description: item.description?.innerText ?? null,
			isFollowing: item.isFollowing ?? null,
			isFavorited: item.isFavorited ?? null,
		};
	}

	function refresh(): void {
		antennas?.refresh();
		channels?.refresh();
	}

	function typeLabel(type: KagariWebChannelListType): string {
		switch (type) {
			case 'Following':
				return m.kagariChannelTabFollowing();
			case 'Favorites':
				return m.kagariChannelTabFavorites();
			case 'Owned':
				return m.kagariChannelTabOwned();
			case 'Featured':
				return m.kagariChannelTabFeatured();
		}
	}

	function href(target: Row): string {
		return appHref(
			`/${encodeURIComponent(routeAccountKey)}/${kind}/${encodeURIComponent(target.id)}?title=${encodeURIComponent(target.title)}`
		);
	}
</script>

<svelte:head>
	<title>{kind === 'antennas' ? m.antennaTitle() : m.homeTabChannelsTitle()} | kagari</title>
</svelte:head>

<div class="misskey-lists-page bg-base-200">
	<AppTopBar title={kind === 'antennas' ? m.antennaTitle() : m.homeTabChannelsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="misskey-lists-content">
		{#if channels}
			<div class="misskey-lists-types" role="tablist">
				{#each channelTypes as type (type)}
					<button
						class="btn btn-sm rounded-box"
						class:btn-primary={channels.listType === type}
						class:btn-ghost={channels.listType !== type}
						type="button"
						role="tab"
						aria-selected={channels.listType === type}
						onclick={() => channels.setListType(type)}
					>
						{typeLabel(type)}
					</button>
				{/each}
			</div>
		{/if}

		{#if items.type === 'Loading'}
			<div class="misskey-lists-state">
				<span class="loading loading-spinner loading-md"></span>
			</div>
		{:else if items.type === 'Error'}
			<div class="misskey-lists-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={items.message} />
					<button class="btn btn-sm" type="button" onclick={refresh}>{m.actionRetry()}</button>
				</div>
			</div>
		{:else if items.type === 'Empty'}
			<div class="misskey-lists-state">
				<span>{kind === 'antennas' ? m.kagariAntennasEmpty() : m.kagariChannelsEmpty()}</span>
			</div>
		{:else}
			<ul class="list rounded-box border border-kagari-line bg-base-100">
				{#each itemIndexes as index (index)}
					{@const target = row(index)}
					<li class="list-row misskey-lists-row" use:loadWhenVisible={{ state: items, index }}>
						{#if target}
							<a class="misskey-lists-link" href={href(target)}>
								{#if target.image}
									<img class="misskey-lists-image rounded-box" src={target.image} alt="" loading="lazy" />
								{:else}
									<span class="misskey-lists-image misskey-lists-fallback rounded-box bg-base-200">
										<FaIcon name={kind === 'antennas' ? 'Rss' : 'Channel'} size={18} />
									</span>
								{/if}
								<span class="misskey-lists-copy">
									<span class="misskey-lists-title">{target.title}</span>
									{#if target.description}
										<span class="misskey-lists-description">{target.description}</span>
									{/if}
								</span>
							</a>
							{#if channels}
								<span class="misskey-lists-actions">
									{#if target.isFavorited != null}
										<button
											class="btn btn-ghost btn-sm btn-square rounded-box"
											class:text-warning={target.isFavorited}
											type="button"
											title={target.isFavorited ? m.actionUnfavorite() : m.actionFavorite()}
											aria-label={target.isFavorited ? m.actionUnfavorite() : m.actionFavorite()}
											aria-pressed={target.isFavorited}
											onclick={() => channels.toggleFavorite(index, target.id)}
										>
											<FaIcon name="Favourite" size={14} />
										</button>
									{/if}
									{#if target.isFollowing != null}
										<button
											class="btn btn-sm rounded-box"
											class:btn-primary={!target.isFollowing}
											class:btn-ghost={target.isFollowing}
											type="button"
											onclick={() => channels.toggleFollow(index, target.id)}
										>
											{target.isFollowing ? m.profileFollowButtonFollowing() : m.profileFollowButtonFollow()}
										</button>
									{/if}
								</span>
							{/if}
						{:else}
							<div class="skeleton misskey-lists-placeholder"></div>
						{/if}
					</li>
				{/each}
			</ul>

			{#if items.appendState.type === 'Loading'}
				<div class="misskey-lists-state">
					<span class="loading loading-spinner loading-sm"></span>
				</div>
			{:else if items.appendState.type === 'Error'}
				<div class="misskey-lists-state">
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
	.misskey-lists-page {
		min-height: 100vh;
	}

	.misskey-lists-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.misskey-lists-types {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	.misskey-lists-row {
		display: flex;
		align-items: center;
		padding: 0;
	}

	.misskey-lists-actions {
		display: flex;
		flex: none;
		align-items: center;
		gap: 0.25rem;
		padding-inline-end: 0.75rem;
	}

	.misskey-lists-link {
		display: flex;
		flex: 1;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
		padding: 0.75rem 1rem;
	}

	.misskey-lists-image {
		flex: none;
		width: 2.75rem;
		height: 2.75rem;
		object-fit: cover;
	}

	.misskey-lists-fallback {
		display: grid;
		place-items: center;
	}

	.misskey-lists-copy {
		display: grid;
		min-width: 0;
	}

	.misskey-lists-title {
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.misskey-lists-description {
		display: -webkit-box;
		overflow: hidden;
		font-size: 0.85rem;
		opacity: 0.7;
		overflow-wrap: anywhere;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.misskey-lists-placeholder {
		height: 2.75rem;
		margin: 0.75rem 1rem;
	}

	.misskey-lists-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
