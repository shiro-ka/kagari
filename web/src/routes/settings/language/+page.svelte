<script lang="ts">
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { getLocale, locales, localStorageKey, setLocale, type Locale } from '$lib/paraglide/runtime';

	function storedLocale(): Locale | null {
		try {
			const value = localStorage.getItem(localStorageKey);
			return (locales as readonly string[]).includes(value ?? '') ? (value as Locale) : null;
		} catch {
			return null;
		}
	}

	const current = storedLocale();
	const active = getLocale();
	const options = locales
		.map((locale) => ({ locale, native: displayName(locale, locale), local: displayName(locale, active) }))
		.sort((a, b) => a.native.localeCompare(b.native, active));

	function displayName(locale: string, inLocale: string): string {
		try {
			return new Intl.DisplayNames([inLocale], { type: 'language' }).of(locale) ?? locale;
		} catch {
			return locale;
		}
	}

	function choose(value: Locale | null): void {
		if (value === current) return;
		if (value) {
			setLocale(value);
			return;
		}
		try {
			localStorage.removeItem(localStorageKey);
		} catch {
			return;
		}
		location.reload();
	}
</script>

<svelte:head>
	<title>{m.settingsLanguageTitle()} | kagari</title>
</svelte:head>

<div class="language-page bg-base-200">
	<AppTopBar title={m.settingsLanguageTitle()}>
		{#snippet start()}
			<AppBackButton iconSize={14} />
		{/snippet}
	</AppTopBar>

	<div class="language-content">
		<div class="list rounded-box border border-base-300 bg-base-100">
			<label class="list-row language-row">
				<input
					class="radio radio-sm"
					type="radio"
					name="language"
					checked={current === null}
					onchange={() => choose(null)}
				/>
				<span class="language-name">{m.settingsLanguageBrowser()}</span>
			</label>
			{#each options as option (option.locale)}
				<label class="list-row language-row">
					<input
						class="radio radio-sm"
						type="radio"
						name="language"
						checked={current === option.locale}
						onchange={() => choose(option.locale)}
					/>
					<span class="language-copy">
						<span class="language-name">{option.native}</span>
						{#if option.local !== option.native}
							<span class="language-local">{option.local}</span>
						{/if}
					</span>
				</label>
			{/each}
		</div>
	</div>
</div>

<style>
	.language-page {
		min-height: 100vh;
	}

	.language-content {
		padding: 1rem;
	}

	.language-row {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr);
		align-items: center;
		gap: 0.75rem;
		cursor: pointer;
	}

	.language-copy {
		display: grid;
		gap: 0.1rem;
	}

	.language-name {
		font-weight: 600;
	}

	.language-local {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.8rem;
	}
</style>
