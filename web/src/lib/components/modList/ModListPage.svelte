<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { formatMicroBlogKey, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariModListPresenterController } from '@flare/web-presenters/kagariModList.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const listUri = $derived(page.params.listUri ?? '');
	const modList = useReactiveRetainedPresenter(
		() => `mod-list:${JSON.stringify([routeAccountKey, listUri])}`,
		() => createKagariModListPresenterController(parseMicroBlogKey(routeAccountKey), listUri)
	);
	const detail = $derived(modList.detail.type === 'Success' ? modList.detail.data : null);

	let failed = $state(false);
	let confirmDialog = $state<HTMLDialogElement | null>(null);

	function accountPath(path: string): string {
		return appHref(`/${encodeURIComponent(routeAccountKey)}${path}`);
	}

	function onResult(ok: boolean) {
		failed = !ok;
	}

	function setMuted(muted: boolean) {
		failed = false;
		modList.setMuted(muted, onResult);
	}

	function setBlocked(blocked: boolean) {
		confirmDialog?.close();
		failed = false;
		modList.setBlocked(blocked, onResult);
	}
</script>

<svelte:head>
	<title>{detail?.name || m.kagariModListTitle()} | kagari</title>
</svelte:head>

<div class="mod-list-page bg-base-200">
	<AppTopBar title={detail?.name || m.kagariModListTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	{#if modList.detail.type === 'Loading'}
		<div class="mod-list-state"><span class="loading loading-spinner loading-md"></span></div>
	{:else if modList.detail.type === 'Error' || !detail}
		<div class="mod-list-state">
			<div class="alert alert-error">
				<span>{m.kagariModListFailed()}</span>
				<button class="btn btn-sm" type="button" onclick={() => modList.refresh()}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else}
		<div class="mod-list-header bg-base-100">
			<div class="mod-list-title-row">
				{#if detail.avatar}
					<img class="mod-list-avatar" src={detail.avatar} alt="" />
				{:else}
					<span class="mod-list-avatar bg-base-300"></span>
				{/if}
				<span class="mod-list-name">{detail.name}</span>
			</div>
			<a class="mod-list-by" href={accountPath(`/profile/${encodeURIComponent(formatMicroBlogKey(detail.creator.key))}`)}>
				{m.kagariModListBy({ name: detail.creator.handle.display })}
			</a>
			{#if detail.description}
				<p class="mod-list-description">{detail.description}</p>
			{/if}
			<div class="mod-list-actions">
				{#if detail.muted}
					<button class="btn btn-sm" type="button" disabled={modList.saving} onclick={() => setMuted(false)}>
						{m.kagariModListUnmute()}
					</button>
				{:else}
					<button class="btn btn-sm btn-primary" type="button" disabled={modList.saving} onclick={() => setMuted(true)}>
						{m.kagariModListMute()}
					</button>
				{/if}
				{#if detail.blocked}
					<button class="btn btn-sm" type="button" disabled={modList.saving} onclick={() => setBlocked(false)}>
						{m.kagariModListUnblock()}
					</button>
				{:else}
					<button class="btn btn-sm" type="button" disabled={modList.saving} onclick={() => confirmDialog?.showModal()}>
						{m.kagariModListBlock()}
					</button>
				{/if}
			</div>
			{#if failed}
				<div class="alert alert-warning"><span>{m.kagariModerationFailed()}</span></div>
			{/if}
		</div>

		<h2 class="mod-list-heading">{m.kagariModListMembers({ count: detail.memberCount })}</h2>
		<ul class="list bg-base-100">
			{#each detail.members as member (formatMicroBlogKey(member.key))}
				<li>
					<a class="list-row mod-list-member" href={accountPath(`/profile/${encodeURIComponent(formatMicroBlogKey(member.key))}`)}>
						{#if member.avatar}
							<img class="mod-list-member-avatar" src={member.avatar.url} alt="" loading="lazy" />
						{:else}
							<span class="mod-list-member-avatar bg-base-300"></span>
						{/if}
						<span class="mod-list-copy">
							<span class="mod-list-member-name">{member.name.innerText || member.handle.display}</span>
							<span class="mod-list-muted">{member.handle.display}</span>
						</span>
					</a>
				</li>
			{/each}
		</ul>
	{/if}
</div>

<dialog class="modal" bind:this={confirmDialog}>
	<div class="modal-box">
		<p>{m.kagariModListBlockConfirm()}</p>
		<div class="modal-action">
			<button class="btn" type="button" onclick={() => confirmDialog?.close()}>{m.actionCancel()}</button>
			<button class="btn btn-error" type="button" onclick={() => setBlocked(true)}>{m.kagariModListBlock()}</button>
		</div>
	</div>
	<form method="dialog" class="modal-backdrop"><button type="submit">{m.actionCancel()}</button></form>
</dialog>

<style>
	.mod-list-page {
		min-height: 100vh;
	}

	.mod-list-state {
		display: grid;
		place-items: center;
		padding: 2rem;
	}

	.mod-list-header {
		display: grid;
		gap: 0.5rem;
		padding: 1rem;
	}

	.mod-list-title-row {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
	}

	.mod-list-avatar {
		flex: none;
		width: 3rem;
		height: 3rem;
		border-radius: var(--radius-box);
		object-fit: cover;
	}

	.mod-list-name {
		font-size: 1.2rem;
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.mod-list-by,
	.mod-list-muted {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
		overflow-wrap: anywhere;
	}

	.mod-list-description {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.mod-list-actions {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	.mod-list-heading {
		padding: 0.75rem 1rem 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.74rem;
		font-weight: 700;
		letter-spacing: 0;
		text-transform: uppercase;
	}

	.mod-list-member {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr);
		align-items: center;
		gap: 0.75rem;
	}

	.mod-list-member-avatar {
		width: 2.5rem;
		height: 2.5rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.mod-list-copy {
		display: grid;
		min-width: 0;
	}

	.mod-list-member-name {
		font-weight: 600;
		overflow-wrap: anywhere;
	}
</style>
