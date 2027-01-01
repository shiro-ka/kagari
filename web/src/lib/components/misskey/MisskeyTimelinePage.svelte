<script lang="ts">
	import { page } from '$app/state';
	import { untrack } from 'svelte';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import TimelineList from '$lib/components/UiTimeline/TimelineList.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { appUrl } from '$lib/routing';
	import { createKagariAntennaTimelinePresenterController } from '@flare/web-presenters/kagariAntennaTimeline.svelte';
	import { createKagariChannelTimelinePresenterController } from '@flare/web-presenters/kagariChannelTimeline.svelte';

	let { kind }: { kind: 'antennas' | 'channels' } = $props();

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const id = $derived(page.params.id ?? '');
	const title = $derived(appUrl(page.url).searchParams.get('title') ?? '');
	const isAntennas = untrack(() => kind) === 'antennas';
	const timeline = useReactiveRetainedPresenter(
		() => `misskey-${isAntennas ? 'antenna' : 'channel'}-timeline:${JSON.stringify([routeAccountKey, id])}`,
		() =>
			isAntennas
				? createKagariAntennaTimelinePresenterController(parseMicroBlogKey(routeAccountKey), id)
				: createKagariChannelTimelinePresenterController(parseMicroBlogKey(routeAccountKey), id)
	);
</script>

<svelte:head>
	<title>{title || (kind === 'antennas' ? m.antennaTitle() : m.homeTabChannelsTitle())} | kagari</title>
</svelte:head>

<div class="misskey-timeline-page bg-base-200">
	<AppTopBar title={title || (kind === 'antennas' ? m.antennaTitle() : m.homeTabChannelsTitle())}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<TimelineList listState={timeline.listState} loadGap={(index) => timeline.kagariLoadGap(index)} />
</div>

<style>
	.misskey-timeline-page {
		min-height: 100vh;
	}
</style>
