<script lang="ts">
	import { page } from '$app/state';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import {
		createKagariMuteWordsPresenterController,
		type KagariWebMuteWord,
	} from '@flare/web-presenters/kagariMuteWords.svelte';

	const DURATIONS = [
		{ hours: 0, label: () => m.kagariMuteWordsForever() },
		{ hours: 24, label: () => m.kagariMuteWords24h() },
		{ hours: 24 * 7, label: () => m.kagariMuteWords7d() },
		{ hours: 24 * 30, label: () => m.kagariMuteWords30d() },
	];

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const muteWords = useReactiveRetainedPresenter(
		() => `mute-words:${routeAccountKey}`,
		() => createKagariMuteWordsPresenterController(parseMicroBlogKey(routeAccountKey))
	);
	const words = $derived(muteWords.words);

	let input = $state('');
	let tagOnly = $state(false);
	let durationHours = $state(0);
	let excludeFollowing = $state(false);
	let failed = $state(false);

	function add(event: SubmitEvent) {
		event.preventDefault();
		const value = input.trim();
		if (!value || muteWords.saving) return;
		failed = false;
		muteWords.add(value, tagOnly, excludeFollowing, durationHours, (ok) => {
			if (ok) input = '';
			else failed = true;
		});
	}

	function remove(word: KagariWebMuteWord) {
		failed = false;
		muteWords.remove(word.value, word.tagOnly, (ok) => {
			if (!ok) failed = true;
		});
	}

	function summary(word: KagariWebMuteWord): string {
		const parts = [word.tagOnly ? m.kagariMuteWordsTagsOnly() : m.kagariMuteWordsContentAndTags()];
		if (word.expiresAtMillis === null) {
			parts.push(m.kagariMuteWordsForever());
		} else {
			const left = word.expiresAtMillis - Date.now();
			const hours = Math.floor(left / 3_600_000);
			if (left < 0) parts.push(m.kagariMuteWordsExpired());
			else if (hours >= 24) parts.push(m.kagariMuteWordsDaysLeft({ count: Math.floor(hours / 24) }));
			else parts.push(m.kagariMuteWordsHoursLeft({ count: Math.max(1, hours) }));
		}
		if (word.excludeFollowing) parts.push(m.kagariMuteWordsExcludeFollowing());
		return parts.join(m.kagariEmbedSeparator());
	}
</script>

<svelte:head>
	<title>{m.kagariMuteWordsTitle()} | kagari</title>
</svelte:head>

<div class="mute-words-page bg-base-200">
	<AppTopBar title={m.kagariMuteWordsTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="mute-words-content">
		{#if words.type === 'Loading'}
			<div class="mute-words-state"><span class="loading loading-spinner loading-md"></span></div>
		{:else if words.type === 'Error'}
			<div class="alert alert-error">
				<span>{m.kagariLoadFailed()}</span>
				<button class="btn btn-ghost btn-sm" type="button" onclick={() => muteWords.retry()}>{m.actionRetry()}</button>
			</div>
		{:else}
			<form class="mute-words-form rounded-box border border-kagari-line bg-base-100" onsubmit={add}>
				<input
					class="input w-full"
					type="text"
					placeholder={m.kagariMuteWordsInput()}
					aria-label={m.kagariMuteWordsInput()}
					bind:value={input}
				/>
				<span class="mute-words-label">{m.kagariMuteWordsTarget()}</span>
				<div class="mute-words-chips">
					<button class="btn btn-sm" class:btn-primary={!tagOnly} type="button" aria-pressed={!tagOnly} onclick={() => (tagOnly = false)}>
						{m.kagariMuteWordsContentAndTags()}
					</button>
					<button class="btn btn-sm" class:btn-primary={tagOnly} type="button" aria-pressed={tagOnly} onclick={() => (tagOnly = true)}>
						{m.kagariMuteWordsTagsOnly()}
					</button>
				</div>
				<span class="mute-words-label">{m.kagariMuteWordsDuration()}</span>
				<div class="mute-words-chips">
					{#each DURATIONS as item (item.hours)}
						<button
							class="btn btn-sm"
							class:btn-primary={durationHours === item.hours}
							type="button"
							aria-pressed={durationHours === item.hours}
							onclick={() => (durationHours = item.hours)}
						>
							{item.label()}
						</button>
					{/each}
				</div>
				<label class="mute-words-check">
					<input class="checkbox checkbox-sm" type="checkbox" bind:checked={excludeFollowing} />
					<span>{m.kagariMuteWordsExcludeFollowing()}</span>
				</label>
				{#if failed}
					<p class="text-error" role="alert">{m.kagariMuteWordsFailed()}</p>
				{/if}
				<button class="btn btn-primary btn-sm mute-words-add" type="submit" disabled={!input.trim() || muteWords.saving}>
					{m.kagariMuteWordsAdd()}
				</button>
			</form>

			{#if words.data.length === 0}
				<p class="mute-words-empty">{m.kagariMuteWordsEmpty()}</p>
			{:else}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{#each words.data as word, index (`${index}:${word.tagOnly}:${word.value}`)}
						<div class="list-row mute-words-row">
							<div class="mute-words-copy">
								<span class="mute-words-value">{word.value}</span>
								<span class="mute-words-summary">{summary(word)}</span>
							</div>
							<button
								class="btn btn-ghost btn-square btn-sm"
								type="button"
								aria-label={m.actionDelete()}
								disabled={muteWords.saving}
								onclick={() => remove(word)}
							>
								<FaIcon name="Delete" size={14} />
							</button>
						</div>
					{/each}
				</div>
			{/if}
		{/if}
	</div>
</div>

<style>
	.mute-words-page {
		min-height: 100vh;
	}

	.mute-words-content {
		display: grid;
		gap: 1rem;
		padding: 1rem;
	}

	.mute-words-state {
		display: grid;
		place-items: center;
		padding: 2rem;
	}

	.mute-words-form {
		display: grid;
		gap: 0.6rem;
		padding: 1rem;
	}

	.mute-words-label {
		color: color-mix(in oklab, var(--color-base-content) 64%, transparent);
		font-size: 0.8rem;
		font-weight: 600;
	}

	.mute-words-chips {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	.mute-words-check {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		font-size: 0.9rem;
	}

	.mute-words-add {
		justify-self: end;
	}

	.mute-words-empty {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 56%, transparent);
		font-size: 0.9rem;
	}

	.mute-words-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
	}

	.mute-words-copy {
		display: grid;
		gap: 0.15rem;
		min-width: 0;
	}

	.mute-words-value {
		font-weight: 600;
		overflow-wrap: anywhere;
	}

	.mute-words-summary {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}
</style>
