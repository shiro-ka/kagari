<script lang="ts">
	import kagariIcon from '$lib/assets/kagari.svg';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { appVersion } from '$lib/appVersion';

	type AboutLink = {
		title: string;
		subtitle: string;
		icon: string;
		href?: string;
	};

	const linkGroups = $derived<AboutLink[][]>([
		[
			{
				title: 'GitHub',
				subtitle: 'https://github.com/shiro-ka/kagari',
				icon: 'Github',
				href: 'https://github.com/shiro-ka/kagari',
			},
			{
				title: 'Firefox Add-ons',
				subtitle: 'https://addons.mozilla.org/firefox/addon/kagari/',
				icon: 'Firefox',
				href: 'https://addons.mozilla.org/firefox/addon/kagari/',
			},
			{
				title: 'Mado',
				subtitle: m.settingsAboutFeedback(),
				icon: 'Envelope',
				href: 'https://mado.blue/@shiro-ka.bsky.social/cafe49',
			},
		],
		[
			{
				title: 'fork of Flare',
				subtitle: 'https://github.com/flaresocialapp/Flare',
				icon: 'CodeBranch',
				href: 'https://github.com/flaresocialapp/Flare',
			},
		],
	]);
</script>

<svelte:head>
	<title>{m.settingsAboutTitle()} | kagari</title>
</svelte:head>

<div class="about-page bg-base-200">
	<AppTopBar title={m.settingsAboutTitle()}>
		{#snippet start()}
			<AppBackButton />
		{/snippet}
	</AppTopBar>

	<div class="about-content">
		<section class="about-header" aria-label={m.settingsAboutTitle()}>
			<img class="app-logo" src={kagariIcon} alt="" />
			<div class="about-copy">
				<h1>kagari</h1>
				{#if appVersion}
					<span class="version-badge">{appVersion}</span>
				{/if}
			</div>
		</section>

		{#each linkGroups as group, index (index)}
			<div class="list rounded-box border border-kagari-line bg-base-100">
				{#each group as link (link.title)}
					{#if link.href}
						<a class="list-row about-row" href={link.href} target="_blank" rel="noreferrer">
							<span class="setting-icon bg-base-200">
								<FaIcon name={link.icon} size={18} />
							</span>
							<span class="link-copy">
								<span class="link-title">{link.title}</span>
								<span class="link-subtitle">{link.subtitle}</span>
							</span>
							<FaIcon name="ChevronRight" size={13} />
						</a>
					{:else}
						<div class="list-row about-row about-row-disabled" aria-disabled="true">
							<span class="setting-icon bg-base-200">
								<FaIcon name={link.icon} size={18} />
							</span>
							<span class="link-copy">
								<span class="link-title">{link.title}</span>
								<span class="link-subtitle">{link.subtitle}</span>
							</span>
						</div>
					{/if}
				{/each}
			</div>
		{/each}
	</div>
</div>

<style>
	.about-page {
		min-height: 100vh;
	}

	.about-content {
		display: grid;
		gap: 1.2rem;
		padding: 1rem;
	}

	.about-header {
		display: grid;
		justify-items: center;
		gap: 0.9rem;
		padding: 1.75rem 1rem;
		text-align: center;
	}

	.app-logo {
		width: 6.5rem;
		height: 6.5rem;
	}

	.about-copy {
		display: grid;
		justify-items: center;
		gap: 0.35rem;
		max-width: 32rem;
	}

	.about-copy h1 {
		margin: 0;
		color: #dc94af;
		font-size: 2rem;
		font-weight: 750;
		line-height: 1.1;
	}

	.version-badge {
		color: color-mix(in oklab, var(--color-base-content) 52%, transparent);
		font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
		font-size: 0.8rem;
	}

	.link-copy {
		display: grid;
		gap: 0.45rem;
		min-width: 0;
	}

	.about-row {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		min-height: 4.35rem;
		padding: 0.8rem 1rem;
	}

	.about-row-disabled {
		opacity: 0.6;
	}

	.setting-icon {
		display: grid;
		width: 2.15rem;
		height: 2.15rem;
		place-items: center;
		border-radius: var(--radius-box);
	}

	.link-title {
		font-weight: 650;
		overflow-wrap: anywhere;
	}

	.link-subtitle {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.79rem;
		line-height: 1.3;
		overflow-wrap: anywhere;
	}
</style>
