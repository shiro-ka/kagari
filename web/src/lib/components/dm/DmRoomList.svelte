<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { appHref } from '$lib/routing';
	import { formatMicroBlogKey } from '$lib/routeKeys';
	import type { PagingState, UiDMRoom } from '@flare/web-presenters/dmList.svelte';
	import { dmMessagePreview } from './dmText';

	let {
		items,
		routeAccountKey,
		emptyText,
	}: {
		items: PagingState<UiDMRoom>;
		routeAccountKey: string;
		emptyText: string;
	} = $props();

	const itemIndexes = $derived(
		items.type === 'Success' ? Array.from({ length: items.itemCount }, (_, index) => index) : []
	);

	function roomHref(room: UiDMRoom): string {
		return appHref(
			`/${encodeURIComponent(routeAccountKey)}/dm/${encodeURIComponent(formatMicroBlogKey(room.key))}`
		);
	}

	function roomTitle(room: UiDMRoom): string {
		return room.users.map((user) => user.name.innerText || user.handle.display).join(', ');
	}
</script>

	{#if items.type === 'Loading'}
		<div class="dm-list-state">
			<span class="loading loading-spinner loading-md"></span>
		</div>
	{:else if items.type === 'Error'}
		<div class="dm-list-state">
			<div class="alert alert-error">
				<KagariErrorText text={m.kagariLoadFailed()} detail={items.message} />
				<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else if items.type === 'Empty'}
		<div class="dm-list-state">
			<span>{emptyText}</span>
		</div>
	{:else}
		<ul class="list rounded-box border border-kagari-line bg-base-100">
			{#each itemIndexes as index (index)}
				{@const room = items.peek(index)}
				<li class="list-row dm-list-row" use:loadWhenVisible={{ state: items, index }}>
					{#if room}
						<a class="dm-list-link" href={roomHref(room)}>
							<span class="dm-list-avatars">
								{#each room.users.slice(0, 2) as user (formatMicroBlogKey(user.key))}
									{#if user.avatar}
										<img class="dm-list-avatar" src={user.avatar.url} alt="" loading="lazy" />
									{:else}
										<span class="dm-list-avatar bg-base-300"></span>
									{/if}
								{/each}
							</span>
							<span class="dm-list-copy">
								<span class="dm-list-head">
									<span class="dm-list-title">{roomTitle(room)}</span>
									{#if room.kagariRequest}
										<span class="badge badge-sm badge-primary">{m.kagariDmRequest()}</span>
									{/if}
									{#if room.kagariMuted}
										<span class="badge badge-sm badge-ghost">{m.kagariDmMuted()}</span>
									{/if}
									{#if room.lastMessage}
										<time class="dm-list-time" title={room.lastMessage.timestamp.full}>
											{room.lastMessage.timestamp.relative}
										</time>
									{/if}
								</span>
								{#if room.lastMessage}
									<span class="dm-list-preview" class:dm-list-unread={room.unreadCount > 0}>
										{dmMessagePreview(room.lastMessage)}
									</span>
								{/if}
							</span>
							{#if room.unreadCount > 0}
								<span class="badge badge-sm badge-primary">{room.unreadCount}</span>
							{/if}
						</a>
					{:else}
						<div class="skeleton dm-list-placeholder"></div>
					{/if}
				</li>
			{/each}
		</ul>

		{#if items.appendState.type === 'Loading'}
			<div class="dm-list-state">
				<span class="loading loading-spinner loading-sm"></span>
			</div>
		{:else if items.appendState.type === 'Error'}
			<div class="dm-list-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={items.appendState.message} />
					<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
				</div>
			</div>
		{/if}
	{/if}

<style>
	.dm-list-row {
		display: block;
		padding: 0;
	}

	.dm-list-link {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
		padding: 0.75rem 1rem;
	}

	.dm-list-avatars {
		display: flex;
		flex: none;
	}

	.dm-list-avatar {
		display: block;
		width: 2.75rem;
		height: 2.75rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.dm-list-avatar + .dm-list-avatar {
		margin-inline-start: -1.25rem;
	}

	.dm-list-copy {
		display: grid;
		flex: 1;
		gap: 0.125rem;
		min-width: 0;
	}

	.dm-list-head {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		min-width: 0;
	}

	.dm-list-title {
		overflow: hidden;
		font-weight: 700;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.dm-list-time {
		flex: none;
		margin-inline-start: auto;
		font-size: 0.8rem;
		opacity: 0.6;
	}

	.dm-list-preview {
		overflow: hidden;
		font-size: 0.9rem;
		opacity: 0.7;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.dm-list-unread {
		font-weight: 700;
		opacity: 1;
	}

	.dm-list-placeholder {
		height: 2.75rem;
		margin: 0.75rem 1rem;
	}

	.dm-list-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
