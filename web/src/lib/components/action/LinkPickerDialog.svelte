<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import PlatformIcon from '$lib/components/PlatformIcon.svelte';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { formatMicroBlogKey } from '$lib/routeKeys';
	import { createAccountsPresenter, type AccountsStateAccountItem } from '@flare/web-presenters/accounts.svelte';
	import { createKagariLinkPickerPresenter } from '@flare/web-presenters/kagariLinkPicker.svelte';

	let { routeUrl, onClose }: { routeUrl: string; onClose: () => void } = $props();

	const deepLink = useDeepLink();
	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	).searchParams.get('url') ?? '';
	const picker = createKagariLinkPickerPresenter(
		url,
		(route) => {
			onClose();
			deepLink.openRoute(route);
		},
		(link) => {
			onClose();
			deepLink.openLink(link);
		}
	);
	const accountsPresenter = createAccountsPresenter();

	let saveDefault = $state(false);

	const accountKeys = $derived(picker.accountKeys);
	const accountItems = $derived.by(() => {
		const accounts = accountsPresenter.accounts;
		if (accounts.type !== 'Success' || accountKeys.type !== 'Success') return null;
		const byKey = new Map<string, AccountsStateAccountItem>();
		for (const item of accounts.data) byKey.set(formatMicroBlogKey(item.account.accountKey), item);
		return accountKeys.data.map((key) => ({ key, item: byKey.get(key) ?? null }));
	});
</script>

<dialog class="modal" use:modal={onClose} aria-labelledby="link-picker-title">
	<div class="modal-box max-w-sm rounded-box link-picker">
		<h2 class="text-lg font-bold" id="link-picker-title">{m.kagariLinkPickerTitle()}</h2>
		<p class="link-picker-message">{m.kagariLinkPickerMessage()}</p>
		<p class="link-picker-url">{url}</p>
		{#if accountItems === null}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{:else}
			<div class="link-picker-list">
				{#each accountItems as { key, item } (key)}
					<button class="btn btn-ghost link-picker-account" type="button" onclick={() => picker.open(key, saveDefault)}>
						{#if item?.profile.type === 'Success'}
							<UserDisplay user={item.profile.data} variant="account" clickable={false} />
						{:else}
							{#if item}
								<PlatformIcon icon={item.account.platformIcon} size={18} />
							{/if}
							<span>{key}</span>
						{/if}
					</button>
				{/each}
			</div>
		{/if}
		<label class="link-picker-check">
			<input class="checkbox checkbox-sm" type="checkbox" bind:checked={saveDefault} />
			<span>{m.kagariLinkPickerSaveDefault()}</span>
		</label>
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			<button class="btn btn-primary" type="button" onclick={() => picker.openBrowser(saveDefault)}>
				{m.kagariLinkPickerBrowser()}
			</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>

<style>
	.link-picker {
		display: grid;
		gap: 0.75rem;
	}

	.link-picker-message {
		font-size: 0.9rem;
	}

	.link-picker-url {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
		overflow-wrap: anywhere;
	}

	.link-picker-list {
		display: grid;
		gap: 0.25rem;
	}

	.link-picker-account {
		justify-content: flex-start;
		height: auto;
		min-height: 3rem;
		padding-block: 0.4rem;
		text-align: start;
		font-weight: 400;
	}

	.link-picker-check {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		font-size: 0.9rem;
	}
</style>
