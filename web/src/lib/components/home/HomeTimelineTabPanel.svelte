<script lang="ts">
	import type { UiTimelineTabItem } from '@flare/web-presenters/homeTimelineWithTabs.svelte';
	import {
		useEnvironmentSettings,
		type TimelineAppearance,
		type TimelineAutoRefreshInterval,
	} from '$lib/environment/environmentSettings.svelte';
	import { createTimelineItemPresenterController } from '@flare/web-presenters/timelineItem.svelte';
	import TimelineAppearanceProvider from '$lib/components/environment/TimelineAppearanceProvider.svelte';
	import TimelineList from '$lib/components/UiTimeline/TimelineList.svelte';
	import { useRetainedPresenter } from '$lib/presenter/presenterStore.svelte';

	let {
		tab,
		home = false,
		appearance = null,
		refreshRequestId = 0,
		autoRefresh = false,
		onRefreshingChange = () => {},
	}: {
		tab: UiTimelineTabItem;
		home?: boolean;
		appearance?: TimelineAppearance | null;
		refreshRequestId?: number;
		autoRefresh?: boolean;
		onRefreshingChange?: (isRefreshing: boolean) => void;
	} = $props();

	// svelte-ignore state_referenced_locally -- parent keys this component by tab id.
	const timelinePresenterKey = `${home ? 'home' : 'secondary'}:timeline:${tab.key}`;
	// svelte-ignore state_referenced_locally -- parent keys this component by tab id.
	const timeline = useRetainedPresenter(
		timelinePresenterKey,
		() => createTimelineItemPresenterController(tab.loaderKey, home),
		{ ttlMs: Infinity }
	);
	const isRefreshing = $derived(
		timeline.listState.type === 'Success' ? timeline.listState.isRefreshing : false
	);
	const environmentSettings = useEnvironmentSettings();
	const appSettingsState = $derived(environmentSettings.appSettings());
	const autoRefreshMs = $derived(
		autoRefresh && appSettingsState.type === 'Success'
			? intervalMs(appSettingsState.data.homeTimelineAutoRefreshInterval)
			: null
	);
	let handledRefreshRequestId = $state<number | null>(null);
	let panel = $state<HTMLElement | null>(null);
	let onScreen = $state(true);

	$effect(() => {
		const element = panel;
		if (!element || typeof IntersectionObserver === 'undefined') return;
		const observer = new IntersectionObserver((entries) => {
			onScreen = entries.some((entry) => entry.isIntersecting);
		});
		observer.observe(element);
		return () => observer.disconnect();
	});

	$effect(() => {
		onRefreshingChange(isRefreshing);

		return () => {
			onRefreshingChange(false);
		};
	});

	$effect(() => {
		if (handledRefreshRequestId === null) {
			handledRefreshRequestId = refreshRequestId;
			return;
		}
		if (refreshRequestId === handledRefreshRequestId) return;
		handledRefreshRequestId = refreshRequestId;
		timeline.refreshSync();
	});

	$effect(() => {
		const ms = autoRefreshMs;
		if (ms === null) return;
		const timer = setInterval(() => {
			if (document.visibilityState !== 'visible') return;
			if (!onScreen) return;
			if (isRefreshing) return;
			timeline.refreshSync();
		}, ms);
		return () => clearInterval(timer);
	});

	function intervalMs(value: TimelineAutoRefreshInterval): number | null {
		switch (value) {
			case 'DISABLED':
				return null;
			case 'ONE_MINUTE':
				return 60_000;
			case 'FIVE_MINUTES':
			case 'REALTIME':
				return 5 * 60_000;
			case 'FIFTEEN_MINUTES':
				return 15 * 60_000;
			case 'THIRTY_MINUTES':
				return 30 * 60_000;
			case 'ONE_HOUR':
				return 60 * 60_000;
		}
	}
</script>

<div class="home-timeline-tab-panel" bind:this={panel}>
	<TimelineAppearanceProvider {appearance}>
		<TimelineList listState={timeline.listState} loadGap={(index) => timeline.kagariLoadGap(index)} reading={timeline.reading}
			positionKey={timelinePresenterKey}
			newestAtBottom={appSettingsState.type === 'Success' && appSettingsState.data.timelineNewestAtBottom}
		/>
	</TimelineAppearanceProvider>
</div>

<style>
	.home-timeline-tab-panel {
		min-height: 0;
		height: 100%;
		min-width: 0;
	}
</style>
