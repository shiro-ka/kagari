<script lang="ts">
	import { onMount } from 'svelte';
	import {
		resolveBottomBarBehavior,
		useEnvironmentSettings,
		type Theme,
	} from '$lib/environment/environmentSettings.svelte';

	const environmentSettings = useEnvironmentSettings();
	let mounted = $state(false);
	let systemDark = $state(false);

	const globalAppearanceState = $derived(environmentSettings.globalAppearance());
	const themeSetting = $derived<Theme>(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.theme : 'SYSTEM'
	);
	const pureColorMode = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.pureColorMode : false
	);
	const bottomBarStyle = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.bottomBarStyle : 'Floating'
	);
	const bottomBarBehavior = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.bottomBarBehavior : 'MinimizeOnScroll'
	);
	const showBottomBarLabels = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data.showBottomBarLabels : false
	);
	const resolvedTheme = $derived(themeSetting === 'SYSTEM' ? (systemDark ? 'dark' : 'light') : themeSetting.toLowerCase());

	onMount(() => {
		mounted = true;
		const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
		const syncSystemTheme = () => {
			systemDark = mediaQuery.matches;
		};

		syncSystemTheme();
		mediaQuery.addEventListener('change', syncSystemTheme);

		return () => {
			mediaQuery.removeEventListener('change', syncSystemTheme);
		};
	});

	$effect(() => {
		if (!mounted) return;
		document.documentElement.dataset.theme = resolvedTheme;
		document.documentElement.style.colorScheme = resolvedTheme;
		document.documentElement.classList.toggle('pure-color', pureColorMode);
		document.documentElement.dataset.bottomBarStyle = bottomBarStyle;
		document.documentElement.dataset.bottomBarBehavior = resolveBottomBarBehavior(bottomBarStyle, bottomBarBehavior);
		document.documentElement.classList.toggle('bottom-bar-labels', showBottomBarLabels);
	});
</script>
