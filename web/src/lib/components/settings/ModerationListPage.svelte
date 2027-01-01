<script lang="ts">
	import KagariErrorText from '$lib/components/KagariErrorText.svelte';
	import { modal } from '$lib/dialog/modal';
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
	import { loadWhenVisible } from '$lib/paging/loadWhenVisible';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { formatMicroBlogKey, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariModerationListPresenterController } from '@flare/web-presenters/kagariModerationList.svelte';
	import type { UiProfile as TimelineUiProfile } from '@flare/web-presenters/timeline.svelte';
	import { createUnblockUserPresenter } from '@flare/web-presenters/unblockUser.svelte';
	import { createUnmuteUserPresenter } from '@flare/web-presenters/unmuteUser.svelte';

	let { blocked }: { blocked: boolean } = $props();

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const accountType = $derived({ type: 'Specific' as const, accountKey: parseMicroBlogKey(routeAccountKey) });
	const moderationList = useReactiveRetainedPresenter(
		() => `moderation-list:${JSON.stringify([routeAccountKey, blocked])}`,
		() => createKagariModerationListPresenterController(accountType, blocked)
	);
	const listState = $derived(moderationList.listState);
	const itemIndexes = $derived(
		listState.type === 'Success' ? Array.from({ length: listState.itemCount }, (_, index) => index) : []
	);

	let pending = $state<TimelineUiProfile | null>(null);
	let released = $state<string[]>([]);
	let releasing = $state<string[]>([]);
	let releaseFailed = $state(false);

	function keyText(user: TimelineUiProfile): string {
		return formatMicroBlogKey(user.key);
	}

	function release(): void {
		const user = pending;
		if (!user) return;
		const presenter = blocked
			? createUnblockUserPresenter(accountType, user.key)
			: createUnmuteUserPresenter(accountType, user.key);
		const key = keyText(user);
		releasing = [...releasing, key];
		releaseFailed = false;
		presenter.kagariConfirm((ok) => {
			releasing = releasing.filter((item) => item !== key);
			if (ok) released = [...released, key];
			else releaseFailed = true;
		});
		pending = null;
	}
</script>

<svelte:head>
	<title>{blocked ? m.kagariModerationBlockedTitle() : m.kagariModerationMutedTitle()} | kagari</title>
</svelte:head>

<div class="moderation-list-page bg-base-200">
	<AppTopBar title={blocked ? m.kagariModerationBlockedTitle() : m.kagariModerationMutedTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="moderation-list-content">
		{#if listState.type === 'Loading'}
			<div class="moderation-list-state">
				<span class="loading loading-spinner loading-md"></span>
			</div>
		{:else if listState.type === 'Error'}
			<div class="moderation-list-state">
				<div class="alert alert-error">
					<KagariErrorText text={m.kagariLoadFailed()} detail={listState.message} />
					<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
				</div>
			</div>
		{:else if listState.type === 'Empty'}
			<div class="moderation-list-state">
				<span>{blocked ? m.kagariModerationBlockedEmpty() : m.kagariModerationMutedEmpty()}</span>
			</div>
		{:else}
			{#if releaseFailed}
				<div class="alert alert-error mb-3">
					<span>{m.kagariModerationReleaseFailed()}</span>
				</div>
			{/if}
			<div class="list rounded-box border border-kagari-line bg-base-100">
				{#each itemIndexes as index (index)}
					{@const user = listState.peek(index) as unknown as TimelineUiProfile | undefined}
					<div class="list-row moderation-list-row" use:loadWhenVisible={{ state: listState, index }}>
						{#if user}
							<div class="moderation-list-user">
								<UserDisplay {user} />
							</div>
							{#if released.includes(keyText(user))}
								<span class="moderation-list-released">{blocked ? m.kagariModerationUnblocked() : m.kagariModerationUnmuted()}</span>
							{:else}
								<button
									class="btn btn-outline btn-sm"
									type="button"
									disabled={releasing.includes(keyText(user))}
									onclick={() => (pending = user)}
								>
									{blocked ? m.kagariModerationUnblock() : m.kagariModerationUnmute()}
								</button>
							{/if}
						{:else}
							<div class="skeleton moderation-list-placeholder"></div>
						{/if}
					</div>
				{/each}
			</div>

			{#if listState.appendState.type === 'Loading'}
				<div class="moderation-list-state">
					<span class="loading loading-spinner loading-sm"></span>
				</div>
			{:else if listState.appendState.type === 'Error'}
				<div class="moderation-list-state">
					<div class="alert alert-error">
						<KagariErrorText text={m.kagariLoadFailed()} detail={listState.appendState.message} />
						<button class="btn btn-sm" type="button" onclick={() => listState.retry()}>{m.actionRetry()}</button>
					</div>
				</div>
			{/if}
		{/if}
	</div>
</div>

{#if pending}
	<dialog class="modal" use:modal={() => (pending = null)}>
		<div class="modal-box max-w-sm rounded-box">
			<h2 class="text-lg font-bold">{blocked ? m.actionDialogUnblockTitle() : m.actionDialogUnmuteTitle()}</h2>
			<p class="py-4">{blocked ? m.actionDialogUnblockMessage() : m.actionDialogUnmuteMessage()}</p>
			<div class="modal-action">
				<button class="btn btn-ghost" type="button" onclick={() => (pending = null)}>{m.actionCancel()}</button>
				<button class="btn btn-primary" type="button" onclick={release}>
					{blocked ? m.actionUnblock() : m.actionUnmute()}
				</button>
			</div>
		</div>
		<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={() => (pending = null)}></button>
	</dialog>
{/if}

<style>
	.moderation-list-page {
		min-height: 100vh;
	}

	.moderation-list-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.moderation-list-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		padding: 0.75rem 1rem;
	}

	.moderation-list-user {
		min-width: 0;
	}

	.moderation-list-released {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.85rem;
	}

	.moderation-list-placeholder {
		grid-column: 1 / -1;
		height: 2.75rem;
	}

	.moderation-list-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 0;
	}
</style>
