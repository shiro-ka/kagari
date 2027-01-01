<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { formatMicroBlogKey } from '$lib/routeKeys';
	import { appHref } from '$lib/routing';
	import { createAccountsPresenter } from '@flare/web-presenters/accounts.svelte';

	let {
		showSensitive,
		showWarnedLabels,
		expandContentWarning,
		onShowSensitive,
		onExpandContentWarning,
	}: {
		showSensitive: boolean;
		showWarnedLabels: boolean;
		expandContentWarning: boolean;
		onShowSensitive: (value: boolean) => void;
		onExpandContentWarning: (value: boolean) => void;
	} = $props();

	const accountsPresenter = createAccountsPresenter();
	const blueskyAccounts = $derived(
		accountsPresenter.accounts.type === 'Success'
			? accountsPresenter.accounts.data.filter((item) => item.account.platformId === 'Bluesky')
			: []
	);
	const showsWarned = $derived(showSensitive && showWarnedLabels);
	const rows = $derived([
		{ label: m.kagariSetSensitiveOthers(), value: showSensitive ? m.kagariSetSensitiveShow() : m.kagariSetSensitiveCover() },
		{ label: m.kagariSetSensitiveWarned(), value: showsWarned ? m.kagariSetSensitiveShow() : m.kagariSetSensitiveCover() },
		{ label: m.kagariSetSensitiveHidden(), value: m.kagariSetSensitiveNever() },
	]);
</script>

<section class="settings-group">
	<h2 class="group-title">{m.kagariSetHidePosts()}</h2>
	<div class="list rounded-box border border-kagari-line bg-base-100">
		<div class="sensitive-media">
			<span class="setting-title">{m.kagariSetSensitive()}</span>
			<div class="join">
				<button
					class="btn btn-sm join-item"
					class:btn-primary={!showSensitive}
					type="button"
					aria-pressed={!showSensitive}
					onclick={() => onShowSensitive(false)}
				>
					{m.kagariSetSensitiveCover()}
				</button>
				<button
					class="btn btn-sm join-item"
					class:btn-primary={showsWarned}
					type="button"
					aria-pressed={showsWarned}
					onclick={() => onShowSensitive(true)}
				>
					{m.kagariSetSensitiveShow()}
				</button>
			</div>
			<dl class="sensitive-rows">
				{#each rows as row (row.label)}
					<div><dt>{row.label}</dt><dd>{row.value}</dd></div>
				{/each}
			</dl>
		</div>
		<label class="list-row setting-row">
			<span class="setting-title">{m.kagariSetContentWarning()}</span>
			<input
				class="toggle toggle-sm"
				type="checkbox"
				checked={expandContentWarning}
				onchange={(event) => onExpandContentWarning(event.currentTarget.checked)}
			/>
		</label>
	</div>
</section>

<section class="settings-group">
	<h2 class="group-title">{m.kagariSetHideWordsGroup()}</h2>
	<div class="list rounded-box border border-kagari-line bg-base-100">
		{@render LinkRow(m.kagariSetHideWords(), m.kagariSetHideWordsDesc(), '/settings/local-filter')}
	</div>
</section>

{#each blueskyAccounts as item, index (formatMicroBlogKey(item.account.accountKey))}
	{@const base = `/${encodeURIComponent(formatMicroBlogKey(item.account.accountKey))}/moderation`}
	<section class="settings-group">
		{#if index === 0}<h2 class="group-title">{m.kagariSetHideBluesky()}</h2>{/if}
		{#if blueskyAccounts.length > 1 && item.profile.type === 'Success'}
			<p class="setting-description">{item.profile.data.handle.display}</p>
		{/if}
		<div class="list rounded-box border border-kagari-line bg-base-100">
			{@render LinkRow(m.kagariSetHideLabels(), m.kagariSetHideLabelsDesc(), `${base}/labels`)}
			{@render LinkRow(m.kagariModerationSectionMute(), m.kagariSetHideMutesDesc(), `${base}/mutes`)}
			{@render LinkRow(m.kagariModerationSectionModLists(), '', `${base}/lists`)}
			{@render LinkRow(m.kagariModerationSectionLabelers(), '', `${base}/labelers`)}
		</div>
	</section>
{/each}

{#snippet LinkRow(title: string, description: string, href: string)}
	<a class="list-row setting-row" href={appHref(href)}>
		<span class="setting-copy">
			<span class="setting-title">{title}</span>
			{#if description}<span class="setting-description">{description}</span>{/if}
		</span>
		<FaIcon name="ChevronRight" size={12} />
	</a>
{/snippet}

<style>
	.settings-group {
		display: grid;
		gap: 0.45rem;
		min-width: 0;
	}

	.group-title {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.8rem;
		font-weight: 700;
	}

	.sensitive-media {
		display: grid;
		gap: 0.7rem;
		padding: 0.9rem 1rem;
		border-bottom: 1px solid var(--kagari-line);
	}

	.sensitive-media .join {
		display: grid;
		grid-template-columns: 1fr 1fr;
	}

	.sensitive-rows {
		display: grid;
		gap: 0.3rem;
		font-size: 0.85rem;
	}

	.sensitive-rows div {
		display: flex;
		justify-content: space-between;
		gap: 0.75rem;
	}

	.sensitive-rows dd,
	.setting-description {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
	}

	.sensitive-rows dd {
		white-space: nowrap;
	}

	.setting-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		min-height: 3.6rem;
		padding: 0.8rem 1rem;
	}

	.setting-copy {
		display: grid;
		gap: 0.18rem;
		min-width: 0;
	}

	.setting-title {
		overflow-wrap: anywhere;
		font-size: 0.96rem;
		font-weight: 650;
		line-height: 1.25;
	}

	.setting-description {
		padding-inline: 0;
		font-size: 0.79rem;
		line-height: 1.3;
	}
</style>
