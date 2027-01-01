<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { kagariSearchKindLabel } from '$lib/search/searchKind';
	import {
		createKagariSearchTabsEditPresenter,
		type KagariWebSearchAccount,
	} from '@flare/web-presenters/kagariSearchTabsEdit.svelte';

	const edit = createKagariSearchTabsEditPresenter();

	let showAddDialog = $state(false);
	const addableAccounts = $derived(edit.accounts.filter((account) => account.addableKinds.length > 0));

	function addTab(account: KagariWebSearchAccount, kind: KagariWebSearchAccount['addableKinds'][number]): void {
		edit.add(account.profile.key, kind);
		showAddDialog = false;
	}
</script>

<svelte:head>
	<title>{m.kagariSearchTabsTitle()} | kagari</title>
</svelte:head>

<div class="search-tabs-page bg-base-200">
	<AppTopBar title={m.kagariSearchTabsTitle()}>
		{#snippet start()}
			<AppBackButton />
		{/snippet}

		{#snippet end()}
			<div class="toolbar-actions">
				<button
					class="btn btn-ghost btn-sm rounded-box"
					type="button"
					disabled={!edit.loaded || addableAccounts.length === 0}
					onclick={() => {
						showAddDialog = true;
					}}
				>
					<FaIcon name="Plus" size={14} />
					<span>{m.kagariSearchTabsAdd()}</span>
				</button>
				<button
					class="btn btn-primary btn-sm rounded-box"
					type="button"
					disabled={!edit.loaded || !edit.dirty}
					onclick={() => edit.save()}
				>
					<FaIcon name="FloppyDisk" size={14} />
					<span>{m.tabSettingsSave()}</span>
				</button>
			</div>
		{/snippet}
	</AppTopBar>

	<div class="search-tabs-content">
		{#if !edit.loaded}
			<section class="settings-section">
				<div class="list rounded-box border border-kagari-line bg-base-100">
					<div class="list-row tab-row">
						<div class="skeleton h-9 w-9 rounded-box"></div>
						<div class="grid gap-2">
							<div class="skeleton h-4 w-32"></div>
							<div class="skeleton h-3 w-52"></div>
						</div>
					</div>
				</div>
			</section>
		{:else}
			{#if edit.tabs.length >= 2}
				<section class="settings-section">
					<div class="list rounded-box border border-kagari-line bg-base-100">
						<label class="list-row tab-row">
							<span class="setting-icon bg-base-200 text-base-content">
								<FaIcon name="Rss" size={18} />
							</span>
							<span class="setting-copy">
								<span class="setting-title">{m.kagariSearchMixedTabSetting()}</span>
								<span class="setting-description">{m.kagariSearchMixedTabSettingDescription()}</span>
							</span>
							<input
								class="toggle toggle-primary"
								type="checkbox"
								checked={edit.mixedTabEnabled}
								onchange={(event) => edit.setMixedTabEnabled(event.currentTarget.checked)}
							/>
						</label>
					</div>
				</section>
			{/if}

			<section class="settings-section" aria-label={m.kagariSearchTabsTitle()}>
				<h2 class="section-title">{m.kagariSearchTabsTitle()}</h2>
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{#if edit.tabs.length === 0}
						<div class="list-row tab-row">
							<span class="setting-copy">
								<span class="setting-title">{m.kagariSearchTabsEmpty()}</span>
							</span>
						</div>
					{:else}
						{#each edit.tabs as tab, index (tab.key)}
							<div class="list-row tab-row">
								<img class="setting-avatar" src={tab.profile?.avatar?.url} alt="" />
								<span class="setting-copy">
									<span class="setting-title">{kagariSearchKindLabel(tab.kind)}</span>
									<span class="setting-description">{tab.profile?.handle.display ?? ''}</span>
								</span>
								<span class="tab-actions">
									{#if tab.canMix && edit.mixedTabEnabled && edit.tabs.length >= 2}
										<label class="mixed-toggle" title={m.kagariSearchMixedShowDescription()}>
											<span>{m.kagariSearchMixedShow()}</span>
											<input
												class="toggle toggle-primary toggle-sm"
												type="checkbox"
												checked={tab.mixed}
												onchange={(event) => edit.setMixed(index, event.currentTarget.checked)}
											/>
										</label>
									{/if}
									<button
										class="btn btn-ghost btn-square btn-sm rounded-box"
										type="button"
										disabled={index === 0}
										aria-label={m.tabSettingsMoveUp()}
										title={m.tabSettingsMoveUp()}
										onclick={() => edit.move(index, index - 1)}
									>
										<FaIcon name="ChevronUp" size={13} />
									</button>
									<button
										class="btn btn-ghost btn-square btn-sm rounded-box"
										type="button"
										disabled={index === edit.tabs.length - 1}
										aria-label={m.tabSettingsMoveDown()}
										title={m.tabSettingsMoveDown()}
										onclick={() => edit.move(index, index + 1)}
									>
										<FaIcon name="ChevronDown" size={13} />
									</button>
									<button
										class="btn btn-ghost btn-square btn-sm rounded-box text-error"
										type="button"
										aria-label={m.tabSettingsDelete()}
										title={m.tabSettingsDelete()}
										onclick={() => edit.remove(index)}
									>
										<FaIcon name="Delete" size={14} />
									</button>
								</span>
							</div>
						{/each}
					{/if}
				</div>
			</section>
		{/if}
	</div>
</div>

{#if showAddDialog}
	<dialog class="modal" use:modal={() => (showAddDialog = false)}>
		<div class="modal-box add-sheet">
			<header class="add-sheet-header">
				<button
					class="btn btn-ghost btn-square btn-sm rounded-box"
					type="button"
					aria-label={m.close()}
					onclick={() => {
						showAddDialog = false;
					}}
				>
					<FaIcon name="Close" size={14} />
				</button>
				<h3>{m.kagariSearchTabsAdd()}</h3>
				<span class="add-sheet-spacer"></span>
			</header>
			<div class="add-sheet-list">
				{#each addableAccounts as account (account.profile.key.host + ':' + account.profile.key.id)}
					<div class="add-account">
						<div class="add-account-name">
							<img class="setting-avatar" src={account.profile.avatar?.url} alt="" />
							<span>{account.profile.handle.display}</span>
						</div>
						<div class="add-kinds">
							{#each account.addableKinds as kind (kind)}
								<button class="btn btn-outline btn-sm rounded-box" type="button" onclick={() => addTab(account, kind)}>
									<FaIcon name="Plus" size={12} />
									<span>{kagariSearchKindLabel(kind)}</span>
								</button>
							{/each}
						</div>
					</div>
				{/each}
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			aria-label={m.close()}
			onclick={() => {
				showAddDialog = false;
			}}
		></button>
	</dialog>
{/if}

<style>
	.search-tabs-page {
		min-height: 100vh;
	}

	.toolbar-actions {
		display: inline-flex;
		align-items: center;
		gap: 0.3rem;
	}

	.search-tabs-content {
		display: grid;
		gap: 1.2rem;
		padding: 1rem;
	}

	.settings-section {
		display: grid;
		gap: 0.45rem;
		min-width: 0;
	}

	.section-title {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.74rem;
		font-weight: 700;
		letter-spacing: 0;
		text-transform: uppercase;
	}

	.tab-row {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		min-height: 4.1rem;
		padding: 0.8rem 1rem;
		text-align: start;
	}

	.setting-icon {
		display: grid;
		width: 2.15rem;
		height: 2.15rem;
		place-items: center;
		overflow: hidden;
		border-radius: var(--radius-box);
	}

	.setting-avatar {
		width: 2.15rem;
		height: 2.15rem;
		flex: 0 0 auto;
		border-radius: 999px;
		object-fit: cover;
		background: var(--color-base-300);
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

	.tab-actions {
		display: inline-flex;
		align-items: center;
		gap: 0.1rem;
	}

	.mixed-toggle {
		display: inline-flex;
		align-items: center;
		gap: 0.4rem;
		margin-right: 0.4rem;
		font-size: 0.78rem;
		white-space: nowrap;
		cursor: pointer;
	}

	.add-sheet {
		display: flex;
		flex-direction: column;
		width: min(36rem, calc(100vw - 1rem));
		max-height: min(82dvh, 40rem);
		padding: 0;
	}

	.add-sheet-header {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.5rem;
		padding: 0.6rem 0.75rem;
		border-bottom: 1px solid var(--kagari-line);
	}

	.add-sheet-header h3 {
		margin: 0;
		text-align: center;
		font-size: 1rem;
		font-weight: 700;
	}

	.add-sheet-spacer {
		width: 2rem;
	}

	.add-sheet-list {
		display: grid;
		gap: 0.25rem;
		overflow-y: auto;
		padding: 0.5rem 0.75rem 0.9rem;
	}

	.add-account {
		display: grid;
		gap: 0.5rem;
		padding: 0.6rem 0.25rem;
	}

	.add-account + .add-account {
		border-top: 1px solid var(--kagari-line);
	}

	.add-account-name {
		display: flex;
		min-width: 0;
		align-items: center;
		gap: 0.6rem;
		font-weight: 650;
	}

	.add-account-name .setting-avatar {
		width: 1.6rem;
		height: 1.6rem;
	}

	.add-kinds {
		display: flex;
		flex-wrap: wrap;
		gap: 0.4rem;
	}

	@media (max-width: 560px) {
		.tab-row {
			grid-template-columns: auto minmax(0, 1fr);
		}

		.tab-actions {
			grid-column: 2;
			grid-row: 2;
			justify-self: start;
		}
	}
</style>
