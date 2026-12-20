<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { onMount } from 'svelte';
	import { profileImageAspect, type CropRect, type ProfileImageKind } from './profileImage';

	const MARGIN = 24;
	const MAX_ZOOM = 6;

	let {
		bitmap,
		kind,
		oncancel,
		oncropped,
	}: {
		bitmap: ImageBitmap;
		kind: ProfileImageKind;
		oncancel: () => void;
		oncropped: (crop: CropRect) => void;
	} = $props();

	let dialog = $state<HTMLDialogElement | null>(null);
	let stage = $state<HTMLDivElement | null>(null);
	let canvas = $state<HTMLCanvasElement | null>(null);
	let width = $state(0);
	let height = $state(0);
	let zoom = $state(1);
	let offsetX = $state(0);
	let offsetY = $state(0);
	let drag: { id: number; x: number; y: number } | null = null;

	const aspect = $derived(profileImageAspect(kind));
	const frame = $derived.by(() => {
		const frameWidth = Math.max(1, Math.min(width - MARGIN * 2, (height - MARGIN * 2) * aspect));
		const frameHeight = frameWidth / aspect;
		return { left: (width - frameWidth) / 2, top: (height - frameHeight) / 2, width: frameWidth, height: frameHeight };
	});
	const baseScale = $derived(Math.max(frame.width / bitmap.width, frame.height / bitmap.height));
	const scale = $derived(baseScale * zoom);

	function clamp(x: number, y: number, nextScale: number): [number, number] {
		const maxX = Math.max(0, (bitmap.width * nextScale - frame.width) / 2);
		const maxY = Math.max(0, (bitmap.height * nextScale - frame.height) / 2);
		return [Math.min(maxX, Math.max(-maxX, x)), Math.min(maxY, Math.max(-maxY, y))];
	}

	function setZoom(next: number) {
		zoom = Math.min(MAX_ZOOM, Math.max(1, next));
		[offsetX, offsetY] = clamp(offsetX, offsetY, baseScale * zoom);
	}

	function onPointerDown(event: PointerEvent) {
		drag = { id: event.pointerId, x: event.clientX, y: event.clientY };
		window.addEventListener('pointermove', onPointerMove);
		window.addEventListener('pointerup', onPointerUp);
		window.addEventListener('pointercancel', onPointerUp);
	}

	function onPointerMove(event: PointerEvent) {
		if (!drag || drag.id !== event.pointerId) return;
		[offsetX, offsetY] = clamp(offsetX + event.clientX - drag.x, offsetY + event.clientY - drag.y, scale);
		drag = { id: event.pointerId, x: event.clientX, y: event.clientY };
	}

	function onPointerUp(event: PointerEvent) {
		if (drag?.id !== event.pointerId) return;
		drag = null;
		window.removeEventListener('pointermove', onPointerMove);
		window.removeEventListener('pointerup', onPointerUp);
		window.removeEventListener('pointercancel', onPointerUp);
	}

	function onWheel(event: WheelEvent) {
		event.preventDefault();
		setZoom(zoom * Math.exp(-event.deltaY / 400));
	}

	function done() {
		const imageLeft = width / 2 + offsetX - (bitmap.width * scale) / 2;
		const imageTop = height / 2 + offsetY - (bitmap.height * scale) / 2;
		const x = Math.min(bitmap.width - 1, Math.max(0, (frame.left - imageLeft) / scale));
		const y = Math.min(bitmap.height - 1, Math.max(0, (frame.top - imageTop) / scale));
		oncropped({
			x,
			y,
			width: Math.min(bitmap.width - x, frame.width / scale),
			height: Math.min(bitmap.height - y, frame.height / scale),
		});
	}

	$effect(() => {
		const element = stage;
		if (!element) return;
		const observer = new ResizeObserver(() => {
			width = element.clientWidth;
			height = element.clientHeight;
		});
		observer.observe(element);
		return () => observer.disconnect();
	});

	$effect(() => {
		const target = canvas;
		if (!target || width === 0 || height === 0) return;
		const ratio = window.devicePixelRatio || 1;
		target.width = Math.round(width * ratio);
		target.height = Math.round(height * ratio);
		const context = target.getContext('2d');
		if (!context) return;
		context.setTransform(ratio, 0, 0, ratio, 0, 0);
		context.clearRect(0, 0, width, height);
		const drawWidth = bitmap.width * scale;
		const drawHeight = bitmap.height * scale;
		context.drawImage(bitmap, width / 2 + offsetX - drawWidth / 2, height / 2 + offsetY - drawHeight / 2, drawWidth, drawHeight);
		const { left, top, width: frameWidth, height: frameHeight } = frame;
		const shape = new Path2D();
		shape.rect(0, 0, width, height);
		const hole = new Path2D();
		if (kind === 'avatar') {
			hole.ellipse(left + frameWidth / 2, top + frameHeight / 2, frameWidth / 2, frameHeight / 2, 0, 0, Math.PI * 2);
		} else {
			hole.rect(left, top, frameWidth, frameHeight);
		}
		shape.addPath(hole);
		context.fillStyle = 'rgba(0, 0, 0, 0.55)';
		context.fill(shape, 'evenodd');
		context.strokeStyle = '#fff';
		context.lineWidth = 2;
		context.stroke(hole);
	});

	onMount(() => {
		dialog?.showModal();
		return () => {
			window.removeEventListener('pointermove', onPointerMove);
			window.removeEventListener('pointerup', onPointerUp);
			window.removeEventListener('pointercancel', onPointerUp);
		};
	});
</script>

<dialog class="cropper" bind:this={dialog} oncancel={(event) => { event.preventDefault(); oncancel(); }}>
	<div class="cropper-bar">
		<button class="btn btn-ghost btn-square btn-sm cropper-icon" type="button" aria-label={m.actionCancel()} onclick={oncancel}>
			<FaIcon name="Close" size={16} />
		</button>
		<span class="cropper-title">{kind === 'avatar' ? m.kagariCropAvatar() : m.kagariCropBanner()}</span>
		<button class="btn btn-ghost btn-sm cropper-done" type="button" onclick={done}>{m.kagariCropDone()}</button>
	</div>
	<div
		class="cropper-stage"
		bind:this={stage}
		role="presentation"
		onpointerdown={onPointerDown}
		onwheel={onWheel}
	>
		<canvas bind:this={canvas}></canvas>
	</div>
	<div class="cropper-zoom">
		<input
			class="range range-xs"
			type="range"
			min="1"
			max={MAX_ZOOM}
			step="0.01"
			value={zoom}
			aria-label={m.kagariCropZoom()}
			oninput={(event) => setZoom(Number((event.currentTarget as HTMLInputElement).value))}
		/>
	</div>
</dialog>

<style>
	.cropper {
		width: 100vw;
		max-width: 100vw;
		height: 100vh;
		max-height: 100vh;
		margin: 0;
		padding: 0;
		border: 0;
		background: #000;
		color: #fff;
	}

	.cropper[open] {
		display: flex;
		flex-direction: column;
	}

	.cropper::backdrop {
		background: #000;
	}

	.cropper-bar {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		padding: 0.5rem;
	}

	.cropper-icon,
	.cropper-done {
		color: #fff;
	}

	.cropper-title {
		flex: 1;
		min-width: 0;
		font-weight: 600;
	}

	.cropper-stage {
		position: relative;
		flex: 1;
		min-height: 0;
		touch-action: none;
		cursor: grab;
	}

	.cropper-stage canvas {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
	}

	.cropper-zoom {
		display: flex;
		justify-content: center;
		padding: 0.75rem 1.5rem 1.25rem;
	}

	.cropper-zoom input {
		width: min(100%, 24rem);
		color: #fff;
		--range-bg: rgb(255 255 255 / 0.3);
	}
</style>
