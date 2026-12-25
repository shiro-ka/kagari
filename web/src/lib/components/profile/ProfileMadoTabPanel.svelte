<script lang="ts">
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { defaultTimelineAppearance } from '$lib/components/UiTimeline/post/postUtils';
	import { m } from '$lib/paraglide/messages.js';
	import { useRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import type { KagariMadoPresenter } from '@flare/web-presenters/profile.svelte';
	import { bindKagariMadoPresenterController } from '@flare/web-presenters/kagariMado.svelte';
	import type { WebPresenterRef as MadoWebPresenterRef } from '@flare/web-presenters/kagariMado.svelte';
	import { untrack } from 'svelte';

	type MadoDate = { relative: string; absolute: string; full: string };
	type MadoBox = {
		uri: string;
		title: string;
		description?: string | null;
		isOpen: boolean;
		url: string;
	};
	type MadoVoice = {
		uri: string;
		body: string;
		boxTitle: string;
		answers: { body: string }[];
		answeredAt: MadoDate;
		url: string;
	};
	type MadoProfile = { boxes: MadoBox[]; voices: MadoVoice[] };

	let {
		presenter,
		profileKey,
		tabKey,
	}: {
		presenter: KagariMadoPresenter;
		profileKey: string;
		tabKey: string;
	} = $props();

	const mado = useRetainedPresenter(
		untrack(() => `profile:kagari-mado:${profileKey}:${tabKey}`),
		() => bindKagariMadoPresenterController(presenter as unknown as MadoWebPresenterRef),
		{ keepRecent: true }
	);
	const environmentSettings = useEnvironmentSettings();
	const timelineAppearanceState = $derived(environmentSettings.timelineAppearance());
	const absoluteTimestamp = $derived(
		timelineAppearanceState.type === 'Success'
			? timelineAppearanceState.data.absoluteTimestamp
			: defaultTimelineAppearance.absoluteTimestamp
	);
	const state = $derived(mado.profile);
	const profile = $derived(
		state.type === 'Success' ? (state.data as unknown as MadoProfile) : null
	);
</script>

<div class="profile-mado-tab-panel">
	{#if state.type === 'Loading'}
		<div class="profile-mado-state"><span class="loading loading-spinner loading-md"></span></div>
	{:else if state.type === 'Error'}
		<div class="profile-mado-state">
			<div class="alert alert-error">
				<span>{m.kagariLoadFailed()}</span>
				<button class="btn btn-sm" type="button" onclick={() => mado.refresh()}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else if profile}
		<section class="profile-mado-section">
			<h3 class="profile-mado-heading">{m.kagariMadoBoxes()}</h3>
			{#each profile.boxes as box (box.uri)}
				<div class="profile-mado-card">
					<div class="profile-mado-box-title">
						<span class="profile-mado-title">{box.title}</span>
						<span class="badge badge-sm badge-ghost">
							{box.isOpen ? m.kagariMadoOpen() : m.kagariMadoClosed()}
						</span>
					</div>
					{#if box.description}
						<p class="profile-mado-caption">{box.description}</p>
					{/if}
					{#if box.isOpen}
						<a class="btn btn-sm btn-soft btn-primary self-start" href={box.url} target="_blank" rel="noopener">
							{m.kagariMadoSendVoice()}
						</a>
					{/if}
				</div>
			{/each}
		</section>
		<section class="profile-mado-section">
			<h3 class="profile-mado-heading">{m.kagariMadoAnsweredVoices()}</h3>
			{#if profile.voices.length === 0}
				<div class="profile-mado-state"><span>{m.kagariMadoNoAnsweredVoices()}</span></div>
			{:else}
				{#each profile.voices as voice (voice.uri)}
					<a class="profile-mado-card profile-mado-voice" href={voice.url} target="_blank" rel="noopener">
						<span class="profile-mado-label">{m.kagariMadoVoice()}</span>
						<p class="profile-mado-body">{voice.body}</p>
						{#each voice.answers as answer, index (index)}
							<span class="profile-mado-label">{m.kagariMadoAnswer()}</span>
							<p class="profile-mado-body">{answer.body}</p>
						{/each}
						<span class="profile-mado-caption profile-mado-footer">
							<span class="profile-mado-footer-box">{voice.boxTitle}</span>
							<span>・</span>
							<time datetime={voice.answeredAt.full} title={voice.answeredAt.full}>
								{absoluteTimestamp ? voice.answeredAt.absolute : voice.answeredAt.relative}
							</time>
						</span>
					</a>
				{/each}
			{/if}
		</section>
	{/if}
</div>

<style>
	.profile-mado-tab-panel {
		min-width: 0;
		display: grid;
		gap: 0.5rem;
		padding: 0.5rem 1rem 1rem;
	}

	.profile-mado-section {
		display: grid;
		gap: 0.5rem;
		min-width: 0;
	}

	.profile-mado-heading {
		font-size: 0.875rem;
		font-weight: 600;
		padding-top: 0.5rem;
	}

	.profile-mado-card {
		display: flex;
		flex-direction: column;
		gap: 0.375rem;
		min-width: 0;
		padding: 0.75rem;
		border: 1px solid var(--kagari-line);
		border-radius: var(--radius-box);
		color: inherit;
		text-decoration: none;
	}

	.profile-mado-voice:hover {
		background: var(--color-base-200);
	}

	.profile-mado-box-title {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		min-width: 0;
	}

	.profile-mado-title {
		font-weight: 700;
		overflow-wrap: anywhere;
	}

	.profile-mado-label {
		font-size: 0.75rem;
		font-weight: 700;
		color: var(--color-primary);
	}

	.profile-mado-body {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.profile-mado-caption {
		font-size: 0.75rem;
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.profile-mado-footer {
		display: flex;
		gap: 0.25rem;
		min-width: 0;
		white-space: nowrap;
	}

	.profile-mado-footer-box {
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.profile-mado-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 1rem;
	}
</style>
