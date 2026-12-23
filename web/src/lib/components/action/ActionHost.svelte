<script lang="ts">
	import { onMount } from 'svelte';
	import MediaViewer from '$lib/components/media/MediaViewer.svelte';
	import type { UiMedia } from '@flare/web-presenters/timeline.svelte';
	import ActionDialog from './ActionDialog.svelte';
	import ReactionDialog from './ReactionDialog.svelte';
	import QuickAction from './QuickAction.svelte';
	import KagariConfirmDialog from './KagariConfirmDialog.svelte';
	import KagariGateDialog from './KagariGateDialog.svelte';
	import KagariPixivBookmarkDialog from './KagariPixivBookmarkDialog.svelte';
	import KagariPostEditDialog from './KagariPostEditDialog.svelte';
	import KagariPostVersionsDialog from './KagariPostVersionsDialog.svelte';
	import KagariReportDialog from './KagariReportDialog.svelte';
	import KagariSendViaChatDialog from './KagariSendViaChatDialog.svelte';
	import LinkPickerDialog from './LinkPickerDialog.svelte';
	import ReportDialog from './ReportDialog.svelte';

	let routeUrl = $state<string | null>(null);
	let notice = $state<string | null>(null);
	let noticeTimer: ReturnType<typeof setTimeout> | undefined;

	const kind = $derived(routeUrl ? new URL(routeUrl, 'https://kagari.invalid').pathname.slice('/action/'.length) : '');

	onMount(() => {
		const handleRoute = (event: Event) => {
			const url = (event as CustomEvent<string>).detail;
			if (!url.startsWith('/action/')) return;
			event.preventDefault();
			routeUrl = url;
		};
		addEventListener('flare:route', handleRoute);
		return () => removeEventListener('flare:route', handleRoute);
	});

	function imageMedia(value: string): UiMedia[] {
		const src = new URL(value, 'https://kagari.invalid').searchParams.get('url') ?? '';
		return [
			{
				type: 'Image',
				url: src,
				previewUrl: src,
				description: null,
				width: 0,
				height: 0,
				sensitive: false,
			} as unknown as UiMedia,
		];
	}

	function close() {
		routeUrl = null;
	}

	function showNotice(message: string) {
		notice = message;
		clearTimeout(noticeTimer);
		noticeTimer = setTimeout(() => (notice = null), 3000);
	}
</script>

{#if routeUrl}
	{#key routeUrl}
		{#if kind === 'react'}
			<ReactionDialog {routeUrl} onClose={close} />
		{:else if kind === 'image'}
			<MediaViewer media={imageMedia(routeUrl)} onClose={close} />
		{:else if kind === 'pin' || kind === 'mute-thread' || kind === 'feed-feedback' || kind === 'heart-react'}
			<QuickAction {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'hide-reply' || kind === 'detach-quote'}
			<KagariConfirmDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'gate'}
			<KagariGateDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'report' || kind === 'report-user'}
			<KagariReportDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'pixiv-bookmark'}
			<KagariPixivBookmarkDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'post-edit'}
			<KagariPostEditDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'post-versions'}
			<KagariPostVersionsDialog {routeUrl} onClose={close} />
		{:else if kind === 'send-via-chat'}
			<KagariSendViaChatDialog {routeUrl} onClose={close} onNotice={showNotice} />
		{:else if kind === 'link-picker'}
			<LinkPickerDialog {routeUrl} onClose={close} />
		{:else if kind === 'mastodon-report' || kind === 'misskey-report'}
			<ReportDialog {routeUrl} onClose={close} />
		{:else}
			<ActionDialog {routeUrl} onClose={close} />
		{/if}
	{/key}
{/if}

{#if notice}
	<div class="toast toast-center toast-bottom z-50">
		<div class="alert" role="status">{notice}</div>
	</div>
{/if}
