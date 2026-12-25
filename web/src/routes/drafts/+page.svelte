<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { appHref } from '$lib/routing';
	import dayjs from 'dayjs';
	import {
		createKagariWebDraftBoxPresenter,
		type KagariWebDraft,
	} from '@flare/web-presenters/kagariWebDraftBox.svelte';

	const draftBox = createKagariWebDraftBoxPresenter();
	let deleteTarget = $state<KagariWebDraft | null>(null);

	function draftHref(draft: KagariWebDraft): string {
		return appHref(`/compose?draft=${encodeURIComponent(draft.groupId)}`);
	}

	function updatedAt(draft: KagariWebDraft): string {
		return dayjs(draft.updatedAtMillis).format('lll');
	}

	function confirmDelete(): void {
		if (deleteTarget) draftBox.delete(deleteTarget.groupId);
		deleteTarget = null;
	}
</script>

<svelte:head>
	<title>{m.draftBoxTitle()} | kagari</title>
</svelte:head>

<div class="drafts-page bg-base-200">
	<AppTopBar title={m.draftBoxTitle()}>
		{#snippet start()}
			<AppBackButton />
		{/snippet}
	</AppTopBar>

	<div class="drafts-content">
		{#if draftBox.items.length === 0 && !draftBox.loaded}
			<div class="drafts-empty"><span class="loading loading-spinner"></span></div>
		{:else if draftBox.items.length === 0}
			<p class="drafts-empty">{m.draftBoxEmpty()}</p>
		{:else}
			<ul class="drafts-list">
				{#each draftBox.items as draft (draft.groupId)}
					<li class="draft-row rounded-box bg-base-100">
						<a class="draft-open" href={draftHref(draft)}>
							<span class="draft-meta">
								<span class="draft-avatars">
									{#each draft.avatarUrls as url}
										<img class="draft-avatar" src={url} alt="" loading="lazy" />
									{/each}
								</span>
								<span class="draft-time">{updatedAt(draft)}</span>
								{#if draft.status === 'Sending'}
									<span class="badge badge-sm">{m.draftBoxStatusSending()}</span>
								{:else if draft.status === 'Failed'}
									<span class="badge badge-sm badge-error">{m.draftBoxStatusFailed()}</span>
								{/if}
							</span>
							{#if draft.spoilerText}
								<span class="draft-spoiler">{draft.spoilerText}</span>
							{/if}
							{#if draft.content.trim()}
								<span class="draft-text">{draft.content}</span>
							{/if}
							{#if draft.mediaCount > 0}
								<span class="draft-media">
									<FaIcon name="Image" size={12} />
									{draft.mediaCount}
								</span>
							{/if}
						</a>
						<button
							class="btn btn-ghost btn-square btn-sm"
							type="button"
							aria-label={m.actionDelete()}
							title={m.actionDelete()}
							disabled={draft.status === 'Sending'}
							onclick={() => (deleteTarget = draft)}
						>
							<FaIcon name="Delete" size={15} />
						</button>
					</li>
				{/each}
			</ul>
		{/if}
	</div>
</div>

{#if deleteTarget}
	<dialog class="modal" use:modal={() => (deleteTarget = null)}>
		<div class="modal-box">
			<h3 class="delete-title">{m.draftBoxDeleteConfirm()}</h3>
			<div class="modal-action">
				<button class="btn btn-ghost btn-sm" type="button" onclick={() => (deleteTarget = null)}>
					{m.actionCancel()}
				</button>
				<button class="btn btn-error btn-sm" type="button" onclick={confirmDelete}>
					{m.actionDelete()}
				</button>
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			aria-label={m.actionCancel()}
			onclick={() => (deleteTarget = null)}
		></button>
	</dialog>
{/if}

<style>
	.drafts-page {
		min-height: 100vh;
	}

	.drafts-content {
		padding: 1rem;
	}

	.drafts-empty {
		padding: 2rem 0;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		text-align: center;
	}

	.drafts-list {
		display: grid;
		gap: 0.6rem;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	.draft-row {
		display: flex;
		align-items: flex-start;
		gap: 0.4rem;
		padding: 0.7rem 0.6rem 0.7rem 0.85rem;
		border: 1px solid var(--kagari-line);
	}

	.draft-open {
		display: grid;
		flex: 1;
		min-width: 0;
		gap: 0.35rem;
		color: inherit;
		text-decoration: none;
	}

	.draft-meta {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		min-width: 0;
	}

	.draft-avatars {
		display: flex;
	}

	.draft-avatar {
		width: 1.4rem;
		height: 1.4rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.draft-avatar + .draft-avatar {
		margin-left: -0.35rem;
	}

	.draft-time {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.78rem;
	}

	.draft-spoiler {
		font-size: 0.85rem;
		font-weight: 700;
	}

	.draft-text {
		display: -webkit-box;
		overflow: hidden;
		font-size: 0.9rem;
		line-height: 1.45;
		white-space: pre-wrap;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 4;
		line-clamp: 4;
	}

	.draft-media {
		display: inline-flex;
		align-items: center;
		gap: 0.3rem;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.78rem;
	}

	.delete-title {
		font-weight: 700;
	}
</style>
