<script lang="ts">
	import { appHref, appUrl } from '$lib/routing';
	import { page } from '$app/state';
	import { goto } from '$app/navigation';
	import { createAccountsPresenter } from '@flare/web-presenters/accounts.svelte';
	import { createHomeTabsPresenter } from '@flare/web-presenters/homeTabs.svelte';
	import { createNotificationBadgePresenter } from '@flare/web-presenters/notificationBadge.svelte';
	import type { HomeTabsPresenterStateHomeTabs } from '@flare/web-presenters/homeTabs.svelte';
	import type { UiTimelineTabItem as SecondaryUiTimelineTabItem } from '@flare/web-presenters/secondaryTabs.svelte';
	import DeepLinkProvider from '$lib/components/deeplink/DeepLinkProvider.svelte';
	import EnvironmentSettingsProvider from '$lib/components/environment/EnvironmentSettingsProvider.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import HomeTimelineTabPanel from '$lib/components/home/HomeTimelineTabPanel.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import SecondarySidebar from '$lib/components/secondary/SecondarySidebar.svelte';
	import SidebarFooter from '$lib/components/secondary/SidebarFooter.svelte';
	import SidebarTooltip from '$lib/components/secondary/SidebarTooltip.svelte';
	import { createSecondaryTabsPresenter } from '@flare/web-presenters/secondaryTabs.svelte';
	import { timelineTabTitle } from '$lib/components/secondary/secondaryTabs';
	import ThemeController from '$lib/components/environment/ThemeController.svelte';
	import type { UiTimelineTabItem } from '@flare/web-presenters/homeTimelineWithTabs.svelte';
	import kagariIcon from '$lib/assets/kagari.svg';
	import ComposeDialog from '$lib/components/compose/ComposeDialog.svelte';
	import ActionHost from '$lib/components/action/ActionHost.svelte';
	import StorageWarning from '$lib/components/environment/StorageWarning.svelte';
	import StatusPopup from '$lib/components/status/StatusPopup.svelte';
	import KagariLoginScreen from '$lib/components/login/KagariLoginScreen.svelte';
	import { deckLayout } from '$lib/deck/deckLayout.svelte';
	import KagariDeckSwitcher from '$lib/components/home/KagariDeckSwitcher.svelte';
	import KagariShortcutHelp from '$lib/components/shortcuts/KagariShortcutHelp.svelte';
	import { installKagariShortcuts } from '$lib/shortcuts/kagariShortcuts';
	import { onMount } from 'svelte';
	import '../app.css';

	let { children } = $props();

	type AppTab = HomeTabsPresenterStateHomeTabs | 'Profile' | 'Settings' | 'Search' | 'Compose';

	const fallbackTabs: HomeTabsPresenterStateHomeTabs[] = ['Home', 'Discover'];
	const accountsPresenter = createAccountsPresenter();
	const homeTabs = createHomeTabsPresenter();
	const notificationBadge = createNotificationBadgePresenter();
	const secondaryTabs = createSecondaryTabsPresenter();
	let selectedSecondaryTimeline = $state<SecondaryUiTimelineTabItem | null>(null);
	let composeOverlayOpen = $state(false);
	let bottomBarCollapsed = $state(false);
	let composeOverlayUrl = $state('/compose');
	let backgroundSnapshotElement = $state<HTMLElement | null>(null);
	let backgroundSnapshotHost = $state<HTMLDivElement | null>(null);
	let shallowPath = $state<string | null>(null);
	let shortcutHelp = $state<ReturnType<typeof KagariShortcutHelp> | null>(null);

	onMount(() =>
		installKagariShortcuts({
			compose: () => hasSignedInAccount && openComposeUrl('/compose'),
			search: () => hasSignedInAccount && void goto(appHref('/search')),
			help: () => shortcutHelp?.open(),
		}),
	);
	const presenterTabs = $derived(
		homeTabs.tabs.type === 'Success'
			? homeTabs.tabs.data
			: ([] as HomeTabsPresenterStateHomeTabs[])
	);
	const navigationTabs = $derived(presenterTabs.length > 0 ? presenterTabs : fallbackTabs);
	const hasSignedInAccount = $derived(
		accountsPresenter.accounts.type === 'Success' && accountsPresenter.accounts.data.length > 0
	);
	const signedOut = $derived(
		accountsPresenter.accounts.type === 'Success' && accountsPresenter.accounts.data.length === 0
	);
	const statusPopup = $derived(page.state.statusPopup ?? null);
	const visiblePathname = $derived(
		shallowPath ?? statusPopup?.basePath ?? appUrl(page.url).pathname
	);
	const activeTab = $derived(tabForPath(visiblePathname));
	let sidebarElement = $state<HTMLElement | null>(null);
	const deckHome = $derived(
		activeTab === 'Home' && deckLayout.active && !selectedSecondaryTimeline
	);
	const pageTitle = $derived(
		selectedSecondaryTimeline ? timelineTabTitle(selectedSecondaryTimeline) : activeTab ? tabTitle(activeTab) : 'kagari'
	);

	$effect(() => {
		const host = backgroundSnapshotHost;
		const snapshot = backgroundSnapshotElement;
		if (!host) return;

		host.replaceChildren();
		if (!composeOverlayOpen || !snapshot) return;
		host.replaceChildren(...Array.from(snapshot.childNodes).map((node) => node.cloneNode(true)));
	});

	$effect(() => {
		visiblePathname;
		if (composeOverlayOpen) return;
		selectedSecondaryTimeline = null;
	});

	$effect(() => {
		visiblePathname;
		bottomBarCollapsed = false;
	});

	$effect(() => {
		const lastTops = new WeakMap<EventTarget, number>();
		const handleScroll = (event: Event) => {
			const target = event.target === document ? document.scrollingElement : event.target;
			if (!(target instanceof Element)) return;
			const top = target.scrollTop;
			const last = lastTops.get(target) ?? top;
			lastTops.set(target, top);
			if (top === last) return;
			if (top <= 0) bottomBarCollapsed = false;
			else if (top - last > 4) bottomBarCollapsed = true;
			else if (last - top > 4) bottomBarCollapsed = false;
		};
		document.addEventListener('scroll', handleScroll, { capture: true, passive: true });
		return () => document.removeEventListener('scroll', handleScroll, { capture: true });
	});

	onMount(() => {
		const handlePopState = () => {
			composeOverlayOpen = false;
			backgroundSnapshotElement = null;
			shallowPath = null;
		};
		const handleDocumentClick = (event: MouseEvent) => {
			if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
				return;
			}
			if (!(event.target instanceof Element)) return;

			const anchor = event.target.closest<HTMLAnchorElement>('a[href]');
			const href = anchor?.getAttribute('href')?.replace(/^#(?=\/)/, '');
			if (!href || anchor?.target) return;
			if (isComposeRouteUrl(href)) {
				event.preventDefault();
				openComposeUrl(href);
				return;
			}
			const status = parseStatusRoute(href);
			if (!status) return;
			event.preventDefault();
			openStatusPopup(href.replace(/^#/, ''), status);
		};
		const handleRoute = (event: Event) => {
			const routeUrl = (event as CustomEvent<string>).detail;
			if (isComposeRouteUrl(routeUrl)) {
				event.preventDefault();
				openComposeUrl(routeUrl);
				return;
			}
			const status = parseStatusRoute(routeUrl);
			if (!status) return;
			event.preventDefault();
			openStatusPopup(routeUrl, status);
		};

		addEventListener('popstate', handlePopState);
		document.addEventListener('click', handleDocumentClick, true);
		addEventListener('flare:route', handleRoute);
		return () => {
			removeEventListener('popstate', handlePopState);
			document.removeEventListener('click', handleDocumentClick, true);
			removeEventListener('flare:route', handleRoute);
		};
	});

	function tabForPath(pathname: string): AppTab | null {
		if (pathname === '/') return 'Home';
		if (pathname === '/search' || pathname.startsWith('/search/')) return 'Search';
		if (pathname === '/compose') return 'Compose';
		if (pathname === '/discover' || pathname.startsWith('/discover/')) return 'Discover';
		if (pathname === '/notifications' || pathname.startsWith('/notifications/')) return 'Notifications';
		if (isProfilePath(pathname)) return 'Profile';
		if (pathname === '/settings' || pathname.startsWith('/settings/')) return 'Settings';
		return null;
	}

	function isSignedOutPath(pathname: string): boolean {
		return (
			pathname === '/login' ||
			pathname.startsWith('/login/') ||
			pathname === '/settings' ||
			pathname.startsWith('/settings/')
		);
	}

	function isProfilePath(pathname: string): boolean {
		return (
			pathname === '/profile' ||
			pathname.startsWith('/profile/') ||
			/^\/[^/]+\/profile(?:\/|$)/.test(pathname)
		);
	}

	function tabTitle(tab: AppTab): string {
		switch (tab) {
			case 'Home':
				return m.homeTabHomeTitle();
			case 'Notifications':
				return m.homeTabNotificationsTitle();
			case 'Discover':
				return m.homeTabDiscoverTitle();
			case 'Search':
				return m.searchTitle();
			case 'Profile':
				return m.profileTitle();
			case 'Settings':
				return m.settingsTitle();
			case 'Compose':
				return m.composeTitle();
		}
	}

	function tabIcon(tab: AppTab): string {
		switch (tab) {
			case 'Home':
				return 'Home';
			case 'Notifications':
				return 'Notification';
			case 'Discover':
				return 'Search';
			case 'Search':
				return 'Search';
			case 'Profile':
				return 'Profile';
			case 'Settings':
				return 'Settings';
			case 'Compose':
				return 'Edit';
		}
	}

	function tabHref(tab: AppTab): string {
		switch (tab) {
			case 'Home':
				return '/';
			case 'Notifications':
				return '/notifications';
			case 'Discover':
				return '/discover';
			case 'Search':
				return '/search';
			case 'Profile':
				return '/profile';
			case 'Settings':
				return '/settings';
			case 'Compose':
				return '/compose';
		}
	}

	function isTabActive(tab: AppTab): boolean {
		return activeTab === tab;
	}

	function badgeLabel(count: number): string {
		return count > 99 ? '99+' : `${count}`;
	}

	function openCompose(event: MouseEvent): void {
		if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
			return;
		}
		if (appUrl(page.url).pathname === '/compose' && composeOverlayOpen) return;

		event.preventDefault();
		openComposeUrl('/compose');
	}

	function openComposeUrl(routeUrl: string): void {
		if (!composeOverlayOpen) {
			captureBackgroundSnapshot();
		}
		history.pushState({ composeOverlay: true }, '', appHref(routeUrl));
		composeOverlayUrl = routeUrl;
		shallowPath = '/compose';
		composeOverlayOpen = true;
	}

	function closeComposeOverlay(): void {
		if (composeOverlayOpen && history.length > 1) {
			history.back();
			return;
		}
		void goto(appHref('/'));
	}

	function captureBackgroundSnapshot(): void {
		const stage = document.querySelector<HTMLElement>('.content-stage');
		backgroundSnapshotElement = stage?.cloneNode(true) as HTMLElement | null;
	}

	function parseStatusRoute(routeUrl: string): { accountKey: string; statusKey: string } | null {
		try {
			const url = new URL(routeUrl.replace(/^#/, ''), page.url.origin);
			if (url.origin !== page.url.origin) return null;
			const match = /^\/([^/]+)\/status\/([^/]+)$/.exec(url.pathname);
			if (!match) return null;
			return { accountKey: decodeURIComponent(match[1]), statusKey: decodeURIComponent(match[2]) };
		} catch {
			return null;
		}
	}

	function openStatusPopup(routeUrl: string, status: { accountKey: string; statusKey: string }): void {
		void goto(appHref(routeUrl), {
			state: {
				statusPopup: {
					...status,
					basePath: statusPopup?.basePath ?? appUrl(page.url).pathname,
					depth: (statusPopup?.depth ?? 0) + 1,
				},
			},
			shallow: true,
		});
	}

	function closeStatusPopup(): void {
		history.go(-(statusPopup?.depth ?? 1));
	}

	function isComposeRouteUrl(routeUrl: string): boolean {
		try {
			const url = new URL(routeUrl, page.url.origin);
			return url.origin === page.url.origin && url.pathname === '/compose';
		} catch {
			return false;
		}
	}
</script>

<svelte:head>
	<link rel="icon" href={kagariIcon} />
	<title>{pageTitle === 'kagari' ? 'kagari' : `${pageTitle} | kagari`}</title>
</svelte:head>

<EnvironmentSettingsProvider>
	<DeepLinkProvider>
		<ThemeController />
		{#if accountsPresenter.accounts.type === 'Loading'}
			<main class="signed-out-shell accounts-pending bg-base-100">
				<span class="loading loading-spinner accounts-pending-spinner"></span>
			</main>
		{:else if accountsPresenter.accounts.type === 'Error'}
			<main class="signed-out-shell accounts-pending bg-base-100 text-base-content">
				<p class="text-error">{m.kagariLoadFailed()}</p>
				<button class="btn btn-sm" type="button" onclick={() => location.reload()}>{m.actionRetry()}</button>
			</main>
		{:else if signedOut}
			<main class="signed-out-shell bg-base-100 text-base-content">
				{#if isSignedOutPath(visiblePathname)}
					<div class="signed-out-stage">
						{@render children()}
					</div>
				{:else}
					<KagariLoginScreen />
				{/if}
			</main>
		{:else}
		<main class:deck-shell={deckHome} class="app-shell bg-base-300 text-base-content">
			<nav class="app-sidebar bg-base-300" aria-label={m.navigationMainAriaLabel()} bind:this={sidebarElement}>
				<div class="sidebar-brand">
					<img class="brand-mark" src={kagariIcon} alt="kagari" />
				</div>

				<ul class="menu menu-lg rail-menu w-full items-center gap-2 p-2">
					{#each navigationTabs as tab (tab)}
						<li>
							<a
								class:active-primary={isTabActive(tab)}
								class="rounded-box"
								href={appHref(tabHref(tab))}
								aria-label={tabTitle(tab)}
								aria-current={isTabActive(tab) ? 'page' : undefined}
								data-tip={tabTitle(tab)}
							>
								<span class="nav-icon-indicator indicator">
									{#if tab === 'Notifications' && notificationBadge.count > 0}
										<span class="badge badge-primary indicator-item notification-badge">
											{badgeLabel(notificationBadge.count)}
										</span>
									{/if}
									<FaIcon name={tabIcon(tab)} size={18} />
								</span>
							</a>
						</li>
					{/each}
				</ul>

				<div class="sidebar-deck-tools">
					<KagariDeckSwitcher placement="right" buttonClass="sidebar-tool rounded-box" iconSize={17} />
					<a
						class:active-primary={visiblePathname.startsWith('/tabs')}
						class="sidebar-tool rounded-box"
						href={appHref('/tabs')}
						aria-label={m.tabSettingsTitle()}
						data-tip={m.tabSettingsTitle()}
					>
						<FaIcon name="Sliders" size={17} />
					</a>
				</div>

				{#if hasSignedInAccount}
					<a
						class:btn-active={activeTab === 'Compose'}
						class="btn btn-primary btn-square compose-nav-button"
						href={appHref('/compose')}
						aria-label={m.composeTitle()}
						aria-current={activeTab === 'Compose' ? 'page' : undefined}
						data-tip={m.composeTitle()}
						onclick={openCompose}
					>
						<FaIcon name="Edit" size={17} />
					</a>
				{/if}

				<SidebarTooltip container={sidebarElement} />

				<SidebarFooter
					{secondaryTabs}
					selectedTimelineKey={selectedSecondaryTimeline?.key ?? null}
					onTimelineSelected={(tab) => {
						selectedSecondaryTimeline = tab;
					}}
				/>
			</nav>

				<section class="app-content min-w-0 bg-base-100" aria-label={pageTitle}>
					{#if composeOverlayOpen && backgroundSnapshotElement}
						<div class="content-stage background-snapshot-host" bind:this={backgroundSnapshotHost}></div>
					{:else}
						<div class="content-stage">
							{#if selectedSecondaryTimeline}
								{#key selectedSecondaryTimeline.id}
									<HomeTimelineTabPanel tab={selectedSecondaryTimeline as unknown as UiTimelineTabItem} />
								{/key}
							{:else}
								{@render children()}
							{/if}
						</div>
					{/if}
				</section>

			{#if !deckHome}
				<SecondarySidebar
					{secondaryTabs}
					selectedTimelineKey={selectedSecondaryTimeline?.key ?? null}
					onTimelineSelected={(tab) => {
						selectedSecondaryTimeline = tab;
					}}
				/>
			{/if}

			<nav
				class="dock mobile-dock border-t border-kagari-line bg-base-300"
				class:collapsed={bottomBarCollapsed}
				aria-label={m.navigationMainAriaLabel()}
			>
				{#each navigationTabs as tab (tab)}
					<a
						class:dock-active={isTabActive(tab)}
						href={appHref(tabHref(tab))}
						aria-label={tabTitle(tab)}
						aria-current={isTabActive(tab) ? 'page' : undefined}
					>
						<span class="nav-icon-indicator indicator">
							{#if tab === 'Notifications' && notificationBadge.count > 0}
								<span class="badge badge-primary indicator-item notification-badge">
									{badgeLabel(notificationBadge.count)}
								</span>
							{/if}
							<FaIcon name={tabIcon(tab)} size={18} />
						</span>
						<span class="dock-label">{tabTitle(tab)}</span>
					</a>
				{/each}
				<KagariDeckSwitcher
					placement="above"
					buttonClass="dock-deck-button"
					iconSize={18}
					dock
					onSwitched={() => {
						if (activeTab !== 'Home') void goto(appHref('/'));
					}}
				/>
				<a
					class:dock-active={isTabActive('Settings')}
					href={appHref('/settings')}
					aria-label={m.settingsTitle()}
					aria-current={isTabActive('Settings') ? 'page' : undefined}
				>
					<span class="nav-icon-indicator indicator">
						<FaIcon name="Settings" size={18} />
					</span>
					<span class="dock-label">{m.settingsTitle()}</span>
				</a>
			</nav>

			{#if hasSignedInAccount}
				<div class="fab fab-end mobile-compose-fab" class:collapsed={bottomBarCollapsed}>
					<a
						class:btn-active={activeTab === 'Compose'}
						class="btn btn-primary btn-circle btn-lg shadow-lg"
						href={appHref('/compose')}
						aria-label={m.composeTitle()}
						aria-current={activeTab === 'Compose' ? 'page' : undefined}
						onclick={openCompose}
					>
						<FaIcon name="Edit" size={20} />
					</a>
				</div>
			{/if}

			{#if statusPopup}
				<StatusPopup
					accountKey={statusPopup.accountKey}
					statusKey={statusPopup.statusKey}
					onClose={closeStatusPopup}
				/>
			{/if}

			{#if composeOverlayOpen}
				<ComposeDialog routeUrl={composeOverlayUrl} onClose={closeComposeOverlay} />
			{/if}

			<ActionHost />
			<KagariShortcutHelp bind:this={shortcutHelp} />
		</main>
		{/if}
		<StorageWarning />
	</DeepLinkProvider>
</EnvironmentSettingsProvider>

<style>
	:global(body) {
		background: var(--color-base-300);
	}

	.app-shell {
		--app-content-width: 640px;
		--app-sidebar-width: 4.5rem;
		--app-secondary-width: 21rem;
		display: grid;
		grid-template-columns:
			var(--app-sidebar-width)
			minmax(0, var(--app-content-width))
			var(--app-secondary-width);
		justify-content: center;
		width: 100%;
		min-height: 100vh;
		background: var(--color-base-300);
	}

	.app-shell.deck-shell {
		grid-template-columns: var(--app-sidebar-width) minmax(0, 1fr);
		justify-content: stretch;
		height: 100vh;
		overflow: hidden;
	}

	.signed-out-shell {
		min-height: 100vh;
	}

	.accounts-pending {
		display: grid;
		place-content: center;
		justify-items: center;
		gap: 0.75rem;
	}

	.accounts-pending-spinner {
		animation: accounts-pending-in 0s 0.4s both;
	}

	@keyframes accounts-pending-in {
		from {
			visibility: hidden;
		}
	}

	.signed-out-stage {
		width: min(100%, var(--app-content-width, 640px));
		min-height: 100vh;
		margin-inline: auto;
	}

	.app-sidebar {
		position: sticky;
		top: 0;
		display: flex;
		width: var(--app-sidebar-width);
		height: 100vh;
		align-self: start;
		min-width: 0;
		flex-direction: column;
		align-items: center;
		overflow-x: hidden;
		overflow-y: auto;
	}

	.sidebar-brand {
		display: flex;
		align-items: center;
		justify-content: center;
		min-width: 0;
		padding: 1rem 0.75rem;
	}

	.brand-mark {
		width: 2.25rem;
		height: 2.25rem;
		flex: 0 0 auto;
		object-fit: contain;
	}

	.app-sidebar :global(.rail-menu li) {
		display: grid;
		place-items: center;
	}

	.app-sidebar :global(.rail-menu a) {
		display: grid;
		width: 2.75rem;
		height: 2.75rem;
		place-items: center;
		justify-content: center;
		align-content: center;
		padding: 0;
		color: color-mix(in oklab, var(--color-base-content) 72%, transparent);
		overflow: visible;
	}

	.app-sidebar :global(.rail-menu a.active-primary) {
		background: color-mix(in oklab, var(--color-primary) 12%, transparent);
		color: var(--color-primary);
	}

	.sidebar-deck-tools {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 0.25rem;
		padding-block: 0.5rem;
		border-block: 1px solid var(--color-kagari-line);
	}

	.app-sidebar :global(.sidebar-tool) {
		display: grid;
		width: 2.5rem;
		height: 2.5rem;
		place-items: center;
		color: color-mix(in oklab, var(--color-base-content) 72%, transparent);
		cursor: pointer;
	}

	.app-sidebar :global(.sidebar-tool:hover) {
		background: color-mix(in oklab, var(--color-base-content) 8%, transparent);
	}

	.app-sidebar :global(.sidebar-tool.active-primary) {
		background: color-mix(in oklab, var(--color-primary) 12%, transparent);
		color: var(--color-primary);
	}

	.nav-icon-indicator,
	.mobile-dock :global(.nav-icon-indicator) {
		display: grid;
		width: 1.5rem;
		height: 1.5rem;
		place-items: center;
	}

	.compose-nav-button {
		width: 2.75rem;
		height: 2.75rem;
		min-height: 2.75rem;
		margin-top: 0.35rem;
		border-radius: var(--radius-box);
	}

	.notification-badge {
		min-width: 1rem;
		height: 1rem;
		padding-inline: 0.2rem;
		border-width: 0;
		font-size: 0.58rem;
		line-height: 1;
	}

	.app-content {
		min-height: 100vh;
		background: var(--color-base-100);
	}

	.content-stage {
		width: 100%;
		min-height: 100%;
		min-width: 0;
		background: var(--color-base-100);
	}

	.background-snapshot-host {
		pointer-events: none;
		user-select: none;
	}

	.mobile-dock {
		display: none;
	}

	.mobile-compose-fab {
		display: none;
	}

	@media (max-width: 760px) {
		.app-shell {
			grid-template-columns: minmax(0, 1fr);
			width: 100%;
			min-height: 100vh;
			margin-inline: 0;
			padding-bottom: var(--app-bottom-bar-height);
		}

		.app-shell.deck-shell {
			grid-template-columns: minmax(0, 1fr);
		}

		.app-sidebar {
			display: none;
		}

		.app-content,
		.content-stage {
			min-height: calc(100vh - var(--app-bottom-bar-height));
		}

		.mobile-dock {
			display: flex;
		}

		.mobile-compose-fab {
			display: flex;
			inset-block-end: calc(4.75rem + env(safe-area-inset-bottom, 0px));
			inset-inline-end: calc(1rem + env(safe-area-inset-right, 0px));
			z-index: 30;
		}

		.mobile-dock,
		.mobile-compose-fab {
			transition: transform 200ms ease;
		}

		.mobile-dock :global(.dock-label) {
			display: none;
		}

		:global(html.bottom-bar-labels) .mobile-dock :global(.dock-label) {
			display: block;
		}

		.app-shell {
			--app-bottom-bar-height: calc(4rem + env(safe-area-inset-bottom, 0px));
		}

		:global(html[data-bottom-bar-style='Floating']) .app-shell {
			--app-bottom-bar-height: calc(5rem + env(safe-area-inset-bottom, 0px));
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .app-shell {
			--app-bottom-bar-height: calc(3.5rem + env(safe-area-inset-bottom, 0px));
		}

		:global(html[data-bottom-bar-style^='Floating']) .mobile-dock {
			inset-inline: calc(1rem + env(safe-area-inset-left, 0px)) auto;
			inset-block-end: calc(0.5rem + env(safe-area-inset-bottom, 0px));
			width: auto;
			height: auto;
			min-height: 4rem;
			gap: 0.25rem;
			padding: 0.25rem 0.75rem;
			border: 0;
			border-radius: 999px;
			box-shadow: 0 4px 12px rgb(0 0 0 / 0.25);
		}

		:global(html[data-bottom-bar-style^='Floating']) .mobile-dock > a,
		:global(html[data-bottom-bar-style^='Floating']) .mobile-dock > :global(.dock-deck) {
			flex: none;
			width: 4rem;
			min-height: 3.5rem;
		}

		:global(html[data-bottom-bar-style^='Floating']) .mobile-compose-fab {
			inset-block-end: calc(0.75rem + env(safe-area-inset-bottom, 0px));
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed {
			min-height: 0;
			padding: 0.25rem 0.5rem;
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock > a,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed > a,
		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock > :global(.dock-deck) {
			width: 3.5rem;
			min-height: 0;
			height: 2rem;
			border-radius: 999px;
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock > a.dock-active,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed > a.dock-active {
			background: color-mix(in oklab, var(--color-primary) 22%, transparent);
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock > a::after,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed > a::after,
		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-dock :global(.dock-label),
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed :global(.dock-label) {
			display: none;
		}

		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed > a:not(.dock-active),
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-dock.collapsed > :global(.dock-deck) {
			display: none;
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-compose-fab,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-compose-fab.collapsed {
			inset-block-end: calc(0.5rem + env(safe-area-inset-bottom, 0px));
		}

		:global(html[data-bottom-bar-style='FloatingCompact']) .mobile-compose-fab > a,
		:global(html[data-bottom-bar-behavior='MinimizeOnScroll']) .mobile-compose-fab.collapsed > a {
			width: 2.5rem;
			height: 2.5rem;
			min-height: 2.5rem;
		}

		:global(html[data-bottom-bar-behavior='HideOnScroll']) .mobile-dock.collapsed,
		:global(html[data-bottom-bar-behavior='HideOnScroll']) .mobile-compose-fab.collapsed {
			transform: translateY(calc(100% + 6rem + env(safe-area-inset-bottom, 0px)));
		}
	}
</style>
