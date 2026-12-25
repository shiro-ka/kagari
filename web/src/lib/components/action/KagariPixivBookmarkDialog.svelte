<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariPixivBookmarkPresenter } from '@flare/web-presenters/kagariPixivBookmark.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Detail = { isBookmarked: boolean; isPrivate: boolean; tags: { name: string; isRegistered: boolean }[] };
	type TagSelection = { name: string; selected: boolean };

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const presenter = createKagariPixivBookmarkPresenter(
		parseAccountType(param('account')),
		parseMicroBlogKey(param('status'))
	);

	let detail = $state<Detail | null>(null);
	let isPrivate = $state(false);
	let tags = $state<TagSelection[]>([]);
	let input = $state('');

	$effect(() => {
		const current = presenter.detail;
		if (detail !== null || current.type !== 'Success') return;
		const data = current.data as unknown as Detail;
		detail = data;
		isPrivate = data.isPrivate;
		tags = data.tags.map((tag) => ({ name: tag.name, selected: tag.isRegistered }));
	});

	function addTag(): void {
		const name = input.trim();
		if (!name) return;
		tags = [{ name, selected: true }, ...tags.filter((tag) => tag.name !== name)];
		input = '';
	}

	function toggle(index: number): void {
		tags = tags.map((tag, i) => (i === index ? { ...tag, selected: !tag.selected } : tag));
	}

	function done(ok: boolean): void {
		if (ok) {
			onClose();
		} else {
			onNotice(m.kagariPixivBookmarkFailed());
		}
	}

	function save(): void {
		presenter.save(
			isPrivate,
			tags.filter((tag) => tag.selected).map((tag) => tag.name),
			done
		);
	}

	function remove(): void {
		presenter.remove(done);
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box flex max-w-sm flex-col gap-3 rounded-box">
		<h2 class="text-lg font-bold">{m.kagariPixivBookmarkTitle()}</h2>
		{#if detail}
			<label class="flex items-center justify-between gap-3">
				<span>{m.kagariPixivBookmarkPrivate()}</span>
				<input class="toggle" type="checkbox" bind:checked={isPrivate} disabled={presenter.saving} />
			</label>
			<div class="flex gap-2">
				<input
					class="input min-w-0 flex-1"
					type="text"
					placeholder={m.kagariPixivBookmarkTagHint()}
					aria-label={m.kagariPixivBookmarkTagHint()}
					bind:value={input}
					disabled={presenter.saving}
					onkeydown={(event) => {
						if (event.key === 'Enter' && !event.isComposing) addTag();
					}}
				/>
				<button class="btn btn-ghost" type="button" disabled={presenter.saving || !input.trim()} onclick={addTag}>
					{m.kagariPixivBookmarkTagAdd()}
				</button>
			</div>
			{#if tags.length > 0}
				<div class="flex max-h-[40vh] flex-wrap gap-2 overflow-y-auto">
					{#each tags as tag, index (tag.name)}
						<button
							class="btn btn-sm rounded-box"
							class:btn-primary={tag.selected}
							type="button"
							aria-pressed={tag.selected}
							disabled={presenter.saving}
							onclick={() => toggle(index)}
						>
							{tag.name}
						</button>
					{/each}
				</div>
			{/if}
		{:else if presenter.detail.type === 'Error'}
			<p>{m.kagariPixivBookmarkLoadFailed()}</p>
			<button class="btn btn-ghost btn-sm self-start" type="button" onclick={() => presenter.retry()}>
				{m.actionRetry()}
			</button>
		{:else}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{/if}
		<div class="modal-action mt-0">
			{#if detail?.isBookmarked}
				<button class="btn btn-ghost" type="button" disabled={presenter.saving} onclick={remove}>
					{m.kagariPixivBookmarkRemove()}
				</button>
			{/if}
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			{#if detail}
				<button class="btn btn-primary" type="button" disabled={presenter.saving} onclick={save}>
					{#if presenter.saving}
						<span class="loading loading-spinner loading-sm"></span>
					{/if}
					{m.kagariPixivBookmarkSave()}
				</button>
			{/if}
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>
