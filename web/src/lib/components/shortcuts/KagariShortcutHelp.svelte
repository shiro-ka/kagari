<script lang="ts">
	import { m } from '$lib/paraglide/messages.js';
	import { kagariShortcutCommands } from '$lib/shortcuts/kagariShortcuts';
	import { shortcutKeyLabels } from '$lib/shortcuts/keys';
	import { shortcutSettings } from '$lib/shortcuts/shortcutSettings.svelte';

	let dialog = $state<HTMLDialogElement | null>(null);

	const rows = $derived(
		kagariShortcutCommands.map((command) => ({
			label: command.label(),
			keys: [
				...(command.id === 'post.open' ? ['Enter'] : []),
				...shortcutKeyLabels(shortcutSettings.keysFor(command.id, command.keys)),
			],
		})),
	);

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
					{#each row.keys as key, index (index)}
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
