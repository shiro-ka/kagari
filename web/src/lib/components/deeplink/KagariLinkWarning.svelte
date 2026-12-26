<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { m } from '$lib/paraglide/messages.js';

	let {
		link,
		onOpen,
		onClose,
	}: { link: DOMStringMap; onOpen: () => void; onClose: () => void } = $props();
</script>

<dialog class="modal" aria-label={m.kagariLinkWarningTitle()} use:modal={onClose}>
	<div class="modal-box flex max-w-md flex-col gap-3 rounded-box">
		<h2 class="text-lg font-bold">{m.kagariLinkWarningTitle()}</h2>
		<p>{m.kagariLinkWarningTarget()}</p>
		<p class="link-warning-url rounded-box border border-kagari-line px-3 py-2" dir="ltr">
			{link.kagariLinkBefore}<strong>{link.kagariLinkHost}</strong>{link.kagariLinkAfter}
		</p>
		{#if link.kagariLinkAscii}
			<p class="text-sm opacity-70" dir="ltr">{link.kagariLinkAscii}</p>
		{/if}
		<div class="modal-action mt-0">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			<button class="btn btn-primary" type="button" onclick={onOpen}>{m.kagariLinkWarningOpen()}</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.close()} onclick={onClose}></button>
</dialog>

<style>
	.link-warning-url {
		max-height: 9rem;
		overflow: auto;
		overflow-wrap: anywhere;
	}
</style>
