<script lang="ts">
	import { onMount } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';

	let visible = $state(false);

	onMount(() => {
		if (typeof BroadcastChannel === 'undefined') return;
		const channel = new BroadcastChannel('kagari-sqlite-storage');
		channel.onmessage = (event) => {
			if (Array.isArray(event.data?.memoryFiles) && event.data.memoryFiles.length > 0) visible = true;
		};
		channel.postMessage('ask');
		return () => channel.close();
	});
</script>

{#if visible}
	<div class="toast toast-center toast-top z-50">
		<div class="alert alert-warning max-w-md whitespace-normal" role="alert">
			<span>{m.kagariStorageUnavailable()}</span>
			<button class="btn btn-ghost btn-sm" type="button" onclick={() => (visible = false)}>{m.close()}</button>
		</div>
	</div>
{/if}
