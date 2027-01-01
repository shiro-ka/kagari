<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { menuButton } from '$lib/dialog/menuButton';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { formatMicroBlogKey, parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createDmConversationPresenterController } from '@flare/web-presenters/dmConversation.svelte';
	import DmMessage from './DmMessage.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? 'guest');
	const routeRoomKey = $derived(page.params.roomKey ?? '');
	const conversation = useReactiveRetainedPresenter(
		() => `dm:${routeAccountKey}:${routeRoomKey}`,
		() =>
			createDmConversationPresenterController(
				parseAccountType(routeAccountKey),
				parseMicroBlogKey(routeRoomKey)
			),
		{ ttlMs: 0 }
	);
	const items = $derived(conversation.items);
	const itemIndexes = $derived(
		items.type === 'Success' ? Array.from({ length: items.itemCount }, (_, index) => index) : []
	);
	const title = $derived(
		conversation.users.type === 'Success'
			? conversation.users.data.map((user) => user.name.innerText || user.handle.display).join(', ')
			: m.dmListTitle()
	);
	const room = $derived(conversation.kagariRoom);

	let draft = $state('');
	const canSend = $derived(conversation.users.type === 'Success');
	let menuElement = $state<HTMLElement | null>(null);
	let leaveDialog = $state<HTMLDialogElement | null>(null);
	let roomActionPending = $state(false);
	let actionFailed = $state(false);

	function finished(ok: boolean) {
		actionFailed = !ok;
	}

	function send(event: SubmitEvent) {
		event.preventDefault();
		const text = draft.trim();
		if (!text || !canSend) return;
		conversation.send(text);
		draft = '';
	}

	function onDraftKeydown(event: KeyboardEvent) {
		if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
			event.preventDefault();
			(event.currentTarget as HTMLTextAreaElement).form?.requestSubmit();
		}
	}

	function accept() {
		roomActionPending = true;
		actionFailed = false;
		conversation.kagariAccept((ok) => {
			roomActionPending = false;
			finished(ok);
		});
	}

	function toggleMuted() {
		if (!room) return;
		menuElement?.hidePopover();
		roomActionPending = true;
		actionFailed = false;
		conversation.kagariSetMuted(!room.kagariMuted, (ok) => {
			roomActionPending = false;
			finished(ok);
		});
	}

	function openLeaveDialog() {
		menuElement?.hidePopover();
		leaveDialog?.showModal();
	}

	function leave() {
		leaveDialog?.close();
		roomActionPending = true;
		actionFailed = false;
		conversation.kagariLeave((ok) => {
			roomActionPending = false;
			if (ok) void goto(appHref(`/${encodeURIComponent(routeAccountKey)}/dm`), { replaceState: true });
			else finished(ok);
		});
	}
</script>

<svelte:head>
	<title>{title} | kagari</title>
</svelte:head>

<div class="dm-page bg-base-100">
	<AppTopBar {title}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
		{#snippet end()}
			{#if conversation.kagariCanManageRoom || conversation.canLeave}
				<div>
					<button
						class="btn btn-ghost btn-sm btn-square"
						type="button"
						aria-label={m.kagariDmMenu()}
						use:menuButton={{ menu: menuElement, alignEnd: true }}
					>
						<FaIcon name="MoreVerticel" size={14} />
					</button>
					<div
						class="dm-menu-list rounded-box border border-kagari-line bg-base-100 shadow"
						popover="auto"
						bind:this={menuElement}
					>
						<ul class="menu w-full">
							{#if conversation.kagariCanManageRoom && room}
								<li>
									<button type="button" disabled={roomActionPending} onclick={toggleMuted}>
										{room.kagariMuted ? m.kagariDmUnmute() : m.kagariDmMute()}
									</button>
								</li>
							{/if}
							{#if conversation.canLeave}
								<li>
									<button class="text-error" type="button" onclick={openLeaveDialog}>{m.kagariDmLeave()}</button>
								</li>
							{/if}
						</ul>
					</div>
				</div>
			{/if}
		{/snippet}
	</AppTopBar>

	{#if actionFailed}
		<div class="alert alert-error dm-action-failed" role="alert">
			<span>{m.kagariDmActionFailed()}</span>
		</div>
	{/if}

	<div class="dm-scroller">
		{#if items.type === 'Loading'}
			<div class="dm-state">
				<span class="loading loading-spinner loading-md"></span>
			</div>
		{:else if items.type === 'Error'}
			<div class="dm-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={items.message} />
					<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
				</div>
			</div>
		{:else if items.type === 'Empty'}
			<div class="dm-state">
				<span>{m.kagariDmEmpty()}</span>
			</div>
		{:else}
			{#each itemIndexes as index (index)}
				{@const item = items.peek(index)}
				<div class="dm-row" use:loadWhenVisible={{ state: items, index }}>
					{#if item}
						<DmMessage
							{item}
							canReact={conversation.kagariCanReact}
							onRetry={() => conversation.retry(item.key)}
							onReact={(value, add) => conversation.kagariReact(item.key, value, add, finished)}
							onDeleteForMe={() => conversation.kagariDeleteForMe(item.key, finished)}
						/>
					{:else}
						<div class="skeleton dm-placeholder"></div>
					{/if}
				</div>
			{/each}
			{#if items.appendState.type === 'Loading'}
				<div class="dm-state">
					<span class="loading loading-spinner loading-sm"></span>
				</div>
			{:else if items.appendState.type === 'Error'}
				<div class="dm-state">
					<button class="btn btn-sm" type="button" onclick={() => items.retry()}>{m.actionRetry()}</button>
				</div>
			{/if}
		{/if}
	</div>

	{#if room?.kagariRequest && conversation.kagariCanManageRoom}
		<div class="dm-request border-t border-kagari-line bg-base-200">
			<span class="badge badge-primary">{m.kagariDmRequest()}</span>
			<button class="btn btn-primary btn-sm" type="button" disabled={roomActionPending} onclick={accept}>
				{m.kagariDmAccept()}
			</button>
		</div>
	{/if}

	<form class="dm-composer border-t border-kagari-line bg-base-100" onsubmit={send}>
		<textarea
			class="textarea dm-input"
			rows="1"
			placeholder={m.kagariDmPlaceholder()}
			aria-label={m.kagariDmPlaceholder()}
			bind:value={draft}
			onkeydown={onDraftKeydown}
		></textarea>
		<button class="btn btn-primary" type="submit" disabled={!draft.trim() || !canSend}>{m.kagariDmSend()}</button>
	</form>
</div>

<dialog class="modal" bind:this={leaveDialog}>
	<div class="modal-box">
		<p class="dm-dialog-title">{m.kagariDmLeave()}</p>
		<div class="modal-action">
			<button class="btn" type="button" onclick={() => leaveDialog?.close()}>{m.actionCancel()}</button>
			<button class="btn btn-error" type="button" onclick={leave}>{m.kagariDmLeave()}</button>
		</div>
	</div>
	<form method="dialog" class="modal-backdrop">
		<button type="submit">{m.actionCancel()}</button>
	</form>
</dialog>

<style>
	.dm-page {
		display: flex;
		flex-direction: column;
		height: calc(100vh - var(--app-bottom-bar-height, 0px));
	}

	.dm-menu-list {
		position: fixed;
		inset: auto;
		margin: 0;
		width: max-content;
		min-width: 12rem;
	}

	.dm-action-failed {
		margin: 0.75rem 1rem 0;
	}

	.dm-scroller {
		display: flex;
		flex: 1;
		flex-direction: column-reverse;
		gap: 0.25rem;
		min-height: 0;
		overflow-y: auto;
		padding: 1rem;
	}

	.dm-placeholder {
		height: 2.5rem;
		width: 60%;
	}

	.dm-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}

	.dm-request {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
		padding: 0.5rem 1rem;
	}

	.dm-composer {
		display: flex;
		align-items: flex-end;
		gap: 0.5rem;
		padding: 0.75rem 1rem;
	}

	.dm-input {
		flex: 1;
		min-height: 2.5rem;
		max-height: 10rem;
		field-sizing: content;
		resize: none;
	}

	.dm-dialog-title {
		font-weight: 700;
	}
</style>
