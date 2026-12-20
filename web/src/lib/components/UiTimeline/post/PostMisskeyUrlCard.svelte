<script lang="ts">
	import type { TimelineAppearance } from '$lib/environment/environmentSettings.svelte';
	import type { UiCard } from '@flare/web-presenters/timeline.svelte';
	import { createKagariMisskeyUrlPreviewPresenter } from '@flare/web-presenters/kagariMisskeyUrlPreview.svelte';
	import PostCard from './PostCard.svelte';

	let { accountType, url, appearance }: { accountType: unknown; url: string; appearance: TimelineAppearance } =
		$props();

	const presenter = createKagariMisskeyUrlPreviewPresenter(
		accountType as Parameters<typeof createKagariMisskeyUrlPreviewPresenter>[0],
		url
	);
	const card = $derived(presenter.card.type === 'Success' ? (presenter.card.data as unknown as UiCard) : null);
</script>

{#if card}
	<PostCard {card} {appearance} />
{/if}
