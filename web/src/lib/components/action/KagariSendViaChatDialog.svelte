<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { formatMicroBlogKey, parseAccountType } from '$lib/routeKeys';
	import type { PagingState, UiDMRoom } from '@flare/web-presenters/dmList.svelte';
	import { createKagariSendViaChatPresenter } from '@flare/web-presenters/kagariSendViaChat.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const account = parseAccountType(param('account'));
	const presenter = createKagariSendViaChatPresenter(
		account.type === 'Specific' ? account.accountKey : { id: '', host: '' },
		param('uri'),
		param('cid')
	);

	let selected = $state<UiDMRoom | null>(null);
	let text = $state('');

	const rooms = $derived(presenter.rooms as unknown as PagingState<UiDMRoom>);
	const itemIndexes = $derived(
		rooms.type === 'Success' ? Array.from({ length: rooms.itemCount }, (_, index) => index) : []
	);

	function roomTitle(room: UiDMRoom): string {
		return room.users.map((user) => user.name.innerText || user.handle.display).join(', ');
	}

	function send(): void {
		const room = selected;
		if (!room || presenter.sending) return;
		presenter.send(room.key as never, text.trim(), (ok: boolean) => {
			if (ok) {
				onNotice(m.kagariSendViaChatSent());
				onClose();
			} else {
				onNotice(m.kagariSendViaChatFailed());
			}
		});
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box flex max-w-sm flex-col gap-3 rounded-box">
		<h2 class="text-lg font-bold">{m.kagariSendViaChatTitle()}</h2>
		<div class="send-chat-rooms">
			{#if rooms.type === 'Loading'}
				<div class="send-chat-state"><span class="loading loading-spinner loading-md"></span></div>
			{:else if rooms.type === 'Error'}
				<div class="send-chat-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={rooms.message} />
						<button class="btn btn-sm" type="button" onclick={() => rooms.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{:else if rooms.type === 'Empty'}
				<div class="send-chat-state"><span>{m.kagariDmEmpty()}</span></div>
			{:else}
				<ul class="list">
					{#each itemIndexes as index (index)}
						{@const room = rooms.peek(index)}
						<li class="send-chat-row" use:loadWhenVisible={{ state: rooms, index }}>
							{#if room}
								<button
									class="send-chat-room"
									class:send-chat-selected={selected !== null &&
										formatMicroBlogKey(selected.key) === formatMicroBlogKey(room.key)}
									type="button"
									aria-pressed={selected !== null && formatMicroBlogKey(selected.key) === formatMicroBlogKey(room.key)}
									onclick={() => (selected = room)}
								>
									<span class="send-chat-avatars">
										{#each room.users.slice(0, 2) as user (formatMicroBlogKey(user.key))}
											{#if user.avatar}
												<img class="send-chat-avatar" src={user.avatar.url} alt="" loading="lazy" />
											{:else}
												<span class="send-chat-avatar bg-base-300"></span>
											{/if}
										{/each}
									</span>
									<span class="send-chat-title">{roomTitle(room)}</span>
								</button>
							{:else}
								<div class="skeleton send-chat-placeholder"></div>
							{/if}
						</li>
					{/each}
				</ul>
			{/if}
		</div>
		{#if selected}
			<p class="text-sm">{m.kagariSendViaChatTo({ name: roomTitle(selected) })}</p>
			<input
				class="input w-full"
				type="text"
				placeholder={m.kagariSendViaChatHint()}
				aria-label={m.kagariSendViaChatHint()}
				bind:value={text}
				onkeydown={(event) => {
					if (event.key === 'Enter' && !event.isComposing) send();
				}}
			/>
		{/if}
		<div class="modal-action mt-0">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			<button class="btn btn-primary" type="button" disabled={!selected || presenter.sending} onclick={send}>
				{#if presenter.sending}
					<span class="loading loading-spinner loading-sm"></span>
				{/if}
				{m.kagariSendViaChatSend()}
			</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>

<style>
	.send-chat-rooms {
		max-height: 50vh;
		overflow-y: auto;
		min-width: 0;
	}

	.send-chat-row {
		display: block;
	}

	.send-chat-room {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		width: 100%;
		min-width: 0;
		padding: 0.5rem 0.75rem;
		border-radius: var(--radius-field);
		text-align: start;
	}

	.send-chat-room:hover {
		background: var(--color-base-200);
	}

	.send-chat-selected,
	.send-chat-selected:hover {
		background: var(--color-base-300);
	}

	.send-chat-avatars {
		display: flex;
		flex: none;
	}

	.send-chat-avatar {
		display: block;
		width: 2.25rem;
		height: 2.25rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.send-chat-avatar + .send-chat-avatar {
		margin-inline-start: -1rem;
	}

	.send-chat-title {
		overflow: hidden;
		font-weight: 700;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.send-chat-placeholder {
		height: 2.25rem;
		margin: 0.5rem 0.75rem;
	}

	.send-chat-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
