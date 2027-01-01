<script lang="ts">
	import { m } from '$lib/paraglide/messages.js';
	import { createKagariTokimekiPollPresenter } from '@flare/web-presenters/kagariTokimekiPoll.svelte';

	type PollEmbed = { did: string; rkey: string; url: string; optionCount?: number | null };
	type PollOption = { index: number; text: string; count: number };
	type Poll = {
		url: string;
		options: PollOption[];
		totalVotes: number;
		isEnded: boolean;
		endsAtMillis?: number | null;
		myVote?: number | null;
		showsResults: boolean;
	};

	let {
		accountType,
		embed,
		shown = $bindable(false),
	}: { accountType: unknown; embed: PollEmbed; shown?: boolean } = $props();

	const presenter = createKagariTokimekiPollPresenter(
		accountType as Parameters<typeof createKagariTokimekiPollPresenter>[0],
		embed.did,
		embed.rkey,
		embed.url,
		embed.optionCount ?? null
	);
	const poll = $derived(presenter.poll ? (presenter.poll as unknown as Poll) : null);

	$effect(() => {
		shown = poll !== null;
	});

	function percent(option: PollOption, total: number): number {
		return total > 0 ? Math.round((option.count * 100) / total) : 0;
	}

	function remaining(target: Poll): string | null {
		const left = target.endsAtMillis == null ? null : Number(target.endsAtMillis) - Date.now();
		if (target.isEnded || (left !== null && left <= 0)) return m.kagariTokimekiEnded();
		if (left === null) return null;
		const minutes = Math.floor(left / 60000);
		const hours = Math.floor(minutes / 60);
		const days = Math.floor(hours / 24);
		if (days >= 1) return m.kagariTokimekiDaysLeft({ value: String(days) });
		if (hours >= 1) return m.kagariTokimekiHoursLeft({ value: String(hours) });
		return m.kagariTokimekiMinutesLeft({ value: String(Math.max(1, minutes)) });
	}

	const summary = $derived(
		poll
			? [m.kagariTokimekiVotes({ value: String(poll.totalVotes) }), remaining(poll)]
					.filter((part): part is string => part !== null)
					.join(m.kagariEmbedSeparator())
			: ''
	);
	const failure = $derived(
		presenter.failure === 'Vote'
			? m.kagariTokimekiVoteFailed()
			: presenter.failure === 'Cancel'
				? m.kagariTokimekiCancelFailed()
				: null
	);
</script>

{#if poll}
	<div class="tokimeki-poll rounded-box border border-kagari-line">
		{#each poll.options as option, index (option.index)}
			{@const value = percent(option, poll.totalVotes)}
			{@const mine = poll.myVote === index}
			{@const selected = presenter.selected === index}
			<button
				class="tokimeki-option"
				class:tokimeki-selected={selected}
				type="button"
				aria-pressed={selected}
				disabled={!presenter.canVote}
				onclick={(event) => {
					event.stopPropagation();
					presenter.select(index);
				}}
			>
				{#if poll.showsResults}
					<span
						class="tokimeki-bar"
						class:tokimeki-bar-mine={mine}
						style:width={`${Math.min(100, Math.max(0, value))}%`}
					></span>
				{/if}
				{#if presenter.canVote}
					<input class="radio radio-sm" type="radio" checked={selected} tabindex="-1" aria-hidden="true" />
				{/if}
				<span class="tokimeki-text">{option.text}</span>
				{#if mine}
					<span class="badge badge-sm badge-ghost">{m.kagariTokimekiVoted()}</span>
				{/if}
				{#if poll.showsResults}
					<span class="tokimeki-percent">{value}%</span>
				{/if}
			</button>
		{/each}
		<div class="tokimeki-footer">
			<a
				class="tokimeki-summary"
				href={poll.url}
				target="_blank"
				rel="noopener"
				onclick={(event) => event.stopPropagation()}>{summary}</a
			>
			{#if presenter.canVote}
				<button
					class="btn btn-soft btn-primary btn-sm"
					type="button"
					disabled={presenter.busy || presenter.selected == null}
					onclick={(event) => {
						event.stopPropagation();
						presenter.vote();
					}}
				>
					{m.kagariTokimekiVote()}
				</button>
			{/if}
			{#if presenter.canCancel}
				<button
					class="btn btn-ghost btn-sm"
					type="button"
					disabled={presenter.busy}
					onclick={(event) => {
						event.stopPropagation();
						presenter.cancel();
					}}
				>
					{m.kagariTokimekiCancel()}
				</button>
			{/if}
		</div>
		{#if failure}
			<p class="tokimeki-failure">{failure}</p>
		{/if}
	</div>
{/if}

<style>
	.tokimeki-poll {
		display: grid;
		gap: 0.375rem;
		min-width: 0;
		padding: 0.75rem;
	}

	.tokimeki-option {
		position: relative;
		display: flex;
		align-items: center;
		gap: 0.5rem;
		width: 100%;
		min-width: 0;
		overflow: hidden;
		padding: 0.5rem 0.625rem;
		border: 1px solid var(--kagari-line);
		border-radius: var(--radius-field);
		color: inherit;
		text-align: start;
	}

	.tokimeki-option:disabled {
		cursor: default;
	}

	.tokimeki-selected {
		border: 2px solid var(--color-primary);
	}

	.tokimeki-bar {
		position: absolute;
		inset: 0 auto 0 0;
		background: color-mix(in oklab, var(--color-primary) 12%, transparent);
	}

	.tokimeki-bar-mine {
		background: color-mix(in oklab, var(--color-primary) 28%, transparent);
	}

	.tokimeki-option > :not(.tokimeki-bar) {
		position: relative;
	}

	.tokimeki-text {
		flex: 1;
		min-width: 0;
		overflow-wrap: anywhere;
	}

	.tokimeki-percent {
		font-size: 0.75rem;
		font-weight: 600;
	}

	.tokimeki-footer {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		min-width: 0;
		padding-top: 0.125rem;
	}

	.tokimeki-summary {
		flex: 1;
		min-width: 0;
		overflow: hidden;
		font-size: 0.75rem;
		opacity: 0.6;
		text-overflow: ellipsis;
		white-space: nowrap;
		color: inherit;
		text-decoration: none;
	}

	.tokimeki-failure {
		font-size: 0.75rem;
		color: var(--color-error);
	}
</style>
