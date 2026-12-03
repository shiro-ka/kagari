<script lang="ts">
	import { loadUgoiraFrames, releaseUgoiraFrames, type UgoiraFrameSource } from '$lib/media/ugoira';
	import { createKagariUgoiraPresenter } from '@flare/web-presenters/kagariUgoira.svelte';
	import type { MicroBlogKey } from '@flare/web-presenters/timeline.svelte';
	import { untrack } from 'svelte';

	let {
		accountKey,
		statusKey,
		src = $bindable(null),
		loading = $bindable(true),
		failed = $bindable(false),
	}: {
		accountKey: MicroBlogKey;
		statusKey: MicroBlogKey;
		src?: string | null;
		loading?: boolean;
		failed?: boolean;
	} = $props();

	const ugoira = untrack(() => createKagariUgoiraPresenter(accountKey, statusKey));

	$effect(() => {
		failed = ugoira.failed;
		if (ugoira.failed) loading = false;
	});

	$effect(() => {
		const metadata = ugoira.metadata;
		if (!metadata) return;
		const controller = new AbortController();
		let frames: UgoiraFrameSource[] = [];
		let timer: ReturnType<typeof setTimeout> | undefined;
		loading = true;
		loadUgoiraFrames(metadata.zipUrl, metadata.frames, controller.signal)
			.then((loaded) => {
				if (controller.signal.aborted) {
					releaseUgoiraFrames(loaded);
					return;
				}
				frames = loaded;
				loading = false;
				let index = 0;
				const show = () => {
					src = frames[index].url;
					timer = setTimeout(show, frames[index].delayMillis);
					index = (index + 1) % frames.length;
				};
				show();
			})
			.catch(() => {
				if (controller.signal.aborted) return;
				loading = false;
				failed = true;
			});
		return () => {
			controller.abort();
			clearTimeout(timer);
			src = null;
			releaseUgoiraFrames(frames);
		};
	});
</script>
