<script lang="ts">
	import { m } from '$lib/paraglide/messages.js';
	import {
		KAGARI_GATE_MAX_RULES,
		kagariGateEmptySome,
		kagariGateRuleCount,
		kagariGateSomeIsEmpty,
		type KagariGateListItem,
		type KagariGateReply,
		type KagariGateSome,
	} from './kagariGate';

	let {
		reply,
		lists,
		listsFailed = false,
		onchange,
		onShowLists,
		onRetryLists = onShowLists,
	}: {
		reply: KagariGateReply;
		lists: KagariGateListItem[] | null;
		listsFailed?: boolean;
		onchange: (reply: KagariGateReply) => void;
		onShowLists: () => void;
		onRetryLists?: () => void;
	} = $props();

	let showLists = $state(false);

	const some = $derived<KagariGateSome>(reply.type === 'some' ? reply : kagariGateEmptySome);
	const full = $derived(kagariGateRuleCount(some) >= KAGARI_GATE_MAX_RULES);

	function update(change: Partial<Omit<KagariGateSome, 'type'>>): void {
		const next: KagariGateSome = { ...some, ...change };
		onchange(kagariGateSomeIsEmpty(next) ? { type: 'anyone' } : next);
	}

	function toggleList(uri: string, checked: boolean): void {
		update({ lists: checked ? [...some.lists, uri] : some.lists.filter((value) => value !== uri) });
	}

	function toggleShowLists(): void {
		showLists = !showLists;
		if (showLists) onShowLists();
	}
</script>

<p class="text-sm font-semibold opacity-70">{m.kagariGateReplyTitle()}</p>
<div class="join py-1">
	<button
		class="btn btn-sm join-item"
		class:btn-primary={reply.type === 'anyone'}
		type="button"
		aria-pressed={reply.type === 'anyone'}
		onclick={() => onchange({ type: 'anyone' })}
	>
		{m.kagariGateAnyone()}
	</button>
	<button
		class="btn btn-sm join-item"
		class:btn-primary={reply.type === 'nobody'}
		type="button"
		aria-pressed={reply.type === 'nobody'}
		onclick={() => onchange({ type: 'nobody' })}
	>
		{m.kagariGateNobody()}
	</button>
</div>
<label class="label cursor-pointer justify-start gap-3 py-1">
	<input
		class="checkbox checkbox-sm"
		type="checkbox"
		checked={some.followers}
		disabled={!some.followers && full}
		onchange={(event) => update({ followers: event.currentTarget.checked })}
	/>
	<span>{m.kagariGateFollowers()}</span>
</label>
<label class="label cursor-pointer justify-start gap-3 py-1">
	<input
		class="checkbox checkbox-sm"
		type="checkbox"
		checked={some.following}
		disabled={!some.following && full}
		onchange={(event) => update({ following: event.currentTarget.checked })}
	/>
	<span>{m.kagariGateFollowing()}</span>
</label>
<label class="label cursor-pointer justify-start gap-3 py-1">
	<input
		class="checkbox checkbox-sm"
		type="checkbox"
		checked={some.mentioned}
		disabled={!some.mentioned && full}
		onchange={(event) => update({ mentioned: event.currentTarget.checked })}
	/>
	<span>{m.kagariGateMentioned()}</span>
</label>
<button class="btn btn-ghost btn-sm justify-start" type="button" onclick={toggleShowLists}>
	{m.kagariGateLists({ count: some.lists.length })}
</button>
{#if showLists}
	{#if lists == null && listsFailed}
		<div class="flex items-center gap-2 px-3">
			<p class="flex-1 text-sm text-error">{m.kagariGateListsFailed()}</p>
			<button class="btn btn-ghost btn-xs" type="button" onclick={onRetryLists}>{m.actionRetry()}</button>
		</div>
	{:else if lists == null}
		<span class="loading loading-spinner loading-sm m-2"></span>
	{:else if lists.length === 0}
		<p class="px-3 text-sm opacity-70">{m.kagariGateListsEmpty()}</p>
	{:else}
		{#each lists as item (item.uri)}
			{@const checked = some.lists.includes(item.uri)}
			<label class="label cursor-pointer justify-start gap-3 py-1 pl-3">
				<input
					class="checkbox checkbox-sm"
					type="checkbox"
					{checked}
					disabled={!checked && full}
					onchange={(event) => toggleList(item.uri, event.currentTarget.checked)}
				/>
				<span>{item.name}</span>
			</label>
		{/each}
	{/if}
{/if}
