<script lang="ts">
	import { appHref } from '$lib/routing';
	import { goto } from '$app/navigation';
	import { onMount } from 'svelte';
	import { createDeepLinkPresenter } from '@flare/web-presenters/deepLink.svelte';
	import { createDeepLinkContext, provideDeepLink } from '$lib/deeplink/deepLink.svelte';

	let { children } = $props();

	const deepLink = createDeepLinkPresenter(handleRoute, openExternalLink);
	provideDeepLink(createDeepLinkContext(deepLink, handleRoute, openExternalLink));

	onMount(() => {
		const handleClick = (event: MouseEvent) => {
			if (!event.isTrusted || event.defaultPrevented || event.button !== 0) return;
			if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
			if (!(event.target instanceof Element)) return;
			const anchor = event.target.closest<HTMLAnchorElement>('.rich-text a[target="_blank"]');
			if (!anchor || !/^https?:/i.test(anchor.href)) return;
			event.preventDefault();
			event.stopPropagation();
			deepLink.handle(anchor.href);
		};
		document.addEventListener('click', handleClick, true);
		return () => document.removeEventListener('click', handleClick, true);
	});

	function handleRoute(routeUrl: string): void {
		if (routeUrl.startsWith('/')) {
			const routeEvent = new CustomEvent('flare:route', {
				detail: routeUrl,
				cancelable: true,
			});
			if (!dispatchEvent(routeEvent)) return;

			void goto(appHref(routeUrl));
			return;
		}

		console.info('Unhandled deeplink route', routeUrl);
	}

	function openExternalLink(url: string): void {
		const mail = /^mailto:/i.test(url);
		if (!mail && !/^https?:/i.test(url)) return;
		const link = document.createElement('a');
		link.href = url;
		if (!mail) {
			link.target = '_blank';
			link.rel = 'noopener noreferrer';
		}
		link.click();
	}
</script>

{@render children()}
