<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import UgoiraFrames from '$lib/components/media/UgoiraFrames.svelte';
	import { downloadWithExtension, fetchableFromPage } from '$lib/extension/downloads';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiMedia } from '@flare/web-presenters/timeline.svelte';
	import { createKagariImageTranslationPresenter } from '@flare/web-presenters/kagariImageTranslation.svelte';
	import { imageTranslationError } from '$lib/components/media/imageTranslationText';
	import { requestHostAccess } from '$lib/extension/hostAccess.svelte';
	import { onMount, untrack, type Snippet } from 'svelte';

	let {
		media,
		index = 0,
		onClose,
		aside = null,
	}: {
		media: UiMedia[];
		index?: number;
		onClose: () => void;
		aside?: Snippet | null;
	} = $props();

	let dialog: HTMLDialogElement | undefined = $state();
	let video: HTMLVideoElement | undefined = $state();
	let current = $state(untrack(() => index));

	const item = $derived(media[current]);
	const hasMany = $derived(media.length > 1);
	const saveUrl = $derived(item ? downloadSource(item) : null);
	const imageTranslation = createKagariImageTranslationPresenter(null);
	type TranslatableImage = Parameters<typeof imageTranslation.toggle>[0];
	const translation = $derived(
		item?.type === 'Image' ? imageTranslation.items.find((entry: { url: string }) => entry.url === item.url) : undefined
	);
	const canTranslate = $derived(
		item?.type === 'Image' && (imageTranslation.configured || translation?.translatedUrl != null)
	);
	const translatedSource = $derived(
		translation?.showingTranslated && translation.translatedUrl ? translation.translatedUrl : null
	);

	function withServiceAccess(run: () => void): void {
		const serviceUrl = imageTranslation.serviceUrl;
		if (!serviceUrl || translation?.showingTranslated) {
			run();
			return;
		}
		void requestHostAccess(serviceUrl).then((granted) => {
			if (granted) run();
		});
	}

	function toggleTranslation(): void {
		if (item?.type !== 'Image') return;
		const target = item as unknown as TranslatableImage;
		if (translation?.translatedUrl) {
			imageTranslation.toggle(target);
			return;
		}
		withServiceAccess(() => imageTranslation.toggle(target));
	}

	function regenerateTranslation(): void {
		if (item?.type !== 'Image') return;
		const target = item as unknown as TranslatableImage;
		const serviceUrl = imageTranslation.serviceUrl;
		if (!serviceUrl) {
			imageTranslation.regenerate(target);
			return;
		}
		void requestHostAccess(serviceUrl).then((granted) => {
			if (granted) imageTranslation.regenerate(target);
		});
	}

	let image: HTMLImageElement | undefined = $state();
	let scale = $state(1);
	let offsetX = $state(0);
	let offsetY = $state(0);
	let drag: { pointerId: number; x: number; y: number; offsetX: number; offsetY: number } | null = null;
	let saving = $state(false);
	let ugoiraSrc = $state<string | null>(null);
	let ugoiraLoading = $state(false);
	let ugoiraFailed = $state(false);
	let saveFailed = $state(false);

	$effect(() => {
		current;
		untrack(() => {
			resetZoom();
			saveFailed = false;
		});
	});

	$effect(() => {
		const element = image;
		if (!element) return;
		const onWheel = (event: WheelEvent) => {
			event.preventDefault();
			const delta = event.deltaMode === 1 ? event.deltaY * 16 : event.deltaY;
			zoomAt(scale * Math.exp(-delta * 0.002), event.clientX, event.clientY);
		};
		element.addEventListener('wheel', onWheel, { passive: false });
		return () => element.removeEventListener('wheel', onWheel);
	});

	onMount(() => {
		dialog?.showModal();
	});

	function videoSource(value: UiMedia): string {
		if (value.type === 'Video') return value.downloadUrl ?? value.url;
		if (value.type === 'Gif') return value.url;
		return '';
	}

	function imageSource(value: UiMedia): string {
		if (value.type === 'Ugoira') return value.originalFrameUrl ?? value.previewUrl;
		if (value.type === 'Image') return value.url;
		return '';
	}

	function downloadSource(value: UiMedia): string | null {
		if (value.type === 'Image' || value.type === 'Gif' || value.type === 'Audio') return value.url;
		if (value.type === 'Video') {
			const source = value.downloadUrl ?? value.url;
			return isHls(source) ? null : source;
		}
		return null;
	}

	function fileName(url: string, type: string): string {
		let name = 'media';
		try {
			name = decodeURIComponent(new URL(url).pathname.split('/').pop() || name)
				.replace('@', '.')
				.replace(/[\\/:*?"<>|\u0000-\u001f]/g, '_')
				.replace(/^\.+/, '');
		} catch {
			name = 'media';
		}
		if (!name) name = 'media';
		if (!/\.(jpe?g|png|gif|webp|avif|bmp|heic|mp4|webm|mov|m4v|mp3|m4a|ogg|wav)$/i.test(name)) {
			const extension =
				type.split('/')[1]?.split('+')[0]?.replace('jpeg', 'jpg') || (item ? fallbackExtension(item) : '');
			if (extension) name = `${name}.${extension}`;
		}
		return name;
	}

	function fallbackExtension(value: UiMedia): string {
		if (value.type === 'Audio') return 'mp3';
		if (value.type === 'Gif') return 'gif';
		if (value.type === 'Image') return 'jpg';
		return 'mp4';
	}

	async function save() {
		const url = saveUrl;
		if (!url || saving) return;
		const name = fileName(url, '');
		const download = fetchableFromPage(url)
			? null
			: downloadWithExtension(url, name);
		saving = true;
		saveFailed = false;
		try {
			if (download) {
				await download;
				return;
			}
			const response = await fetch(url);
			if (!response.ok) throw new Error(`${response.status}`);
			const blob = await response.blob();
			const href = URL.createObjectURL(blob);
			const link = document.createElement('a');
			link.href = href;
			link.download = fileName(url, blob.type);
			document.body.append(link);
			link.click();
			link.remove();
			setTimeout(() => URL.revokeObjectURL(href), 60_000);
		} catch {
			saveFailed = true;
		} finally {
			saving = false;
		}
	}

	function resetZoom() {
		scale = 1;
		offsetX = 0;
		offsetY = 0;
		drag = null;
	}

	function zoomAt(next: number, clientX: number, clientY: number) {
		const element = image;
		if (!element) return;
		const target = Math.min(8, Math.max(1, next));
		if (target === 1) {
			resetZoom();
			return;
		}
		const rect = element.getBoundingClientRect();
		const ratio = target / scale;
		offsetX += (clientX - (rect.left + rect.width / 2)) * (1 - ratio);
		offsetY += (clientY - (rect.top + rect.height / 2)) * (1 - ratio);
		scale = target;
	}

	function onImageDoubleClick(event: MouseEvent) {
		if (scale > 1) {
			resetZoom();
		} else {
			zoomAt(2.5, event.clientX, event.clientY);
		}
	}

	function onImagePointerDown(event: PointerEvent) {
		if (scale <= 1 || event.button !== 0) return;
		event.preventDefault();
		image?.setPointerCapture(event.pointerId);
		drag = { pointerId: event.pointerId, x: event.clientX, y: event.clientY, offsetX, offsetY };
	}

	function onImagePointerMove(event: PointerEvent) {
		if (!drag || drag.pointerId !== event.pointerId) return;
		offsetX = drag.offsetX + event.clientX - drag.x;
		offsetY = drag.offsetY + event.clientY - drag.y;
	}

	function onImagePointerUp(event: PointerEvent) {
		if (drag?.pointerId === event.pointerId) drag = null;
	}

	function isHls(url: string): boolean {
		return /\.m3u8(\?|$)/.test(url);
	}

	$effect(() => {
		const element = video;
		if (!element || !item) return;
		const source = videoSource(item);
		if (!isHls(source) || element.canPlayType('application/vnd.apple.mpegurl')) {
			element.src = source;
			return;
		}
		let destroyed = false;
		let hls: { destroy: () => void } | null = null;
		import('hls.js').then(({ default: Hls }) => {
			if (destroyed || !Hls.isSupported()) return;
			const instance = new Hls({ enableWorker: false });
			instance.loadSource(source);
			instance.attachMedia(element);
			hls = instance;
		});
		return () => {
			destroyed = true;
			hls?.destroy();
		};
	});

	function move(step: number) {
		current = (current + step + media.length) % media.length;
	}

	function onKeydown(event: KeyboardEvent) {
		if (!hasMany) return;
		if (event.key === 'ArrowLeft') {
			event.preventDefault();
			move(-1);
		} else if (event.key === 'ArrowRight') {
			event.preventDefault();
			move(1);
		}
	}

	function onDialogClick(event: MouseEvent) {
		event.stopPropagation();
		if (event.target === dialog || (event.target as HTMLElement).classList.contains('viewer-stage')) {
			dialog?.close();
		}
	}
</script>

<dialog
	bind:this={dialog}
	class="media-viewer"
	onclose={onClose}
	onclick={onDialogClick}
	onkeydown={onKeydown}
>
	<div class="viewer-main">
	{#if item}
		<div class="viewer-stage">
			{#key current}
				{#if item.type === 'Video'}
					<video
						bind:this={video}
						class="viewer-media"
						controls
						autoplay
						playsinline
						poster={item.thumbnailUrl || undefined}
					></video>
				{:else if item.type === 'Gif'}
					<video
						bind:this={video}
						class="viewer-media"
						autoplay
						loop
						muted
						playsinline
						poster={item.previewUrl || undefined}
					></video>
				{:else if item.type === 'Audio'}
					<audio class="viewer-audio" controls autoplay src={item.url}></audio>
				{:else}
					{#if item.type === 'Ugoira'}
						<UgoiraFrames
							accountKey={item.accountKey}
							statusKey={item.statusKey}
							bind:src={ugoiraSrc}
							bind:loading={ugoiraLoading}
							bind:failed={ugoiraFailed}
						/>
						{#if ugoiraLoading}
							<span class="loading loading-spinner loading-lg viewer-ugoira-loading"></span>
						{:else if ugoiraFailed}
							<span class="viewer-ugoira-loading viewer-ugoira-failed">{m.kagariUgoiraFailed()}</span>
						{/if}
					{/if}
					<img
						bind:this={image}
						class="viewer-media viewer-image"
						class:zoomed={scale > 1}
						src={translatedSource ?? (item.type === 'Ugoira' ? ugoiraSrc : null) ?? imageSource(item)}
						alt={item.description ?? ''}
						draggable="false"
						style={`transform: translate(${offsetX}px, ${offsetY}px) scale(${scale});`}
						ondblclick={onImageDoubleClick}
						onpointerdown={onImagePointerDown}
						onpointermove={onImagePointerMove}
						onpointerup={onImagePointerUp}
						onpointercancel={onImagePointerUp}
					/>
				{/if}
			{/key}
		</div>

		{#if item.description}
			<p class="viewer-alt">{item.description}</p>
		{/if}

		{#if saveUrl}
			<button
				class="btn btn-circle btn-ghost viewer-save"
				type="button"
				aria-label={m.kagariMediaSave()}
				title={m.kagariMediaSave()}
				disabled={saving}
				onclick={save}
			>
				{#if saving}
					<span class="loading loading-spinner loading-sm"></span>
				{:else}
					<FaIcon name="Download" size={20} />
				{/if}
			</button>
			{#if saveFailed}
				<span class="viewer-save-error">{m.kagariMediaSaveFailed()}</span>
			{/if}
		{/if}

		{#if canTranslate}
			<div class="viewer-translate">
				<button
					class="btn btn-circle btn-ghost"
					class:viewer-translate-active={translation?.showingTranslated}
					type="button"
					aria-label={translation?.showingTranslated ? m.imageTranslationOriginal() : m.imageTranslationAction()}
					title={translation?.showingTranslated ? m.imageTranslationOriginal() : m.imageTranslationAction()}
					disabled={translation?.loading}
					onclick={toggleTranslation}
				>
					{#if translation?.loading}
						<span class="loading loading-spinner loading-sm"></span>
					{:else}
						<FaIcon name="Translate" size={20} />
					{/if}
				</button>
				{#if translation?.showingTranslated && imageTranslation.configured}
					<button
						class="btn btn-circle btn-ghost"
						type="button"
						aria-label={m.imageTranslationRegenerate()}
						title={m.imageTranslationRegenerate()}
						disabled={translation.loading}
						onclick={regenerateTranslation}
					>
						<FaIcon name="Refresh" size={20} />
					</button>
				{/if}
			</div>
			{#if translation?.errorCode}
				<span class="viewer-translate-error">{imageTranslationError(translation.errorCode)}</span>
			{/if}
		{/if}

		<button
			class="btn btn-circle btn-ghost viewer-close"
			type="button"
			aria-label={m.close()}
			title={m.close()}
			onclick={() => dialog?.close()}
		>
			<FaIcon name="Close" size={20} />
		</button>

		{#if hasMany}
			<button
				class="btn btn-circle btn-ghost viewer-prev"
				type="button"
				aria-label={m.mediaPrevious()}
				title={m.mediaPrevious()}
				onclick={() => move(-1)}
			>
				<FaIcon name="ChevronLeft" size={20} />
			</button>
			<button
				class="btn btn-circle btn-ghost viewer-next"
				type="button"
				aria-label={m.mediaNext()}
				title={m.mediaNext()}
				onclick={() => move(1)}
			>
				<FaIcon name="ChevronRight" size={20} />
			</button>
			<span class="viewer-count">{current + 1} / {media.length}</span>
		{/if}
	{/if}
	</div>
	{#if aside}
		<aside class="viewer-aside bg-base-100 text-base-content">
			{@render aside()}
		</aside>
	{/if}
</dialog>

<style>
	.media-viewer {
		width: 100vw;
		height: 100vh;
		max-width: none;
		max-height: none;
		margin: 0;
		padding: 0;
		border: 0;
		background: hsl(0 0% 0% / 0.9);
		color: white;
	}

	.media-viewer[open] {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto;
	}

	.viewer-main {
		position: relative;
		min-width: 0;
		min-height: 0;
	}

	.viewer-aside {
		width: 320px;
		overflow-y: auto;
		cursor: auto;
	}

	@media (max-width: 720px) {
		.media-viewer[open] {
			grid-template-columns: minmax(0, 1fr);
			grid-template-rows: minmax(0, 1fr) auto;
		}

		.viewer-aside {
			width: auto;
			max-height: 40vh;
		}
	}

	.media-viewer::backdrop {
		background: transparent;
	}

	.viewer-stage {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
		padding: 3.5rem 4rem;
		overflow: hidden;
	}

	.viewer-media {
		max-width: 100%;
		max-height: 100%;
		object-fit: contain;
	}

	.viewer-ugoira-loading {
		position: absolute;
		top: 1rem;
		left: 1rem;
	}

	.viewer-image {
		cursor: zoom-in;
		touch-action: none;
		user-select: none;
	}

	.viewer-image.zoomed {
		cursor: grab;
	}

	.viewer-audio {
		width: min(32rem, 100%);
	}

	.viewer-alt {
		position: absolute;
		left: 50%;
		bottom: 0.75rem;
		transform: translateX(-50%);
		max-width: min(40rem, calc(100% - 2rem));
		max-height: 25vh;
		overflow: auto;
		border-radius: var(--radius-box);
		background: hsl(0 0% 0% / 0.68);
		padding: 0.5rem 0.75rem;
		font-size: 0.85rem;
		line-height: 1.5;
	}

	.viewer-save,
	.viewer-close,
	.viewer-prev,
	.viewer-next {
		position: absolute;
		color: white;
	}

	.viewer-close {
		top: 0.75rem;
		right: 0.75rem;
	}

	.viewer-save {
		top: 0.75rem;
		right: 4rem;
	}

	.viewer-translate {
		position: absolute;
		top: 0.75rem;
		left: 0.75rem;
		display: flex;
		gap: 0.25rem;
		color: white;
	}

	.viewer-translate .btn {
		color: inherit;
	}

	.viewer-translate-active {
		background: hsl(0 0% 100% / 0.2);
	}

	.viewer-translate-error {
		position: absolute;
		top: 4.25rem;
		left: 0.75rem;
		max-width: min(24rem, calc(100% - 1.5rem));
		border-radius: var(--radius-box);
		background: hsl(0 0% 0% / 0.68);
		padding: 0.25rem 0.75rem;
		color: white;
		font-size: 0.85rem;
	}

	.viewer-ugoira-failed {
		border-radius: var(--radius-box);
		background: hsl(0 0% 0% / 0.68);
		padding: 0.25rem 0.75rem;
		font-size: 0.85rem;
	}

	.viewer-save-error {
		position: absolute;
		top: 4.25rem;
		right: 0.75rem;
		border-radius: var(--radius-box);
		background: hsl(0 0% 0% / 0.68);
		padding: 0.25rem 0.75rem;
		font-size: 0.85rem;
	}

	.viewer-prev,
	.viewer-next {
		top: 50%;
		transform: translateY(-50%);
	}

	.viewer-prev {
		left: 0.75rem;
	}

	.viewer-next {
		right: 0.75rem;
	}

	.viewer-count {
		position: absolute;
		top: 1.25rem;
		left: 50%;
		transform: translateX(-50%);
		font-size: 0.85rem;
		font-weight: 700;
	}

	@media (max-width: 720px) {
		.viewer-stage {
			padding-inline: 0.5rem;
		}

		.viewer-prev,
		.viewer-next {
			background: hsl(0 0% 0% / 0.45);
		}
	}
</style>
