<script lang="ts">
	import { m } from '$lib/paraglide/messages.js';
	import { createKagariMadoVoicePresenter } from '@flare/web-presenters/kagariMadoVoice.svelte';

	type MadoVoiceEmbed = { handle: string; rkey: string; url: string; ownerDid?: string | null };
	type MadoVoice = { body: string; boxTitle: string; answers: { body: string }[]; url: string };

	let {
		accountType,
		embed,
		shown = $bindable(false),
	}: { accountType: unknown; embed: MadoVoiceEmbed; shown?: boolean } = $props();

	const presenter = createKagariMadoVoicePresenter(
		accountType as Parameters<typeof createKagariMadoVoicePresenter>[0],
		embed.handle,
		embed.rkey,
		embed.url,
		embed.ownerDid ?? null
	);
	const voice = $derived(
		presenter.voice.type === 'Success' ? (presenter.voice.data as unknown as MadoVoice) : null
	);

	$effect(() => {
		shown = voice !== null;
	});
</script>

{#if voice}
	<a
		class="mado-voice rounded-box border border-kagari-line"
		href={voice.url}
		target="_blank"
		rel="noopener"
		onclick={(event) => event.stopPropagation()}
	>
		<span class="mado-voice-label">{m.kagariMadoVoice()}</span>
		<span class="mado-voice-body">{voice.body}</span>
		{#each voice.answers as answer, index (index)}
			<span class="mado-voice-label">{m.kagariMadoAnswer()}</span>
			<span class="mado-voice-body">{answer.body}</span>
		{/each}
		<span class="mado-voice-footer">Mado{m.kagariEmbedSeparator()}{voice.boxTitle}</span>
	</a>
{/if}

<style>
	.mado-voice {
		display: flex;
		flex-direction: column;
		gap: 0.375rem;
		min-width: 0;
		padding: 0.75rem;
		color: inherit;
		text-decoration: none;
	}

	.mado-voice:hover {
		background: var(--color-base-200);
	}

	.mado-voice-label {
		font-size: 0.75rem;
		font-weight: 700;
		color: var(--color-primary);
	}

	.mado-voice-body {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.mado-voice-footer {
		overflow: hidden;
		font-size: 0.75rem;
		opacity: 0.6;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
</style>
