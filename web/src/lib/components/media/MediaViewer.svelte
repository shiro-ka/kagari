<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { UiMedia } from '@flare/web-presenters/timeline.svelte';
	import { onMount, untrack } from 'svelte';

	let {
		media,
		index = 0,
		onClose,
	}: {
		media: UiMedia[];
		index?: number;
		onClose: () => void;
	} = $props();

	let dialog: HTMLDialogElement | undefined = $state();
	let video: HTMLVideoElement | undefined = $state();
	let current = $state(untrack(() => index));

	const item = $derived(media[current]);
	const hasMany = $derived(media.length > 1);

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
					<img class="viewer-media" src={imageSource(item)} alt={item.description ?? ''} />
				{/if}
			{/key}
		</div>

		{#if item.description}
			<p class="viewer-alt">{item.description}</p>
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

	.media-viewer::backdrop {
		background: transparent;
	}

	.viewer-stage {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
		padding: 3.5rem 4rem;
	}

	.viewer-media {
		max-width: 100%;
		max-height: 100%;
		object-fit: contain;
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
		border-radius: var(--radius-box, 0.5rem);
		background: hsl(0 0% 0% / 0.7);
		padding: 0.5rem 0.75rem;
		font-size: 0.85rem;
		line-height: 1.5;
	}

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
</style>
