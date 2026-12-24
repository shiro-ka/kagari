<script lang="ts">
	import { m } from '$lib/paraglide/messages.js';

	let dialog = $state<HTMLDialogElement | null>(null);

	const rows = $derived([
		{ keys: ['j', 'k', '↓', '↑'], label: m.kagariShortcutMovePost() },
		{ keys: ['←', '→', '1–9'], label: m.kagariShortcutMoveColumn() },
		{ keys: ['Enter', 'o'], label: m.kagariShortcutOpen() },
		{ keys: ['l'], label: m.kagariShortcutLike() },
		{ keys: ['r'], label: m.kagariShortcutRepost() },
		{ keys: ['q'], label: m.kagariShortcutQuote() },
		{ keys: ['c'], label: m.kagariShortcutReply() },
		{ keys: ['b'], label: m.kagariShortcutBookmark() },
		{ keys: ['n'], label: m.kagariShortcutCompose() },
		{ keys: ['/'], label: m.kagariShortcutSearch() },
		{ keys: ['d'], label: m.kagariShortcutDeckMenu() },
		{ keys: ['Shift + 1–9'], label: m.kagariShortcutSwitchDeck() },
		{ keys: ['?'], label: m.kagariShortcutHelp() },
	]);

	export function open(): void {
		if (dialog && !dialog.open) dialog.showModal();
	}
</script>

<dialog class="modal" bind:this={dialog}>
	<div class="modal-box max-w-md">
		<h2 class="shortcut-title">{m.kagariShortcutTitle()}</h2>
		<dl class="shortcut-list">
			{#each rows as row (row.label)}
				<dt>
					{#each row.keys as key (key)}
						<kbd class="kbd kbd-sm">{key}</kbd>
					{/each}
				</dt>
				<dd>{row.label}</dd>
			{/each}
		</dl>
		<p class="shortcut-note">{m.kagariShortcutNote()}</p>
	</div>
	<form method="dialog" class="modal-backdrop"><button>{m.kagariShortcutClose()}</button></form>
</dialog>

<style>
	.shortcut-title {
		margin-bottom: 0.75rem;
		font-size: 1.05rem;
		font-weight: 600;
	}

	.shortcut-list {
		display: grid;
		grid-template-columns: auto 1fr;
		align-items: center;
		gap: 0.5rem 1rem;
	}

	.shortcut-list dt {
		display: flex;
		flex-wrap: wrap;
		gap: 0.25rem;
	}

	.shortcut-note {
		margin-top: 1rem;
		font-size: 0.8rem;
		opacity: 0.7;
	}
</style>
