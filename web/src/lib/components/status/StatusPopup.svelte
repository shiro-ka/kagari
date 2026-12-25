<script lang="ts">
	import PostDetailPage from '$lib/components/status/PostDetailPage.svelte';
	import { m } from '$lib/paraglide/messages.js';

	let {
		accountKey,
		statusKey,
		onClose,
	}: {
		accountKey: string;
		statusKey: string;
		onClose: () => void;
	} = $props();

	function handleKeydown(event: KeyboardEvent): void {
		if (event.key !== 'Escape' || event.defaultPrevented) return;
		if (document.querySelector('.compose-modal, dialog[open], [popover]:not([popover="manual"]):popover-open')) return;
		event.preventDefault();
		onClose();
	}
</script>

<svelte:window onkeydown={handleKeydown} />

<div class="modal modal-open status-popup" role="presentation">
	<div class="modal-box status-popup-box" role="dialog" aria-modal="true" aria-label={m.statusDetailTitle()}>
		{#key `${accountKey}/${statusKey}`}
			<PostDetailPage {accountKey} {statusKey} {onClose} />
		{/key}
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.close()} onclick={onClose}></button>
</div>

<style>
	.status-popup {
		align-items: center;
		padding-top: env(safe-area-inset-top, 0px);
	}

	.status-popup-box {
		width: min(100vw - 2rem, 46rem);
		max-width: none;
		height: min(94vh, 100vh - 2rem);
		max-height: none;
		overflow-y: auto;
		overscroll-behavior: contain;
		border-radius: var(--radius-box);
		padding: 0;
	}

	@media (max-width: 767px) {
		.status-popup {
			align-items: stretch;
			padding: 0;
		}

		.status-popup-box {
			width: 100vw;
			height: 100vh;
			border-radius: 0;
		}
	}
</style>
