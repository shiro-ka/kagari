<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { appHref } from '$lib/routing';
	import { createKagariContentFiltersPresenterController } from '@flare/web-presenters/kagariContentFilters.svelte';
	import { createKagariModListsPresenterController } from '@flare/web-presenters/kagariModLists.svelte';
	import { onMount } from 'svelte';

	type Section = 'labels' | 'mutes' | 'lists' | 'labelers';

	let { section }: { section: Section } = $props();

	const title = $derived(
		{
			labels: m.kagariSetHideLabels(),
			mutes: m.kagariModerationSectionMute(),
			lists: m.kagariModerationSectionModLists(),
			labelers: m.kagariModerationSectionLabelers(),
		}[section]
	);

	const LABELS: Record<string, { title: () => string; description: () => string }> = {
		porn: { title: () => m.kagariModerationLabelPorn(), description: () => m.kagariModerationLabelPornDesc() },
		sexual: { title: () => m.kagariModerationLabelSexual(), description: () => m.kagariModerationLabelSexualDesc() },
		'graphic-media': {
			title: () => m.kagariModerationLabelGraphicMedia(),
			description: () => m.kagariModerationLabelGraphicMediaDesc(),
		},
		nudity: { title: () => m.kagariModerationLabelNudity(), description: () => m.kagariModerationLabelNudityDesc() },
	};

	const VISIBILITIES = [
		{ value: 'Show', label: () => m.kagariModerationShow() },
		{ value: 'Warn', label: () => m.kagariModerationWarn() },
		{ value: 'Hide', label: () => m.kagariModerationHide() },
	];

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const accountPath = $derived(`/${encodeURIComponent(routeAccountKey)}`);
	const contentFilters = useReactiveRetainedPresenter(
		() => `content-filters:${routeAccountKey}`,
		() => createKagariContentFiltersPresenterController(parseMicroBlogKey(routeAccountKey))
	);
	const filters = $derived(contentFilters.filters);
	const modLists = useReactiveRetainedPresenter(
		() => `mod-lists:${routeAccountKey}`,
		() => createKagariModListsPresenterController(parseMicroBlogKey(routeAccountKey))
	);

	onMount(() => modLists.refresh());

	let failed = $state(false);

	function onResult(ok: boolean) {
		failed = !ok;
	}

	function setAdult(event: Event) {
		const input = event.currentTarget as HTMLInputElement;
		const enabled = input.checked;
		failed = false;
		contentFilters.setAdultContentEnabled(enabled, (ok) => {
			onResult(ok);
			if (!ok) input.checked = !enabled;
		});
	}

	function setVisibility(value: string, visibility: string) {
		failed = false;
		contentFilters.setLabelVisibility(value, visibility, onResult);
	}
</script>

<svelte:head>
	<title>{title} | kagari</title>
</svelte:head>

<div class="moderation-page bg-base-200">
	<AppTopBar {title}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="moderation-content">
		{#if section === 'mutes'}
			<ul class="menu w-full rounded-box border border-kagari-line bg-base-100">
				<li>
					<a href={appHref(`${accountPath}/mute-words`)}>
						<FaIcon name="Mute" size={14} />{m.kagariMuteWordsTitle()}
					</a>
				</li>
				<li>
					<a href={appHref(`${accountPath}/muted`)}>
						<FaIcon name="Mute" size={14} />{m.kagariModerationMutedTitle()}
					</a>
				</li>
				<li>
					<a href={appHref(`${accountPath}/blocked`)}>
						<FaIcon name="Block" size={14} />{m.kagariModerationBlockedTitle()}
					</a>
				</li>
			</ul>
		{:else if section === 'lists'}
			{#if modLists.lists.type === 'Loading'}
				<div class="moderation-state"><span class="loading loading-spinner loading-md"></span></div>
			{:else if modLists.lists.type === 'Error'}
				<div class="alert alert-error">
					<span>{m.kagariLoadFailed()}</span>
					<button class="btn btn-ghost btn-sm" type="button" onclick={() => modLists.refresh()}>{m.actionRetry()}</button>
				</div>
			{:else if modLists.lists.data.length === 0}
				<p class="moderation-note">{m.kagariModerationModListsEmpty()}</p>
			{:else}
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each modLists.lists.data as list (list.uri)}
						<li>
							<a class="list-row moderation-labeler" href={appHref(`${accountPath}/modlist/${encodeURIComponent(list.uri)}`)}>
								{#if list.avatar}
									<img class="moderation-avatar" src={list.avatar} alt="" loading="lazy" />
								{:else}
									<span class="moderation-avatar bg-base-300"></span>
								{/if}
								<span class="moderation-copy">
									<span class="moderation-title">{list.name}</span>
									<span class="moderation-description">
										@{list.creatorHandle}
										{#if list.muted}· {m.kagariModListMuted()}{/if}
										{#if list.blocked}· {m.kagariModListBlocked()}{/if}
									</span>
								</span>
							</a>
						</li>
					{/each}
				</ul>
			{/if}
		{:else if section === 'labelers'}
			{#if filters.type === 'Success'}
				<p class="moderation-note">{m.kagariModerationLabelersNote()}</p>
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each filters.data.labelers.filter((labeler) => labeler.subscribed) as labeler (labeler.did)}
						<li>
							<a class="list-row moderation-labeler" href={appHref(`${accountPath}/labeler/${encodeURIComponent(labeler.did)}`)}>
								{#if labeler.avatar}
									<img class="moderation-avatar" src={labeler.avatar} alt="" loading="lazy" />
								{:else}
									<span class="moderation-avatar moderation-avatar-icon"><FaIcon name="Moderation" size={16} /></span>
								{/if}
								<span class="moderation-copy">
									<span class="moderation-title">{labeler.name}</span>
									<span class="moderation-description">@{labeler.handle}</span>
								</span>
							</a>
						</li>
					{/each}
				</ul>
			{/if}
		{:else if section === 'labels'}
			<p class="moderation-note">{m.kagariModerationFiltersNote()}</p>
			{#if filters.type === 'Loading'}
				<div class="moderation-state"><span class="loading loading-spinner loading-md"></span></div>
			{:else if filters.type === 'Error'}
				<div class="alert alert-error">
					<span>{m.kagariLoadFailed()}</span>
					<button class="btn btn-ghost btn-sm" type="button" onclick={() => contentFilters.retry()}>{m.actionRetry()}</button>
				</div>
			{:else}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					<label class="list-row moderation-row">
						<span class="moderation-copy">
							<span class="moderation-title">{m.kagariModerationAdult()}</span>
							{#if !filters.data.adultContentEnabled}
								<span class="moderation-description">{m.kagariModerationAdultOff()}</span>
							{/if}
						</span>
						<input
							class="toggle toggle-primary"
							type="checkbox"
							checked={filters.data.adultContentEnabled}
							disabled={contentFilters.saving}
							onchange={setAdult}
						/>
					</label>
					{#each filters.data.labels as label (label.value)}
						<div class="list-row moderation-label">
							<span class="moderation-copy">
								<span class="moderation-title">{LABELS[label.value]?.title() ?? label.value}</span>
								<span class="moderation-description">{LABELS[label.value]?.description() ?? ''}</span>
							</span>
							<div class="join">
								{#each VISIBILITIES as item (item.value)}
									<button
										class="btn btn-sm join-item"
										class:btn-primary={label.visibility === item.value}
										type="button"
										aria-pressed={label.visibility === item.value}
										disabled={label.lockedByAdult || contentFilters.saving}
										onclick={() => setVisibility(label.value, item.value)}
									>
										{item.label()}
									</button>
								{/each}
							</div>
						</div>
					{/each}
				</div>
				{#if failed}
					<p class="text-error" role="alert">{m.kagariModerationFailed()}</p>
				{/if}
			{/if}
		{/if}
	</div>
</div>

<style>
	.moderation-page {
		min-height: 100vh;
	}

	.moderation-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.moderation-note {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}

	.moderation-state {
		display: grid;
		place-items: center;
		padding: 2rem;
	}

	.moderation-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		cursor: pointer;
	}

	.moderation-label {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: 0.5rem;
	}

	.moderation-copy {
		display: grid;
		gap: 0.15rem;
		min-width: 0;
	}

	.moderation-labeler {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr);
		align-items: center;
		gap: 0.75rem;
	}

	.moderation-avatar {
		width: 2.5rem;
		height: 2.5rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.moderation-avatar-icon {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		background: color-mix(in oklab, var(--color-primary) 22%, var(--color-base-100));
		color: var(--color-primary);
	}

	.moderation-title {
		font-weight: 600;
	}

	.moderation-description {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}
</style>
