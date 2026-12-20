<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiProfileMark } from '@flare/web-presenters/timeline.svelte';

	let { marks, size = 14 }: { marks: UiProfileMark[]; size?: number } = $props();

	const environmentSettings = useEnvironmentSettings();
	const globalAppearanceState = $derived(environmentSettings.globalAppearance());
	const badge = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.kagariVerifiedBadge : 'Off'
	);
</script>

{#if badge !== 'Off' && marks.includes('Verified')}
	<span class="verified-check" class:verified-on={badge === 'On'} title={m.profileMarkVerified()}>
		<FaIcon
			name={marks.includes('KagariTrustedVerifier') ? 'KagariTrustedVerifier' : 'Verified'}
			{size}
		/>
	</span>
{/if}

<style>
	.verified-check {
		display: inline-grid;
		flex: 0 0 auto;
		place-items: center;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		line-height: 1;
	}

	.verified-check.verified-on {
		color: #1083fe;
	}
</style>
