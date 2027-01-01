<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { page } from '$app/state';
	import { untrack } from 'svelte';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariContentFiltersPresenterController } from '@flare/web-presenters/kagariContentFilters.svelte';

	const VISIBILITIES = [
		{ value: 'Show', label: () => m.kagariModerationShow() },
		{ value: 'Warn', label: () => m.kagariModerationWarn() },
		{ value: 'Hide', label: () => m.kagariModerationHide() },
	];

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const labelerDid = $derived(page.params.did ?? '');
	const contentFilters = useReactiveRetainedPresenter(
		() => `content-filters:${routeAccountKey}`,
		() => createKagariContentFiltersPresenterController(parseMicroBlogKey(routeAccountKey))
	);
	const filters = $derived(contentFilters.filters);
	const labeler = $derived(
		filters.type === 'Success' ? filters.data.labelers.find((item) => item.did === labelerDid) : undefined
	);

	let failed = $state(false);

	$effect(() => {
		const did = labelerDid;
		if (did) {
			untrack(() => contentFilters.loadLabeler(did));
		}
	});

	function onResult(ok: boolean) {
		failed = !ok;
	}

	function setSubscribed(subscribed: boolean) {
		failed = false;
		contentFilters.setLabelerSubscribed(labelerDid, subscribed, onResult);
	}

	function setVisibility(identifier: string, visibility: string) {
		failed = false;
		contentFilters.setLabelerLabelVisibility(labelerDid, identifier, visibility, onResult);
	}
</script>

<svelte:head>
	<title>{labeler?.name ?? m.kagariLabelerTitle()} | kagari</title>
</svelte:head>

<div class="labeler-page bg-base-200">
	<AppTopBar title={labeler?.name ?? m.kagariLabelerTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="labeler-content">
		{#if filters.type === 'Error' || (!labeler && contentFilters.labelerFailed)}
			<div class="alert alert-error">
				<span>{m.kagariLoadFailed()}</span>
				<button class="btn btn-ghost btn-sm" type="button" onclick={() => contentFilters.retry()}>{m.actionRetry()}</button>
			</div>
		{:else if !labeler}
			<div class="labeler-state"><span class="loading loading-spinner loading-md"></span></div>
		{:else}
			<div class="labeler-profile rounded-box border border-kagari-line bg-base-100">
				{#if labeler.avatar}
					<img class="labeler-avatar" src={labeler.avatar} alt="" />
				{:else}
					<span class="labeler-avatar labeler-avatar-icon"><FaIcon name="Moderation" size={22} /></span>
				{/if}
				<span class="labeler-copy">
					<span class="labeler-name">{labeler.name}</span>
					<span class="labeler-muted">@{labeler.handle}</span>
				</span>
				{#if labeler.description}
					<p class="labeler-description">{labeler.description}</p>
				{/if}
				<div class="labeler-action">
					{#if labeler.fixed}
						<span class="labeler-muted">{m.kagariLabelerFixed()}</span>
					{:else if labeler.subscribed}
						<button class="btn btn-sm" type="button" disabled={contentFilters.saving} onclick={() => setSubscribed(false)}>
							{m.kagariLabelerUnsubscribe()}
						</button>
					{:else}
						<button
							class="btn btn-sm btn-primary"
							type="button"
							disabled={contentFilters.saving}
							onclick={() => setSubscribed(true)}
						>
							{m.kagariLabelerSubscribe()}
						</button>
					{/if}
				</div>
			</div>

			<h2 class="labeler-heading">{m.kagariLabelerLabels()}</h2>
			{#if labeler.labels.length === 0}
				<p class="labeler-note">{m.kagariLabelerNoLabels()}</p>
			{:else}
				{#if !labeler.subscribed}
					<p class="labeler-note">{m.kagariLabelerSubscribeFirst()}</p>
				{/if}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{#each labeler.labels as label (label.identifier)}
						<div class="list-row labeler-label">
							<span class="labeler-copy">
								<span class="labeler-title">{label.name}</span>
								{#if label.description}
									<span class="labeler-muted">{label.description}</span>
								{/if}
								{#if label.lockedByAdult}
									<span class="labeler-muted">{m.kagariLabelerAdultLocked()}</span>
								{/if}
							</span>
							<div class="join">
								{#each VISIBILITIES as item (item.value)}
									<button
										class="btn btn-sm join-item"
										class:btn-primary={label.visibility === item.value}
										type="button"
										aria-pressed={label.visibility === item.value}
										disabled={!labeler.subscribed || label.lockedByAdult || contentFilters.saving}
										onclick={() => setVisibility(label.identifier, item.value)}
									>
										{item.label()}
									</button>
								{/each}
							</div>
						</div>
					{/each}
				</div>
			{/if}
			{#if failed}
				<p class="text-error" role="alert">{m.kagariModerationFailed()}</p>
			{/if}
		{/if}
	</div>
</div>

<style>
	.labeler-page {
		min-height: 100vh;
	}

	.labeler-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.labeler-state {
		display: grid;
		place-items: center;
		padding: 2rem;
	}

	.labeler-profile {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr);
		align-items: center;
		gap: 0.75rem;
		padding: 1rem;
	}

	.labeler-avatar {
		width: 3.5rem;
		height: 3.5rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.labeler-avatar-icon {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		background: color-mix(in oklab, var(--color-primary) 22%, var(--color-base-100));
		color: var(--color-primary);
	}

	.labeler-description,
	.labeler-action {
		grid-column: 1 / -1;
	}

	.labeler-description {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
		font-size: 0.9rem;
	}

	.labeler-copy {
		display: grid;
		gap: 0.15rem;
		min-width: 0;
	}

	.labeler-name {
		font-size: 1.1rem;
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.labeler-title {
		font-weight: 600;
	}

	.labeler-muted {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
		overflow-wrap: anywhere;
	}

	.labeler-heading {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.74rem;
		font-weight: 700;
		letter-spacing: 0;
		text-transform: uppercase;
	}

	.labeler-note {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}

	.labeler-label {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: 0.5rem;
	}
</style>
