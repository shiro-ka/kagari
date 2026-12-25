<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariHideReplyPresenter } from '@flare/web-presenters/kagariHideReply.svelte';
	import { createKagariDetachQuotePresenter } from '@flare/web-presenters/kagariDetachQuote.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type ConfirmContent = {
		title: string;
		message: string;
		label: string;
		danger: boolean;
	};

	type ConfirmAction = {
		content: () => ConfirmContent | null;
		busy: () => boolean;
		run: (done: (message: string | null) => void) => void;
	};

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const kind = url.pathname.slice('/action/'.length);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const accountType = parseAccountType(param('account'));
	const statusKey = parseMicroBlogKey(param('status'));

	const action = createAction();
	const content = $derived(action?.content() ?? null);
	const busy = $derived(action?.busy() ?? false);

	function createAction(): ConfirmAction | null {
		switch (kind) {
			case 'hide-reply': {
				const requested = url.searchParams.has('hide') ? param('hide') === 'true' : null;
				const presenter = createKagariHideReplyPresenter(accountType, statusKey, requested);
				const target = (): boolean | null => {
					if (requested !== null) return requested;
					const hidden = presenter.hidden;
					return hidden.type === 'Success' ? !hidden.data : null;
				};
				return {
					content: () => {
						const hide = target();
						if (hide === null) return null;
						return hide
							? {
									title: m.kagariHideReplyTitle(),
									message: m.kagariHideReplyMessage(),
									label: m.kagariHideReplyConfirm(),
									danger: true,
								}
							: {
									title: m.kagariHideReplyShowTitle(),
									message: m.kagariHideReplyShowMessage(),
									label: m.kagariHideReplyShowConfirm(),
									danger: false,
								};
					},
					busy: () => presenter.saving,
					run: (done) => {
						const hide = target();
						if (hide === null) return;
						presenter.setHidden(hide, (result) => {
							if (result === 'Done') done(hide ? m.kagariHideReplyHidden() : m.kagariHideReplyShown());
							else if (result === 'TooMany') done(m.kagariHideReplyTooMany());
							else done(m.kagariHideReplyFailed());
						});
					},
				};
			}
			case 'detach-quote': {
				const detach = param('detach') === 'true';
				const presenter = createKagariDetachQuotePresenter(accountType, statusKey, param('quoted'));
				return {
					content: () => {
						if (!presenter.ready) return null;
						return detach
							? {
									title: m.kagariDetachQuoteTitle(),
									message: m.kagariDetachQuoteMessage(),
									label: m.kagariDetachQuoteConfirm(),
									danger: true,
								}
							: {
									title: m.kagariReattachQuoteTitle(),
									message: m.kagariReattachQuoteMessage(),
									label: m.kagariReattachQuoteConfirm(),
									danger: false,
								};
					},
					busy: () => presenter.saving,
					run: (done) =>
						presenter.setDetached(detach, (ok) =>
							done(
								ok
									? detach
										? m.kagariDetachQuoteDone()
										: m.kagariReattachQuoteDone()
									: m.kagariDetachQuoteFailed()
							)
						),
				};
			}
			default:
				return null;
		}
	}

	function confirm(): void {
		action?.run((message) => {
			if (message) onNotice(message);
			onClose();
		});
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box max-w-sm rounded-box">
		{#if content}
			<h2 class="text-lg font-bold">{content.title}</h2>
			<p class="py-4">{content.message}</p>
		{:else}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{/if}
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			{#if content}
				<button
					class="btn"
					class:btn-error={content.danger}
					class:btn-primary={!content.danger}
					type="button"
					disabled={busy}
					onclick={confirm}
				>
					{#if busy}
						<span class="loading loading-spinner loading-sm"></span>
					{/if}
					{content.label}
				</button>
			{/if}
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>
