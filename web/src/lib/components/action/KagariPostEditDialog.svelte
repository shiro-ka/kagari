<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariPostEditPresenter } from '@flare/web-presenters/kagariPostEdit.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Media = { previewUrl: string | null; alt: string; isVideo: boolean };
	type Detail = { text: string; media: Media[]; deadlineEpochMillis: number };

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const presenter = createKagariPostEditPresenter(
		parseAccountType(param('account')),
		parseMicroBlogKey(param('status'))
	);

	let detail = $state<Detail | null>(null);
	let text = $state('');
	let alts = $state<string[]>([]);

	$effect(() => {
		const current = presenter.detail;
		if (detail !== null || current.type !== 'Success') return;
		const data = current.data as unknown as Detail;
		detail = data;
		text = data.text;
		alts = data.media.map((media) => media.alt);
	});

	const labels = $derived.by(() => {
		let image = 0;
		return (detail?.media ?? []).map((media) =>
			media.isVideo ? m.kagariPostEditVideoAlt() : m.kagariPostEditImageAlt({ number: ++image })
		);
	});

	function failureMessage(failure: string): string {
		switch (failure) {
			case 'Expired':
				return m.kagariPostEditExpired();
			case 'LinkChanged':
				return m.kagariPostEditLinkChanged();
			case 'Rejected':
				return m.kagariPostEditRejected();
			case 'Unconfirmed':
				return m.kagariPostEditUnconfirmed();
			case 'RevertFailed':
				return m.kagariPostEditRevertFailed();
			default:
				return m.kagariPostEditFailed();
		}
	}

	$effect(() => {
		const failure = presenter.failure;
		if (!failure) return;
		onNotice(failureMessage(String(failure)));
		presenter.clearFailure();
		if (['Expired', 'Unconfirmed', 'RevertFailed'].includes(String(failure))) onClose();
	});

	function save(): void {
		presenter.save(text, [...alts], (ok: boolean) => {
			if (ok) onClose();
		});
	}

	let dialog: HTMLDialogElement | undefined = $state();
	onMount(() => dialog?.showModal());

	function close(): void {
		if (presenter.saving) return;
		onClose();
	}
</script>

<dialog
	bind:this={dialog}
	class="modal"
	aria-label={m.kagariPostEditTitle()}
	oncancel={(event) => {
		event.preventDefault();
		close();
	}}
>
	<div class="modal-box flex max-w-lg flex-col gap-3 rounded-box">
		<h2 class="text-lg font-bold">{m.kagariPostEditTitle()}</h2>
		{#if detail}
			<p class="text-sm opacity-70">{m.kagariPostEditNote()}</p>
			<textarea
				class="textarea min-h-32 w-full"
				bind:value={text}
				disabled={presenter.saving}
				aria-label={m.kagariPostEditTitle()}
			></textarea>
			{#each detail.media as media, index (index)}
				<label class="flex items-start gap-3">
					{#if media.previewUrl}
						<img class="size-16 shrink-0 rounded-box object-cover" src={media.previewUrl} alt="" />
					{/if}
					<span class="flex min-w-0 flex-1 flex-col gap-1">
						<span class="text-sm">{labels[index]}</span>
						<textarea class="textarea w-full" rows="2" bind:value={alts[index]} disabled={presenter.saving}></textarea>
					</span>
				</label>
			{/each}
		{:else if presenter.detail.type === 'Error'}
			<p>{m.kagariPostEditLoadFailed()}</p>
			<button class="btn btn-ghost btn-sm self-start" type="button" onclick={() => presenter.retry()}>
				{m.actionRetry()}
			</button>
		{:else}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{/if}
		<div class="modal-action mt-0">
			<button class="btn btn-ghost" type="button" disabled={presenter.saving} onclick={close}>{m.actionCancel()}</button>
			{#if detail}
				<button class="btn btn-primary" type="button" disabled={presenter.saving} onclick={save}>
					{#if presenter.saving}
						<span class="loading loading-spinner loading-sm"></span>
					{/if}
					{m.kagariPostEditSave()}
				</button>
			{/if}
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={close}></button>
</dialog>
