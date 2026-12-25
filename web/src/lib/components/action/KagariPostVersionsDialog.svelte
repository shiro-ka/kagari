<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariPostVersionsPresenter } from '@flare/web-presenters/kagariPostVersions.svelte';

	let { routeUrl, onClose }: { routeUrl: string; onClose: () => void } = $props();

	type Version = { text: string; time: { full: string }; edited: boolean };

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const presenter = createKagariPostVersionsPresenter(
		parseAccountType(param('account')),
		parseMicroBlogKey(param('status'))
	);

	const versions = $derived(
		presenter.versions.type === 'Success' ? (presenter.versions.data as unknown as Version[]) : null
	);

	let dialog: HTMLDialogElement | undefined = $state();
	onMount(() => dialog?.showModal());
</script>

<dialog
	bind:this={dialog}
	class="modal"
	aria-label={m.kagariPostVersionsTitle()}
	oncancel={(event) => {
		event.preventDefault();
		onClose();
	}}
>
	<div class="modal-box flex max-w-lg flex-col gap-3 rounded-box">
		<h2 class="text-lg font-bold">{m.kagariPostVersionsTitle()}</h2>
		{#if versions}
			<ol class="flex flex-col divide-y divide-kagari-line">
				{#each versions as version, index (index)}
					<li class="flex flex-col gap-1 py-3 first:pt-0 last:pb-0">
						<span class="text-sm opacity-70">
							{version.edited ? m.kagariPostVersionsEdited() : m.kagariPostVersionsOriginal()} · {version.time.full}
						</span>
						{#if version.text}
							<p class="whitespace-pre-wrap break-words">{version.text}</p>
						{/if}
					</li>
				{/each}
			</ol>
		{:else if presenter.versions.type === 'Error'}
			<p>{m.kagariPostVersionsLoadFailed()}</p>
			<button class="btn btn-ghost btn-sm self-start" type="button" onclick={() => presenter.retry()}>
				{m.actionRetry()}
			</button>
		{:else}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{/if}
		<div class="modal-action mt-0">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.close()}</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.close()} onclick={onClose}></button>
</dialog>
