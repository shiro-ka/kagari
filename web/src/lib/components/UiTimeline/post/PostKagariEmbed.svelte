<script lang="ts">
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { KagariEmbed, KagariEmbedKind, KagariEmbedReason } from '@flare/web-presenters/timeline.svelte';
	import PostMadoVoice from './PostMadoVoice.svelte';
	import PostTokimekiPoll from './PostTokimekiPoll.svelte';

	let {
		embed,
		accountType,
		replacesCard = $bindable(false),
	}: { embed: KagariEmbed; accountType: unknown; replacesCard?: boolean } = $props();

	const deepLink = useDeepLink();

	function kindLabel(kind: KagariEmbedKind): string {
		switch (kind) {
			case 'Feed':
				return m.kagariEmbedFeed();
			case 'UserList':
				return m.kagariEmbedUserList();
			case 'ModerationList':
				return m.kagariEmbedModerationList();
			case 'StarterPack':
				return m.kagariEmbedStarterPack();
			case 'Labeler':
				return m.kagariEmbedLabeler();
		}
	}

	function reasonLabel(reason: KagariEmbedReason): string {
		switch (reason) {
			case 'Deleted':
				return m.kagariEmbedDeleted();
			case 'Blocked':
				return m.kagariEmbedBlocked();
			case 'RemovedByAuthor':
				return m.kagariEmbedRemovedByAuthor();
			case 'RemovedByYou':
				return m.kagariEmbedRemovedByYou();
		}
	}

	const subtitle = $derived(
		embed.type === 'Card'
			? [
					kindLabel(embed.kind),
					`@${embed.creatorHandle}`,
					embed.likeCount == null ? null : m.kagariEmbedLikes({ value: String(embed.likeCount) }),
				]
					.filter((part): part is string => part !== null)
					.join(m.kagariEmbedSeparator())
			: ''
	);

	function open(event: MouseEvent, url: string): void {
		event.stopPropagation();
		deepLink.handle(url);
	}
</script>

{#if embed.type === 'Card'}
	<button class="kagari-embed rounded-box border border-kagari-line" type="button" onclick={(event) => open(event, embed.url)}>
		<span class="kagari-embed-avatar rounded-field">
			{#if embed.avatar}
				<img src={embed.avatar.previewUrl} alt="" loading="lazy" />
			{/if}
		</span>
		<span class="kagari-embed-copy">
			<span class="kagari-embed-title">{embed.title}</span>
			<span class="kagari-embed-subtitle">{subtitle}</span>
		</span>
	</button>
{:else if embed.type === 'Unavailable'}
	<p class="kagari-embed-unavailable rounded-box border border-kagari-line">{reasonLabel(embed.reason)}</p>
{:else if embed.type === 'MadoVoice'}
	<PostMadoVoice {accountType} {embed} bind:shown={replacesCard} />
{:else if embed.type === 'TokimekiPoll'}
	<PostTokimekiPoll {accountType} {embed} bind:shown={replacesCard} />
{/if}

<style>
	.kagari-embed {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		width: 100%;
		padding: 0.75rem;
		text-align: start;
		background: transparent;
		cursor: pointer;
	}

	.kagari-embed:hover {
		background: var(--color-base-200);
	}

	.kagari-embed-avatar {
		flex: none;
		width: 44px;
		height: 44px;
		overflow: hidden;
		background: var(--color-base-300);
	}

	.kagari-embed-avatar img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.kagari-embed-copy {
		display: flex;
		flex: 1;
		flex-direction: column;
		gap: 2px;
		min-width: 0;
	}

	.kagari-embed-title,
	.kagari-embed-subtitle {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.kagari-embed-title {
		font-weight: 700;
	}

	.kagari-embed-subtitle,
	.kagari-embed-unavailable {
		font-size: 0.8125rem;
		opacity: 0.7;
	}

	.kagari-embed-unavailable {
		margin: 0;
		padding: 0.75rem;
	}
</style>
