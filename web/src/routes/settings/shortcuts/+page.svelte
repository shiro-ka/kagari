<script lang="ts">
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import {
		kagariShortcutCommands,
		kagariShortcutConflict,
		type KagariShortcutCommand,
	} from '$lib/shortcuts/kagariShortcuts';
	import { comboFromEvent, comboParts } from '$lib/shortcuts/keys';
	import { shortcutSettings } from '$lib/shortcuts/shortcutSettings.svelte';

	let recording = $state<{ id: string; index: number } | null>(null);
	let conflict = $state('');

	function keysOf(command: KagariShortcutCommand): readonly string[] {
		return shortcutSettings.keysFor(command.id, command.keys);
	}

	function start(id: string, index: number): void {
		conflict = '';
		recording = { id, index };
	}

	function reset(command: KagariShortcutCommand): void {
		conflict = '';
		const keys = command.keys.map((key) => {
			const other = kagariShortcutConflict(key, command.id);
			if (!other) return key;
			conflict = m.kagariShortcutConflict({ key: comboParts(key).join(' + '), name: other.label() });
			return '';
		});
		shortcutSettings.setKeys(command.id, command.numbered ? keys : keys.filter((key) => key !== ''), command.keys);
	}

	function focusOnMount(node: HTMLElement): void {
		node.focus();
	}

	function capture(event: KeyboardEvent): void {
		if (!recording) return;
		event.preventDefault();
		event.stopImmediatePropagation();
		if (event.isComposing) return;
		const { id, index } = recording;
		const command = kagariShortcutCommands.find((item) => item.id === id);
		if (!command) return;
		const keys = [...keysOf(command)];
		if (event.key === 'Escape') {
			recording = null;
			return;
		}
		if (event.key === 'Backspace' || event.key === 'Delete') {
			if (index >= 0) {
				if (command.numbered) keys[index] = '';
				else keys.splice(index, 1);
			}
			shortcutSettings.setKeys(id, keys, command.keys);
			recording = null;
			return;
		}
		const combo = comboFromEvent(event);
		if (!combo) return;
		const other = kagariShortcutConflict(combo, id);
		if (other) {
			conflict = m.kagariShortcutConflict({ key: comboParts(combo).join(' + '), name: other.label() });
			recording = null;
			return;
		}
		if (keys.includes(combo)) {
			if (keys[index] !== combo) {
				conflict = m.kagariShortcutConflict({ key: comboParts(combo).join(' + '), name: command.label() });
			}
			recording = null;
			return;
		}
		if (index >= 0) keys[index] = combo;
		else keys.push(combo);
		shortcutSettings.setKeys(id, keys, command.keys);
		recording = null;
	}
</script>

<svelte:head>
	<title>{m.kagariShortcutBindingsTitle()} | kagari</title>
</svelte:head>

<svelte:window onkeydowncapture={capture} />

<div class="shortcut-page bg-base-200">
	<AppTopBar title={m.kagariShortcutBindingsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="shortcut-content">
		<p class="shortcut-help">{m.kagariShortcutBindingsHelp()}</p>
		{#if conflict}
			<div class="alert alert-warning text-sm">{conflict}</div>
		{/if}
		<div class="list rounded-box border border-kagari-line bg-base-100">
			{#each kagariShortcutCommands as command (command.id)}
				{@const keys = keysOf(command)}
				<div class="list-row shortcut-row">
					<span class="shortcut-label">{command.label()}</span>
					<span class="shortcut-keys">
						{#each keys as key, index (index)}
							{@const active = recording?.id === command.id && recording.index === index}
							<button
								class="shortcut-chip"
								class:recording={active}
								type="button"
								onclick={() => start(command.id, index)}
								onblur={() => (recording = null)}
							>
								{#if active}
									{m.kagariShortcutPressKey()}
								{:else}
									{#each comboParts(key || '—') as part, partIndex (partIndex)}
										<kbd class="kbd kbd-sm">{part}</kbd>
									{/each}
								{/if}
							</button>
						{/each}
						{#if recording?.id === command.id && recording.index === -1}
							<button class="shortcut-chip recording" type="button" use:focusOnMount onblur={() => (recording = null)}>
								{m.kagariShortcutPressKey()}
							</button>
						{:else}
							<button
								class="btn btn-ghost btn-square btn-xs"
								type="button"
								aria-label={m.kagariShortcutAddKey()}
								title={m.kagariShortcutAddKey()}
								onclick={() => start(command.id, -1)}
							>
								<FaIcon name="Plus" size={12} />
							</button>
						{/if}
						{#if shortcutSettings.isOverridden(command.id)}
							<button class="btn btn-ghost btn-xs" type="button" onclick={() => reset(command)}>
								{m.kagariShortcutReset()}
							</button>
						{/if}
					</span>
				</div>
			{/each}
		</div>
	</div>
</div>

<style>
	.shortcut-page {
		min-height: 100vh;
	}

	.shortcut-content {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	.shortcut-help {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.85rem;
	}

	.shortcut-row {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		justify-content: space-between;
		gap: 0.5rem 0.75rem;
	}

	.shortcut-label {
		min-width: 0;
	}

	.shortcut-keys {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		justify-content: flex-end;
		gap: 0.375rem;
	}

	.shortcut-chip {
		display: inline-flex;
		align-items: center;
		gap: 2px;
		min-height: 1.75rem;
		padding: 0 0.25rem;
		border: 1px solid transparent;
		border-radius: var(--radius-field);
		cursor: pointer;
	}

	.shortcut-chip:hover {
		background: color-mix(in oklab, var(--color-base-content) 6%, transparent);
	}

	.shortcut-chip.recording {
		padding-inline: 0.5rem;
		border-color: var(--color-primary);
		color: var(--color-primary);
		font-size: 0.8rem;
	}
</style>
