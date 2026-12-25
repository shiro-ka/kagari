<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createMastodonReportPresenter } from '@flare/web-presenters/mastodonReport.svelte';
	import { createMisskeyReportPresenter } from '@flare/web-presenters/misskeyReport.svelte';

	let {
		routeUrl,
		onClose,
		onNotice
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const kind = url.pathname.slice('/action/'.length);
	const param = (name: string) => url.searchParams.get(name) ?? '';
	const accountType = parseAccountType(param('account'));
	const userKey = parseMicroBlogKey(param('user'));
	const status = url.searchParams.get('status');
	const statusKey = status ? parseMicroBlogKey(status) : null;
	const withComment = kind === 'misskey-report';

	const report = withComment
		? (() => {
				const presenter = createMisskeyReportPresenter(accountType, userKey, statusKey);
				return (comment: string, done: (ok: boolean) => void) => presenter.kagariReport(comment, done);
			})()
		: (() => {
				const presenter = createMastodonReportPresenter(accountType, userKey, statusKey);
				return (_comment: string, done: (ok: boolean) => void) => presenter.kagariReport(done);
			})();

	let comment = $state('');

	function submit(): void {
		report(comment, (ok) => onNotice(ok ? m.kagariReportSent() : m.kagariReportFailed()));
		onClose();
	}
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box max-w-sm rounded-box">
		<h2 class="text-lg font-bold">{m.reportTitle()}</h2>
		{#if withComment}
			<label class="flex flex-col gap-2 py-4">
				<span>{m.reportDescription()}</span>
				<textarea class="textarea textarea-bordered w-full" rows="3" bind:value={comment}></textarea>
			</label>
		{:else}
			<p class="py-4">{m.mastodonReportDescription()}</p>
		{/if}
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={onClose}>{m.actionCancel()}</button>
			<button class="btn btn-error" type="button" onclick={submit}>{m.reportTitle()}</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>
