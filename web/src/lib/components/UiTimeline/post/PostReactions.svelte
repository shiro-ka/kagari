<script lang="ts">
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiTimelineV2PostEmojiReaction } from '@flare/web-presenters/timeline.svelte';

	const REACTION_LIMIT = 16;

	let {
		reactions,
		isDetail = false,
	}: {
		reactions: UiTimelineV2PostEmojiReaction[];
		isDetail?: boolean;
	} = $props();

	const deepLink = useDeepLink();
	const environmentSettings = useEnvironmentSettings();
	const globalAppearanceState = $derived(environmentSettings.globalAppearance());
	const layout = $derived(
		globalAppearanceState.type === 'Success'
			? globalAppearanceState.data.kagariReactionLayout
			: 'FirstSixteen'
	);
	const availableFirst = $derived(
		globalAppearanceState.type === 'Success'
			? globalAppearanceState.data.kagariAvailableReactionsFirst
			: false
	);

	let expanded = $state(false);
	let flowElement = $state<HTMLDivElement | null>(null);
	let flowOverflows = $state(false);

	const ordered = $derived.by(() => {
		const sorted = [...reactions].sort((a, b) => b.count.value - a.count.value);
		if (!availableFirst) return sorted;
		return [...sorted.filter((it) => !isRemoteCustomEmoji(it)), ...sorted.filter(isRemoteCustomEmoji)];
	});
	const scrolls = $derived(!isDetail && layout === 'OneLineScroll');
	const collapsed = $derived(!isDetail && !expanded);
	const firstSixteen = $derived.by(() => {
		if (!collapsed || layout !== 'FirstSixteen' || ordered.length <= REACTION_LIMIT) return null;
		const mine = ordered.findIndex((it) => it.me);
		const visible = ordered.slice(0, REACTION_LIMIT);
		if (mine >= REACTION_LIMIT) visible.push(ordered[mine]);
		return visible;
	});
	const visible = $derived(firstSixteen ?? ordered);
	const clampsTwoLines = $derived(!scrolls && collapsed && layout === 'TwoLines');

	function isRemoteCustomEmoji(reaction: UiTimelineV2PostEmojiReaction): boolean {
		const name = reaction.name;
		if (reaction.isUnicode || name.length < 3 || !name.startsWith(':') || !name.endsWith(':')) {
			return false;
		}
		const inner = name.slice(1, -1);
		const at = inner.lastIndexOf('@');
		const host = at < 0 ? '' : inner.slice(at + 1);
		return host !== '' && host !== '.';
	}

	$effect(() => {
		const element = flowElement;
		if (!element || !clampsTwoLines) {
			flowOverflows = false;
			return;
		}
		const measure = () => {
			flowOverflows = element.scrollHeight > element.clientHeight + 1;
		};
		measure();
		const observer = new ResizeObserver(measure);
		observer.observe(element);
		return () => observer.disconnect();
	});
</script>

<div
	class="reaction-strip"
	class:reaction-scroll={scrolls}
	class:reaction-flow={!scrolls}
	class:two-lines={clampsTwoLines}
	aria-label={m.reactionsAriaLabel()}
	bind:this={flowElement}
>
	{#each visible as reaction}
		<button
			class:btn-primary={reaction.me}
			class:btn-soft={!reaction.me}
			class="btn btn-sm rounded-box reaction-chip"
			type="button"
			onclick={() => deepLink.performClickEvent(reaction.clickEvent)}
		>
			{#if reaction.isUnicode}
				<span>{reaction.name}</span>
			{:else if reaction.url}
				<img src={reaction.url} alt={reaction.name} loading="lazy" />
			{/if}
			<strong>{reaction.count.humanized}</strong>
		</button>
	{/each}
	{#if firstSixteen}
		<button class="btn btn-ghost btn-sm reaction-more" type="button" onclick={() => (expanded = true)}>
			{m.kagariReactionOthers({ count: ordered.length - firstSixteen.length })}
		</button>
	{/if}
</div>
{#if flowOverflows}
	<button class="btn btn-ghost btn-sm reaction-more" type="button" onclick={() => (expanded = true)}>
		{m.postShowMore()}
	</button>
{/if}

<style>
	.reaction-strip {
		display: flex;
		gap: 0.45rem;
	}

	.reaction-scroll {
		overflow-x: auto;
		padding-bottom: 0.05rem;
		scrollbar-width: none;
	}

	.reaction-scroll::-webkit-scrollbar {
		display: none;
	}

	.reaction-flow {
		flex-wrap: wrap;
	}

	.reaction-flow.two-lines {
		max-height: calc(2rem * 2 + 0.45rem);
		overflow: hidden;
	}

	.reaction-chip {
		gap: 0.3rem;
		min-height: 2rem;
		padding: 0.25rem 0.55rem;
		white-space: nowrap;
	}

	.reaction-chip img {
		width: 1.15rem;
		height: 1.15rem;
		object-fit: contain;
	}

	.reaction-chip strong {
		font-size: 0.78rem;
	}

	.reaction-more {
		min-height: 2rem;
		padding-inline: 0.5rem;
		color: var(--post-text-weak);
		font-weight: 400;
	}
</style>
