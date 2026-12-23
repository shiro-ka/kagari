<script lang="ts">
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariPinPostPresenter } from '@flare/web-presenters/kagariPinPost.svelte';
	import { createKagariMuteThreadPresenter } from '@flare/web-presenters/kagariMuteThread.svelte';
	import { createKagariFeedFeedbackPresenter } from '@flare/web-presenters/kagariFeedFeedback.svelte';
	import { createKagariHeartReactionPresenter } from '@flare/web-presenters/kagariHeartReaction.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type QuickActionRunner = {
		ready: () => boolean;
		run: (done: (message: string) => void) => void;
	};

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const kind = url.pathname.slice('/action/'.length);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const optionalParam = (name: string) => url.searchParams.get(name);
	const flag = (name: string) => param(name) === 'true';
	const accountType = parseAccountType(param('account'));

	const runner = createRunner();
	let started = false;

	$effect(() => {
		if (started || !runner || !runner.ready()) return;
		started = true;
		runner.run((message) => {
			if (message) onNotice(message);
			onClose();
		});
	});

	function createRunner(): QuickActionRunner | null {
		switch (kind) {
			case 'pin': {
				const pin = flag('pin');
				const presenter = createKagariPinPostPresenter(accountType, parseMicroBlogKey(param('status')));
				return {
					ready: () => presenter.ready,
					run: (done) =>
						presenter.setPinned(pin, (ok) =>
							done(ok ? (pin ? m.kagariPinned() : m.kagariUnpinned()) : m.kagariPinFailed())
						),
				};
			}
			case 'mute-thread': {
				const mute = flag('mute');
				const presenter = createKagariMuteThreadPresenter(accountType, parseMicroBlogKey(param('status')), param('root'));
				return {
					ready: () => presenter.ready,
					run: (done) =>
						presenter.setMuted(mute, (ok) =>
							done(
								ok ? (mute ? m.kagariThreadMuted() : m.kagariThreadUnmuted()) : m.kagariThreadMuteFailed()
							)
						),
				};
			}
			case 'feed-feedback': {
				const more = flag('more');
				const presenter = createKagariFeedFeedbackPresenter(
					accountType,
					param('feed'),
					param('service'),
					parseMicroBlogKey(param('status')).id,
					optionalParam('context'),
					optionalParam('req')
				);
				return {
					ready: () => presenter.ready,
					run: (done) =>
						presenter.send(more, (ok) => done(ok ? m.kagariFeedFeedbackSent() : m.kagariFeedFeedbackFailed())),
				};
			}
			case 'heart-react': {
				const presenter = createKagariHeartReactionPresenter(accountType, parseMicroBlogKey(param('status')));
				return {
					ready: () => presenter.ready,
					run: (done) => {
						presenter.react(Number(param('count')) || 0);
						done('');
					},
				};
			}
			default:
				return null;
		}
	}
</script>
