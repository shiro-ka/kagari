<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import EmojiPicker from '$lib/components/emoji/EmojiPicker.svelte';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createAddReactionPresenter } from '@flare/web-presenters/addReaction.svelte';
	import type { UiEmoji } from '@flare/web-presenters/compose.svelte';

	let { routeUrl, onClose }: { routeUrl: string; onClose: () => void } = $props();

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const accountType = parseAccountType(url.searchParams.get('account') ?? '');
	const reaction = createAddReactionPresenter(accountType, parseMicroBlogKey(url.searchParams.get('status') ?? ''));
	const emojis = $derived(reaction.flatEmojis as unknown as UiEmoji[]);

	function select(emoji: UiEmoji): void {
		reaction.select(emoji as unknown as Parameters<typeof reaction.select>[0]);
		onClose();
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box max-w-md rounded-box">
		<h2 class="text-lg font-bold">{m.actionReact()}</h2>
		<div class="reaction-picker">
			{#if emojis.length > 0}
				<EmojiPicker {accountType} {emojis} onSelect={select} />
			{:else}
				<span class="loading loading-spinner"></span>
			{/if}
		</div>
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>

<style>
	.reaction-picker {
		display: grid;
		place-items: stretch;
		min-height: 6rem;
		padding-block: 1rem;
	}
</style>
