<script lang="ts">
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariInteractionGatePresenter } from '@flare/web-presenters/kagariInteractionGate.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Some = { followers: boolean; following: boolean; mentioned: boolean; lists: string[] };
	type Reply = { type: 'Anyone' } | { type: 'Nobody' } | ({ type: 'Some' } & Some);

	const MAX_RULES = 5;

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const presenter = createKagariInteractionGatePresenter(
		parseAccountType(param('account')),
		parseMicroBlogKey(param('status'))
	);

	let reply = $state<Reply | null>(null);
	let allowQuote = $state(true);
	let showLists = $state(false);

	$effect(() => {
		const current = presenter.current;
		if (reply !== null || current.type !== 'Success') return;
		reply = current.data.reply as Reply;
		allowQuote = current.data.allowQuote;
	});

	const some = $derived<Some>(
		reply?.type === 'Some'
			? reply
			: { followers: false, following: false, mentioned: false, lists: [] }
	);
	const ruleCount = $derived(
		[some.followers, some.following, some.mentioned].filter(Boolean).length + some.lists.length
	);
	const full = $derived(ruleCount >= MAX_RULES);

	function update(next: Some): void {
		const empty = !next.followers && !next.following && !next.mentioned && next.lists.length === 0;
		reply = empty ? { type: 'Anyone' } : { type: 'Some', ...next };
	}

	function toggleList(uri: string, checked: boolean): void {
		update({
			...some,
			lists: checked ? [...some.lists, uri] : some.lists.filter((value) => value !== uri),
		});
	}

	function save(): void {
		if (!reply) return;
		presenter.saveGate(reply, allowQuote, (ok) => {
			if (ok) {
				onClose();
			} else {
				onNotice(m.kagariGateEditFailed());
			}
		});
	}
</script>

<div class="modal modal-open" role="dialog" aria-modal="true">
	<div class="modal-box max-w-sm rounded-box">
		<h2 class="text-lg font-bold">{m.kagariGateEditTitle()}</h2>
		{#if reply}
			<div class="flex max-h-[60vh] flex-col gap-1 overflow-y-auto py-3">
				{#if !presenter.isReply}
					<p class="text-sm font-semibold opacity-70">{m.kagariGateReplyTitle()}</p>
					<div class="flex gap-2 py-1">
						<button
							class="btn btn-sm"
							class:btn-primary={reply.type === 'Anyone'}
							type="button"
							onclick={() => (reply = { type: 'Anyone' })}
						>
							{m.kagariGateAnyone()}
						</button>
						<button
							class="btn btn-sm"
							class:btn-primary={reply.type === 'Nobody'}
							type="button"
							onclick={() => (reply = { type: 'Nobody' })}
						>
							{m.kagariGateNobody()}
						</button>
					</div>
					<label class="label cursor-pointer justify-start gap-3 py-1">
						<input
							class="checkbox checkbox-sm"
							type="checkbox"
							checked={some.followers}
							disabled={!some.followers && full}
							onchange={(event) => update({ ...some, followers: event.currentTarget.checked })}
						/>
						<span>{m.kagariGateFollowers()}</span>
					</label>
					<label class="label cursor-pointer justify-start gap-3 py-1">
						<input
							class="checkbox checkbox-sm"
							type="checkbox"
							checked={some.following}
							disabled={!some.following && full}
							onchange={(event) => update({ ...some, following: event.currentTarget.checked })}
						/>
						<span>{m.kagariGateFollowing()}</span>
					</label>
					<label class="label cursor-pointer justify-start gap-3 py-1">
						<input
							class="checkbox checkbox-sm"
							type="checkbox"
							checked={some.mentioned}
							disabled={!some.mentioned && full}
							onchange={(event) => update({ ...some, mentioned: event.currentTarget.checked })}
						/>
						<span>{m.kagariGateMentioned()}</span>
					</label>
					<button class="btn btn-ghost btn-sm justify-start" type="button" onclick={() => (showLists = !showLists)}>
						{m.kagariGateLists({ count: some.lists.length })}
					</button>
					{#if showLists}
						{#if presenter.lists == null}
							<span class="loading loading-spinner loading-sm m-2"></span>
						{:else if presenter.lists.length === 0}
							<p class="px-3 text-sm opacity-70">{m.kagariGateListsEmpty()}</p>
						{:else}
							{#each presenter.lists as item (item.uri)}
								{@const checked = some.lists.includes(item.uri)}
								<label class="label cursor-pointer justify-start gap-3 py-1 pl-3">
									<input
										class="checkbox checkbox-sm"
										type="checkbox"
										{checked}
										disabled={!checked && full}
										onchange={(event) => toggleList(item.uri, event.currentTarget.checked)}
									/>
									<span>{item.name}</span>
								</label>
							{/each}
						{/if}
					{/if}
					<div class="divider my-1"></div>
				{/if}
				<label class="label cursor-pointer justify-start gap-3 py-1">
					<input class="checkbox checkbox-sm" type="checkbox" bind:checked={allowQuote} />
					<span>{m.kagariGateQuoteAllow()}</span>
				</label>
			</div>
		{:else if presenter.current.type === 'Error'}
			<p class="py-4">{m.kagariGateEditFailed()}</p>
		{:else}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{/if}
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			{#if reply}
				<button class="btn btn-primary" type="button" disabled={presenter.saving} onclick={save}>
					{#if presenter.saving}
						<span class="loading loading-spinner loading-sm"></span>
					{/if}
					{m.kagariGateSave()}
				</button>
			{/if}
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</div>
