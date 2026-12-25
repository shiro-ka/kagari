<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FeedRow from '$lib/components/feed/FeedRow.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { appHref } from '$lib/routing';
	import { formatMicroBlogKey, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariStarterPackPresenterController } from '@flare/web-presenters/kagariStarterPack.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const packUri = $derived(page.params.packUri ?? '');
	const pack = useReactiveRetainedPresenter(
		() => `starter-pack:${JSON.stringify([routeAccountKey, packUri])}`,
		() => createKagariStarterPackPresenterController(parseMicroBlogKey(routeAccountKey), packUri)
	);
	const detail = $derived(pack.detail.type === 'Success' ? pack.detail.data : null);

	let tab = $state<'members' | 'feeds'>('members');
	let failed = $state(false);
	let confirmDialog = $state<HTMLDialogElement | null>(null);

	function accountPath(path: string): string {
		return appHref(`/${encodeURIComponent(routeAccountKey)}${path}`);
	}

	function follow(key: string) {
		failed = false;
		pack.follow(key, (failures) => {
			if (failures > 0) failed = true;
		});
	}

	function followAll() {
		confirmDialog?.close();
		failed = false;
		pack.followAll((failures) => {
			if (failures > 0) failed = true;
		});
	}
</script>

<svelte:head>
	<title>{detail?.name || m.kagariStarterPackTitle()} | kagari</title>
</svelte:head>

<div class="starter-pack-page bg-base-200">
	<AppTopBar title={detail?.name || m.kagariStarterPackTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	{#if pack.detail.type === 'Loading'}
		<div class="starter-pack-state"><span class="loading loading-spinner loading-md"></span></div>
	{:else if pack.detail.type === 'Error' || !detail}
		<div class="starter-pack-state">
			<div class="alert alert-error">
				<span>{m.kagariStarterPackFailed()}</span>
				<button class="btn btn-sm" type="button" onclick={() => pack.refresh()}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else}
		<div class="starter-pack-header bg-base-100">
			<span class="starter-pack-name">{detail.name}</span>
			<span class="starter-pack-by">
				{m.kagariStarterPackBy({ name: detail.creator.name.innerText || detail.creator.handle.display })}
			</span>
			{#if detail.description}
				<p class="starter-pack-description">{detail.description}</p>
			{/if}
			{#if pack.notFollowingCount > 0}
				<button class="btn btn-primary btn-sm starter-pack-follow-all" type="button" onclick={() => confirmDialog?.showModal()}>
					{m.kagariStarterPackFollowAll()}
				</button>
			{/if}
			{#if failed}
				<div class="alert alert-warning"><span>{m.kagariStarterPackFollowFailed()}</span></div>
			{/if}
		</div>

		<div role="tablist" class="tabs tabs-border bg-base-100 starter-pack-tabs">
			<button
				role="tab"
				class="tab"
				class:tab-active={tab === 'members'}
				type="button"
				aria-selected={tab === 'members'}
				onclick={() => (tab = 'members')}
			>
				{m.kagariStarterPackMembers({ count: detail.members.length })}
			</button>
			<button
				role="tab"
				class="tab"
				class:tab-active={tab === 'feeds'}
				type="button"
				aria-selected={tab === 'feeds'}
				onclick={() => (tab = 'feeds')}
			>
				{m.kagariStarterPackFeeds({ count: detail.feeds.length })}
			</button>
		</div>

		<div class="starter-pack-content">
			{#if tab === 'members'}
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each detail.members as member (formatMicroBlogKey(member.profile.key))}
						{@const key = formatMicroBlogKey(member.profile.key)}
						<li class="list-row starter-pack-row">
							<a class="starter-pack-member" href={accountPath(`/profile/${encodeURIComponent(key)}`)}>
								{#if member.profile.avatar}
									<img class="starter-pack-avatar" src={member.profile.avatar.url} alt="" loading="lazy" />
								{:else}
									<span class="starter-pack-avatar bg-base-300"></span>
								{/if}
								<span class="starter-pack-copy">
									<span class="starter-pack-member-name">
										{member.profile.name.innerText || member.profile.handle.display}
									</span>
									<span class="starter-pack-handle">{member.profile.handle.display}</span>
									{#if member.profile.description?.innerText}
										<span class="starter-pack-bio">{member.profile.description.innerText}</span>
									{/if}
								</span>
							</a>
							<div class="starter-pack-action">
								{#if member.following || pack.followedKeys.includes(key)}
									<button class="btn btn-sm" type="button" disabled>{m.kagariStarterPackFollowing()}</button>
								{:else if pack.followingKeys.includes(key)}
									<button class="btn btn-sm" type="button" disabled>
										<span class="loading loading-spinner loading-xs"></span>
									</button>
								{:else}
									<button class="btn btn-sm btn-primary" type="button" onclick={() => follow(key)}>
										{m.kagariStarterPackFollow()}
									</button>
								{/if}
							</div>
						</li>
					{/each}
				</ul>
			{:else}
				<ul class="list rounded-box border border-kagari-line bg-base-100">
					{#each detail.feeds as feed (feed.id)}
						<li class="list-row starter-pack-row">
							<FeedRow {feed} href={accountPath(`/feeds/${encodeURIComponent(feed.id)}`)} />
						</li>
					{/each}
				</ul>
			{/if}
		</div>
	{/if}
</div>

<dialog class="modal" bind:this={confirmDialog}>
	<div class="modal-box">
		<p class="starter-pack-dialog-title">{m.kagariStarterPackFollowAllConfirm({ count: pack.notFollowingCount })}</p>
		<div class="modal-action">
			<button class="btn" type="button" onclick={() => confirmDialog?.close()}>{m.actionCancel()}</button>
			<button class="btn btn-primary" type="button" onclick={followAll}>{m.kagariStarterPackFollowAll()}</button>
		</div>
	</div>
	<form method="dialog" class="modal-backdrop">
		<button type="submit">{m.actionCancel()}</button>
	</form>
</dialog>

<style>
	.starter-pack-page {
		min-height: 100vh;
	}

	.starter-pack-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 1rem;
	}

	.starter-pack-header {
		display: grid;
		gap: 0.5rem;
		padding: 1rem;
	}

	.starter-pack-name {
		font-size: 1.15rem;
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.starter-pack-by {
		font-size: 0.85rem;
		opacity: 0.6;
	}

	.starter-pack-description {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.starter-pack-follow-all {
		justify-self: start;
	}

	.starter-pack-content {
		padding: 1rem;
	}

	.starter-pack-row {
		display: flex;
		align-items: center;
		padding: 0;
	}

	.starter-pack-member {
		display: flex;
		flex: 1;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
		padding: 0.75rem 1rem;
	}

	.starter-pack-avatar {
		flex: none;
		width: 2.75rem;
		height: 2.75rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.starter-pack-copy {
		display: grid;
		min-width: 0;
	}

	.starter-pack-member-name {
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.starter-pack-handle {
		font-size: 0.8rem;
		opacity: 0.6;
		overflow-wrap: anywhere;
	}

	.starter-pack-bio {
		display: -webkit-box;
		overflow: hidden;
		font-size: 0.85rem;
		opacity: 0.75;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.starter-pack-action {
		flex: none;
		padding-inline-end: 1rem;
	}

	.starter-pack-dialog-title {
		font-weight: 700;
	}
</style>
