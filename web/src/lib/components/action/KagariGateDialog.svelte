<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariInteractionGatePresenter } from '@flare/web-presenters/kagariInteractionGate.svelte';
	import KagariGateReplyPicker from './KagariGateReplyPicker.svelte';
	import type { KagariGateReply } from './kagariGate';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Some = { followers: boolean; following: boolean; mentioned: boolean; lists: string[] };
	type Reply = { type: 'Anyone' } | { type: 'Nobody' } | ({ type: 'Some' } & Some);

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const presenter = createKagariInteractionGatePresenter(
		parseAccountType(param('account')),
		parseMicroBlogKey(param('status'))
	);

	let reply = $state<KagariGateReply | null>(null);
	let allowQuote = $state(true);

	$effect(() => {
		const current = presenter.current;
		if (reply !== null || current.type !== 'Success') return;
		reply = fromPresenter(current.data.reply as Reply);
		allowQuote = current.data.allowQuote;
	});

	function fromPresenter(value: Reply): KagariGateReply {
		if (value.type === 'Some') return { ...value, type: 'some' };
		return { type: value.type === 'Nobody' ? 'nobody' : 'anyone' };
	}

	function toPresenter(value: KagariGateReply): Reply {
		if (value.type === 'some') return { ...value, type: 'Some' };
		return { type: value.type === 'nobody' ? 'Nobody' : 'Anyone' };
	}

	function save(): void {
		if (!reply) return;
		presenter.saveGate(toPresenter(reply), allowQuote, (ok) => {
			if (ok) {
				onClose();
			} else {
				onNotice(m.kagariGateEditFailed());
			}
		});
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box max-w-sm rounded-box">
		<h2 class="text-lg font-bold">{m.kagariGateEditTitle()}</h2>
		{#if reply}
			<div class="flex max-h-[60vh] flex-col gap-1 overflow-y-auto py-3">
				{#if !presenter.isReply}
					<KagariGateReplyPicker
						{reply}
						lists={presenter.lists}
						listsFailed={presenter.listsFailed}
						onchange={(next) => (reply = next)}
						onShowLists={() => {}}
						onRetryLists={() => presenter.retryLists()}
					/>
					<div class="divider my-1"></div>
				{/if}
				<label class="label cursor-pointer justify-start gap-3 py-1">
					<input class="checkbox checkbox-sm" type="checkbox" bind:checked={allowQuote} />
					<span>{m.kagariGateQuoteAllow()}</span>
				</label>
			</div>
		{:else if presenter.current.type === 'Error'}
			<p class="py-4">{m.kagariLoadFailed()}</p>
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
</dialog>
