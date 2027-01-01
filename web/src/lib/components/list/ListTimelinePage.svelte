<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import TimelineList from '$lib/components/UiTimeline/TimelineList.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariListTimelinePresenterController } from '@flare/web-presenters/kagariListTimeline.svelte';
	import { createListInfoPresenterController } from '@flare/web-presenters/listInfo.svelte';

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const listId = $derived(page.params.listId ?? '');
	const timeline = useReactiveRetainedPresenter(
		() => `list-timeline:${JSON.stringify([routeAccountKey, listId])}`,
		() => createKagariListTimelinePresenterController(parseMicroBlogKey(routeAccountKey), listId)
	);
	const info = useReactiveRetainedPresenter(
		() => `list-info:${JSON.stringify([routeAccountKey, listId])}`,
		() => createListInfoPresenterController(parseAccountType(routeAccountKey), listId)
	);
	const title = $derived(info.listInfo.type === 'Success' ? info.listInfo.data.title : '');
</script>

<svelte:head>
	<title>{title || m.kagariListsTitle()} | kagari</title>
</svelte:head>

<div class="list-timeline-page bg-base-200">
	<AppTopBar title={title || m.kagariListsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<TimelineList listState={timeline.listState} loadGap={(index) => timeline.kagariLoadGap(index)} />
</div>

<style>
	.list-timeline-page {
		min-height: 100vh;
	}
</style>
