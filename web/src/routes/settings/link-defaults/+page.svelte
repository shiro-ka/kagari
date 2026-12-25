<script lang="ts">
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { formatMicroBlogKey } from '$lib/routeKeys';
	import { createAccountsPresenter } from '@flare/web-presenters/accounts.svelte';
	import { createKagariLinkOpenDefaultsPresenter } from '@flare/web-presenters/kagariLinkOpenDefaults.svelte';

	const defaults = createKagariLinkOpenDefaultsPresenter();
	const accountsPresenter = createAccountsPresenter();
	const targets = $derived(defaults.targets);

	const accountLabels = $derived.by(() => {
		const labels = new Map<string, string>();
		const accounts = accountsPresenter.accounts;
		if (accounts.type !== 'Success') return labels;
		for (const item of accounts.data) {
			const key = formatMicroBlogKey(item.account.accountKey);
			labels.set(key, item.profile.type === 'Success' ? item.profile.data.handle.display : key);
		}
		return labels;
	});

	function select(host: string, event: Event) {
		defaults.select(host, (event.currentTarget as HTMLSelectElement).value);
	}
</script>

<svelte:head>
	<title>{m.kagariLinkOpenDefaultsTitle()} | kagari</title>
</svelte:head>

<div class="link-defaults-page bg-base-200">
	<AppTopBar title={m.kagariLinkOpenDefaultsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="link-defaults-content">
		{#if targets.type === 'Loading'}
			<div class="link-defaults-state"><span class="loading loading-spinner loading-md"></span></div>
		{:else if targets.type === 'Error'}
			<p class="link-defaults-empty">{m.kagariLoadFailed()}</p>
		{:else if targets.data.length === 0}
			<p class="link-defaults-empty">{m.kagariLinkOpenDefaultsEmpty()}</p>
		{:else}
			<div class="list rounded-box border border-kagari-line bg-base-100">
				{#each targets.data as target (target.host)}
					<label class="list-row link-defaults-row">
						<span class="link-defaults-copy">
							<span class="link-defaults-host">{target.host}</span>
							<span class="link-defaults-platform">{target.platformName}</span>
						</span>
						<select class="select select-sm w-48 max-w-full" value={target.selected} onchange={(event) => select(target.host, event)}>
							<option value="ask">{m.kagariLinkOpenDefaultsAsk()}</option>
							<option value="browser">{m.kagariLinkPickerBrowser()}</option>
							{#each target.accountKeys as key (key)}
								<option value={key}>{accountLabels.get(key) ?? key}</option>
							{/each}
						</select>
					</label>
				{/each}
			</div>
		{/if}
	</div>
</div>

<style>
	.link-defaults-page {
		min-height: 100vh;
	}

	.link-defaults-content {
		display: grid;
		gap: 1rem;
		padding: 1rem;
	}

	.link-defaults-state {
		display: grid;
		place-items: center;
		padding: 2rem;
	}

	.link-defaults-empty {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 56%, transparent);
		font-size: 0.9rem;
	}

	.link-defaults-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
	}

	.link-defaults-copy {
		display: grid;
		gap: 0.15rem;
		min-width: 0;
	}

	.link-defaults-host {
		font-weight: 600;
		overflow-wrap: anywhere;
	}

	.link-defaults-platform {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}
</style>
