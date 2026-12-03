<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { Snippet } from 'svelte';

	type FeedSummary = {
		title: string;
		description: string | null;
		avatar: string | null;
		creator: { handle: { display: string } } | null;
	};

	let {
		feed,
		href,
		children,
	}: {
		feed: FeedSummary;
		href: string;
		children?: Snippet;
	} = $props();
</script>

<div class="feed-row">
	<a class="feed-row-link" {href}>
		{#if feed.avatar}
			<img class="feed-row-avatar rounded-box" src={feed.avatar} alt="" loading="lazy" />
		{:else}
			<span class="feed-row-avatar feed-row-avatar-fallback rounded-box bg-base-200">
				<FaIcon name="Feeds" size={18} />
			</span>
		{/if}
		<span class="feed-row-copy">
			<span class="feed-row-title">{feed.title}</span>
			{#if feed.creator}
				<span class="feed-row-creator">{m.kagariFeedBy({ name: feed.creator.handle.display })}</span>
			{/if}
			{#if feed.description}
				<span class="feed-row-description">{feed.description}</span>
			{/if}
		</span>
	</a>
	{#if children}
		<div class="feed-row-action">{@render children()}</div>
	{/if}
</div>

<style>
	.feed-row {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		padding-inline-end: 1rem;
	}

	.feed-row-link {
		display: flex;
		flex: 1;
		align-items: center;
		gap: 0.75rem;
		min-width: 0;
		padding: 0.75rem 1rem;
	}

	.feed-row-avatar {
		flex: none;
		width: 2.75rem;
		height: 2.75rem;
		object-fit: cover;
	}

	.feed-row-avatar-fallback {
		display: grid;
		place-items: center;
	}

	.feed-row-copy {
		display: grid;
		min-width: 0;
	}

	.feed-row-title {
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.feed-row-creator {
		font-size: 0.8rem;
		opacity: 0.6;
		overflow-wrap: anywhere;
	}

	.feed-row-description {
		display: -webkit-box;
		overflow: hidden;
		font-size: 0.85rem;
		opacity: 0.7;
		overflow-wrap: anywhere;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
	}

	.feed-row-action {
		flex: none;
	}
</style>
