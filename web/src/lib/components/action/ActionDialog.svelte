<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createDeleteStatusPresenter } from '@flare/web-presenters/deleteStatus.svelte';
	import { createBlockUserPresenter } from '@flare/web-presenters/blockUser.svelte';
	import { createUnblockUserPresenter } from '@flare/web-presenters/unblockUser.svelte';
	import { createMuteUserPresenter } from '@flare/web-presenters/muteUser.svelte';
	import { createUnmuteUserPresenter } from '@flare/web-presenters/unmuteUser.svelte';

	let {
		routeUrl,
		onClose,
		onNotice
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Confirm = {
		title: string;
		message: string;
		label: string;
		danger: boolean;
		failed: string;
		run: (done: (ok: boolean) => void) => void;
	};
	type ShareLink = { label: string; url: string };

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const kind = url.pathname.slice('/action/'.length);
	const param = (name: string) => url.searchParams.get(name) ?? '';

	const confirm: Confirm | null = createConfirm();
	const shareLinks: ShareLink[] = kind === 'share' ? createShareLinks() : [];
	let copiedUrl = $state<string | null>(null);

	function createConfirm(): Confirm | null {
		switch (kind) {
			case 'delete': {
				const presenter = createDeleteStatusPresenter(
					parseAccountType(param('account')),
					parseMicroBlogKey(param('status'))
				);
				return {
					title: m.actionDelete(),
					message: m.actionDialogDeleteMessage(),
					label: m.actionDelete(),
					danger: true,
					failed: m.actionDeleteFailed(),
					run: (done) => presenter.kagariDelete(done)
				};
			}
			case 'block': {
				const presenter = createBlockUserPresenter(userAccount(), parseMicroBlogKey(param('user')));
				return {
					title: m.actionDialogBlockTitle(),
					message: m.actionDialogBlockMessage(),
					label: m.actionBlock(),
					danger: true,
					failed: m.kagariModerationFailed(),
					run: (done) => presenter.kagariConfirm(done)
				};
			}
			case 'unblock': {
				const presenter = createUnblockUserPresenter(userAccount(), parseMicroBlogKey(param('user')));
				return {
					title: m.actionDialogUnblockTitle(),
					message: m.actionDialogUnblockMessage(),
					label: m.actionUnblock(),
					danger: false,
					failed: m.kagariModerationReleaseFailed(),
					run: (done) => presenter.kagariConfirm(done)
				};
			}
			case 'mute': {
				const presenter = createMuteUserPresenter(userAccount(), parseMicroBlogKey(param('user')));
				return {
					title: m.actionDialogMuteTitle(),
					message: m.actionDialogMuteMessage(),
					label: m.actionMute(),
					danger: true,
					failed: m.kagariModerationFailed(),
					run: (done) => presenter.kagariConfirm(done)
				};
			}
			case 'unmute': {
				const presenter = createUnmuteUserPresenter(userAccount(), parseMicroBlogKey(param('user')));
				return {
					title: m.actionDialogUnmuteTitle(),
					message: m.actionDialogUnmuteMessage(),
					label: m.actionUnmute(),
					danger: false,
					failed: m.kagariModerationReleaseFailed(),
					run: (done) => presenter.kagariConfirm(done)
				};
			}
			default:
				return null;
		}
	}

	function userAccount() {
		return { type: 'Specific' as const, accountKey: parseMicroBlogKey(param('account')) };
	}

	function createShareLinks(): ShareLink[] {
		const links: ShareLink[] = [{ label: '', url: param('url') }];
		if (param('fx')) links.push({ label: m.actionFxShare(), url: param('fx') });
		if (param('fixvx')) links.push({ label: m.actionFixvxShare(), url: param('fixvx') });
		return links.filter((link) => link.url);
	}

	function runConfirm(): void {
		const current = confirm;
		if (current) {
			current.run((ok) => {
				if (!ok) onNotice(current.failed);
			});
		}
		onClose();
	}

	async function copy(link: ShareLink): Promise<void> {
		try {
			await navigator.clipboard.writeText(link.url);
			copiedUrl = link.url;
		} catch {
			copiedUrl = null;
			onNotice(m.actionCopyFailed());
		}
	}

	function share(link: ShareLink): void {
		navigator.share?.({ url: link.url }).catch(() => {});
	}

	const canShare = typeof navigator !== 'undefined' && typeof navigator.share === 'function';
</script>

{#if confirm}
	<dialog class="modal" use:modal={onClose}>
		<div class="modal-box max-w-sm rounded-box">
			<h2 class="text-lg font-bold">{confirm.title}</h2>
			<p class="py-4">{confirm.message}</p>
			<div class="modal-action">
				<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
				<button
					class="btn"
					class:btn-error={confirm.danger}
					class:btn-primary={!confirm.danger}
					type="button"
					onclick={runConfirm}
				>
					{confirm.label}
				</button>
			</div>
		</div>
		<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
	</dialog>
{:else if shareLinks.length > 0}
	<dialog class="modal" use:modal={onClose}>
		<div class="modal-box max-w-md rounded-box">
			<h2 class="text-lg font-bold">{m.actionShare()}</h2>
			<ul class="share-links">
				{#each shareLinks as link (link.url)}
					<li>
						{#if link.label}
							<span class="text-sm font-semibold">{link.label}</span>
						{/if}
						<span class="share-url text-sm opacity-70">{link.url}</span>
						<div class="flex gap-2">
							<button class="btn btn-sm" type="button" onclick={() => copy(link)}>
								{copiedUrl === link.url ? m.actionLinkCopied() : m.actionCopyLink()}
							</button>
							{#if canShare}
								<button class="btn btn-sm btn-ghost" type="button" onclick={() => share(link)}>
									{m.actionShare()}
								</button>
							{/if}
						</div>
					</li>
				{/each}
			</ul>
			<div class="modal-action">
				<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			</div>
		</div>
		<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
	</dialog>
{/if}

<style>
	.share-links {
		display: flex;
		flex-direction: column;
		gap: 1rem;
		padding-block: 1rem;
	}

	.share-links li {
		display: flex;
		flex-direction: column;
		gap: 0.25rem;
		min-width: 0;
	}

	.share-url {
		overflow-wrap: anywhere;
		user-select: all;
	}
</style>
