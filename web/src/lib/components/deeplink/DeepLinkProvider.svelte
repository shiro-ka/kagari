<script lang="ts">
	import { appHref } from '$lib/routing';
	import { goto } from '$app/navigation';
	import { createDeepLinkPresenter } from '@flare/web-presenters/deepLink.svelte';
	import { createDeepLinkContext, provideDeepLink } from '$lib/deeplink/deepLink.svelte';

	let { children } = $props();

	const deepLink = createDeepLinkPresenter(handleRoute, openExternalLink);
	provideDeepLink(createDeepLinkContext(deepLink));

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
		const link = document.createElement('a');
		link.href = url;
		link.target = '_blank';
		link.rel = 'noopener noreferrer';
		link.click();
	}
</script>

{@render children()}
