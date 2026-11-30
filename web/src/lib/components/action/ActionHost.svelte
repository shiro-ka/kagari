<script lang="ts">
	import { onMount } from 'svelte';
	import ActionDialog from './ActionDialog.svelte';

	let routeUrl = $state<string | null>(null);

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
</script>

{#if routeUrl}
	{#key routeUrl}
		<ActionDialog {routeUrl} onClose={() => (routeUrl = null)} />
	{/key}
{/if}
