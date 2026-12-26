<script lang="ts">
	let { text, detail = null }: { text: string; detail?: string | null } = $props();
</script>

<span class="kagari-error-text">
	<span>{text}</span>
	{#if detail}
		<span class="text-sm opacity-80">{detail}</span>
	{/if}
</span>

<style>
	.kagari-error-text {
		display: grid;
		min-width: 0;
		gap: 0.125rem;
		overflow-wrap: anywhere;
	}
</style>
