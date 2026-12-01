<script lang="ts">
	import { onMount } from 'svelte';
	import MediaViewer from '$lib/components/media/MediaViewer.svelte';
	import type { UiMedia } from '@flare/web-presenters/timeline.svelte';
	import ActionDialog from './ActionDialog.svelte';
	import ReactionDialog from './ReactionDialog.svelte';

	let routeUrl = $state<string | null>(null);

	const kind = $derived(routeUrl ? new URL(routeUrl, 'https://kagari.invalid').pathname.slice('/action/'.length) : '');

	onMount(() => {
		const handleRoute = (event: Event) => {
			const url = (event as CustomEvent<string>).detail;
			if (!url.startsWith('/action/')) return;
			event.preventDefault();
			routeUrl = url;
		};
		addEventListener('flare:route', handleRoute);
		return () => removeEventListener('flare:route', handleRoute);
	});

	function imageMedia(value: string): UiMedia[] {
		const src = new URL(value, 'https://kagari.invalid').searchParams.get('url') ?? '';
		return [
			{
				type: 'Image',
				url: src,
				previewUrl: src,
				description: null,
				width: 0,
				height: 0,
				sensitive: false,
			} as unknown as UiMedia,
		];
	}

	function close() {
		routeUrl = null;
	}
</script>

{#if routeUrl}
	{#key routeUrl}
		{#if kind === 'react'}
			<ReactionDialog {routeUrl} onClose={close} />
		{:else if kind === 'image'}
			<MediaViewer media={imageMedia(routeUrl)} onClose={close} />
		{:else}
			<ActionDialog {routeUrl} onClose={close} />
		{/if}
	{/key}
{/if}
