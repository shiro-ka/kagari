<script lang="ts">
	import { appHref } from '$lib/routing';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { createAccountsPresenter } from '@flare/web-presenters/accounts.svelte';

	type SettingsItem = {
		title: string;
		description: string;
		icon: string;
		status?: string;
		href?: string;
	};

	const environmentSettings = useEnvironmentSettings();
	const accountsPresenter = createAccountsPresenter();
	const accountsState = $derived(accountsPresenter.accounts);
	const appSettingsState = $derived(environmentSettings.appSettings());
	const appVersion = $derived(
		appSettingsState.type === 'Success' ? appSettingsState.data.version : undefined
	);
	const accountCount = $derived(
		accountsState.type === 'Success'
			? accountsState.data.length === 1
				? m.settingsAccountCountOne()
				: m.settingsAccountCountOther({ count: accountsState.data.length })
			: undefined
	);
	const groups = $derived<SettingsItem[][]>([
		[
			{ title: m.settingsAccountsTitle(), description: m.kagariSetAccountsSub(), icon: 'Profile', href: '/settings/accounts', status: accountCount },
		],
		[
			{ title: m.kagariSetLook(), description: m.kagariSetLookSub(), icon: 'Palette', href: '/settings/appearance/look' },
			{ title: m.kagariSetHome(), description: m.kagariSetHomeSub(), icon: 'Home', href: '/settings/appearance/home' },
			{ title: m.kagariSettingsGroupPost(), description: m.kagariSetPostSub(), icon: 'News', href: '/settings/appearance/post' },
			{ title: m.kagariSetButtons(), description: m.kagariSetButtonsSub(), icon: 'Heart', href: '/settings/appearance/buttons' },
			{ title: m.kagariSetMedia(), description: m.kagariSetMediaSubWeb(), icon: 'PhotoFilm', href: '/settings/appearance/media' },
			{ title: m.kagariSetHide(), description: m.kagariSetHideSub(), icon: 'Moderation', href: '/settings/appearance/hide' },
		],
		[
			{ title: m.kagariSetLinks(), description: m.kagariSetLinksSubWeb(), icon: 'Sliders', href: '/settings/appearance/links' },
			{ title: m.kagariSetAi(), description: m.kagariSetAiSub(), icon: 'Translate', href: '/settings/translation' },
		],
		[
			{ title: m.kagariSetData(), description: m.kagariSetDataSub(), icon: 'Database', href: '/settings/storage' },
			{ title: m.settingsAboutTitle(), description: m.kagariSetAboutSub(), icon: 'Info', href: '/settings/about', status: appVersion },
		],
	]);
</script>

<div class="settings-page bg-base-200">
	<AppTopBar title={m.settingsTitle()} />

	<div class="settings-content">
		{#each groups as items, index (index)}
			{@render SettingsList(items)}
		{/each}
	</div>
</div>

{#snippet SettingsList(items: SettingsItem[])}
	<section class="settings-section">
		<div class="list rounded-box border border-kagari-line bg-base-100">
			{#each items as item (item.title)}
				{#if item.href}
					<a class="list-row setting-row" href={appHref(item.href)}>
						{@render SettingsItemContent(item)}
					</a>
				{:else}
					<div class="list-row setting-row">
						{@render SettingsItemContent(item)}
					</div>
				{/if}
			{/each}
		</div>
	</section>
{/snippet}

{#snippet SettingsItemContent(item: SettingsItem)}
	<span class="setting-icon bg-base-200 text-base-content">
		<FaIcon name={item.icon} size={18} />
	</span>
	<span class="setting-copy">
		<span class="setting-title">{item.title}</span>
		<span class="setting-description">{item.description}</span>
	</span>
	<span class="setting-trailing">
		{#if item.status}
			<span class="badge badge-ghost badge-sm">{item.status}</span>
		{/if}
		<FaIcon name="ChevronRight" size={13} />
	</span>
{/snippet}

<style>
	.settings-page {
		min-height: 100vh;
	}

	.settings-content {
		display: grid;
		gap: 1.2rem;
		padding: 1rem;
	}

	.settings-section {
		display: grid;
		gap: 0.45rem;
		min-width: 0;
	}

	.setting-row {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		min-height: 4.35rem;
		padding: 0.8rem 1rem;
	}

	.setting-icon {
		display: grid;
		width: 2.15rem;
		height: 2.15rem;
		place-items: center;
		border-radius: var(--radius-box);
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
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.79rem;
		line-height: 1.3;
		overflow-wrap: anywhere;
	}

	.setting-trailing {
		display: inline-flex;
		align-items: center;
		gap: 0.45rem;
		color: color-mix(in oklab, var(--color-base-content) 42%, transparent);
	}

	@media (max-width: 560px) {
		.setting-row {
			grid-template-columns: auto minmax(0, 1fr);
		}
	}
</style>
