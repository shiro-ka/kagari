<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import RichText from '$lib/components/RichText.svelte';
	import PostMediaGrid from '$lib/components/UiTimeline/post/PostMediaGrid.svelte';
	import PostQuote from '$lib/components/UiTimeline/post/PostQuote.svelte';
	import { defaultTimelineAppearance } from '$lib/components/UiTimeline/post/postUtils';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { menuButton } from '$lib/dialog/menuButton';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiDMItem } from '@flare/web-presenters/dmConversation.svelte';

	let {
		item,
		canReact,
		onRetry,
		onReact,
		onDeleteForMe,
	}: {
		item: UiDMItem;
		canReact: boolean;
		onRetry: () => void;
		onReact: (value: string, add: boolean) => void;
		onDeleteForMe: () => void;
	} = $props();

	const environmentSettings = useEnvironmentSettings();
	const appearanceState = $derived(environmentSettings.timelineAppearance());
	const appearance = $derived(
		appearanceState.type === 'Success' ? appearanceState.data : defaultTimelineAppearance
	);
	const content = $derived(item.content);
	let menuElement = $state<HTMLElement | null>(null);

	function deleteForMe() {
		menuElement?.hidePopover();
		onDeleteForMe();
	}
</script>

<div class="dm-message" class:dm-message-mine={item.isFromMe}>
	{#if item.showSender && !item.isFromMe}
		<div class="dm-sender">
			{#if item.user.avatar}
				<img class="dm-sender-avatar" src={item.user.avatar.url} alt="" loading="lazy" />
			{/if}
			<span class="dm-sender-name">{item.user.name.innerText || item.user.handle.display}</span>
		</div>
	{/if}

	<div class="dm-bubble-row">
		<div
			class="dm-bubble"
			class:bg-primary={item.isFromMe && content.type !== 'Media'}
			class:text-primary-content={item.isFromMe && content.type !== 'Media'}
			class:bg-base-200={!item.isFromMe && content.type !== 'Media'}
			class:dm-bubble-media={content.type === 'Media'}
		>
			{#if item.kagariQuote}
				<div class="dm-quote bg-base-100 text-base-content">
					<PostQuote quote={item.kagariQuote} {appearance} showOriginalWithTranslation={false} />
				</div>
			{/if}
			{#if content.type === 'Text'}
				<RichText text={content.text} />
			{:else if content.type === 'Media'}
				<PostMediaGrid media={[content.media]} {appearance} />
			{:else if content.type === 'Status'}
				<div class="dm-quote bg-base-100 text-base-content">
					<PostQuote quote={content.status} {appearance} showOriginalWithTranslation={false} />
				</div>
			{/if}
		</div>

		{#if !item.sendState}
			<div class="dm-message-menu">
				<button
					class="btn btn-ghost btn-xs btn-square"
					type="button"
					aria-label={m.kagariDmMessageMenu()}
					use:menuButton={{ menu: menuElement, placement: 'above', alignEnd: item.isFromMe }}
				>
					<FaIcon name="More" size={12} />
				</button>
				<div
					class="dm-message-menu-list rounded-box border border-kagari-line bg-base-100 shadow"
					popover="auto"
					bind:this={menuElement}
				>
					<ul class="menu menu-sm">
						<li><button type="button" onclick={deleteForMe}>{m.kagariDmDeleteForMe()}</button></li>
					</ul>
				</div>
			</div>
		{/if}
	</div>

	{#if item.kagariReactions.length > 0}
		<div class="dm-reactions">
			{#each item.kagariReactions as reaction (reaction.value)}
				<button
					class="btn btn-xs"
					class:btn-primary={reaction.mine}
					type="button"
					aria-pressed={reaction.mine}
					disabled={!canReact}
					onclick={() => onReact(reaction.value, !reaction.mine)}
				>
					{reaction.value}
					{#if reaction.count > 1}<span>{reaction.count}</span>{/if}
				</button>
			{/each}
		</div>
	{/if}

	<div class="dm-meta">
		{#if item.sendState === 'Sending'}
			<span>{m.kagariDmSending()}</span>
		{:else if item.sendState === 'Failed'}
			<button class="dm-failed text-error" type="button" onclick={onRetry}>{m.kagariDmSendFailed()}</button>
			<button class="dm-failed" type="button" onclick={onDeleteForMe}>{m.kagariDmDeleteForMe()}</button>
		{:else}
			<time title={item.timestamp.full}>{item.timestamp.relative}</time>
		{/if}
	</div>
</div>

<style>
	.dm-message {
		display: grid;
		justify-items: start;
		gap: 0.25rem;
		padding-block: 0.25rem;
	}

	.dm-message-mine {
		justify-items: end;
	}

	.dm-sender {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		font-size: 0.85rem;
	}

	.dm-sender-avatar {
		width: 1.5rem;
		height: 1.5rem;
		border-radius: 999px;
		object-fit: cover;
	}

	.dm-sender-name {
		font-weight: 700;
	}

	.dm-bubble-row {
		display: flex;
		align-items: center;
		gap: 0.25rem;
		max-width: min(36rem, 85%);
		min-width: 0;
	}

	.dm-message-mine .dm-bubble-row {
		flex-direction: row-reverse;
	}

	.dm-bubble {
		display: grid;
		gap: 0.5rem;
		min-width: 0;
		padding: 0.5rem 0.75rem;
		border-radius: 1rem;
		overflow-wrap: anywhere;
	}

	.dm-bubble-media {
		width: min(20rem, 100%);
		padding: 0;
	}

	.dm-quote {
		border-radius: 0.75rem;
	}

	.dm-message-menu {
		flex: none;
		opacity: 0;
	}

	.dm-bubble-row:hover .dm-message-menu,
	.dm-message-menu:focus-within,
	.dm-message-menu:has(:popover-open) {
		opacity: 1;
	}

	@media (hover: none) {
		.dm-message-menu {
			opacity: 1;
		}
	}

	.dm-message-menu-list {
		position: fixed;
		inset: auto;
		margin: 0;
		width: max-content;
	}

	.dm-reactions {
		display: flex;
		flex-wrap: wrap;
		gap: 0.25rem;
	}

	.dm-meta {
		display: flex;
		gap: 0.75rem;
		font-size: 0.75rem;
	}

	.dm-meta > :not(.dm-failed) {
		opacity: 0.6;
	}

	.dm-failed {
		cursor: pointer;
	}
</style>
