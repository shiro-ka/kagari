<script lang="ts">
	import { saveWhileTyping } from '$lib/components/settings/saveWhileTyping';
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import {
		createKagariImageTranslationSettingsPresenter,
		type ImageTranslationProvider,
	} from '@flare/web-presenters/kagariImageTranslationSettings.svelte';
	import { imageTranslationText } from '$lib/components/media/imageTranslationText';
	import { createHostAccessGate, requestHostAccess } from '$lib/extension/hostAccess.svelte';

	const imageTranslation = createKagariImageTranslationSettingsPresenter();
	const imageServiceAccess = createHostAccessGate(() => imageTranslation.serviceUrl);

	function setImageTranslationField(id: string, value: string): void {
		imageTranslation.setField(id, value);
		if (id === 'baseUrl' && value.trim()) void requestHostAccess(value.trim());
	}

	function checked(event: Event): boolean {
		return (event.currentTarget as HTMLInputElement).checked;
	}

	function selectValue<T extends string>(event: Event): T {
		return (event.currentTarget as HTMLSelectElement).value as T;
	}

	function textValue(event: Event): string {
		return (event.currentTarget as HTMLInputElement | HTMLTextAreaElement).value;
	}
</script>

<svelte:head>
	<title>{m.kagariSetAiImages()} | kagari</title>
</svelte:head>

<div class="settings-subpage bg-base-200">
	<AppTopBar title={m.kagariSetAiImages()}>
		{#snippet start()}
			<AppBackButton />
		{/snippet}
	</AppTopBar>

	<div class="settings-content">
		<section class="settings-section">
			<div class="list rounded-box border border-kagari-line bg-base-100">
				<label class="list-row setting-row">
					{@render Icon('Image')}
					{@render Copy(m.imageTranslationProvider(), m.imageTranslationDescription())}
					<select
						class="select select-sm w-52 max-w-full"
						value={imageTranslation.provider}
						onchange={(event) => imageTranslation.selectProvider(selectValue<ImageTranslationProvider>(event))}
					>
						{#each imageTranslation.providers as provider, index (provider)}
							<option value={provider}>{imageTranslationText(imageTranslation.providerTitles[index] ?? provider)}</option>
						{/each}
					</select>
				</label>
				{#if imageTranslation.canUseSharedConfig}
					<label class="list-row setting-row">
						{@render Icon('Sliders')}
						{@render Copy(m.imageTranslationUseShared(), m.imageTranslationUseSharedDescription())}
						<input
							class="toggle toggle-primary"
							type="checkbox"
							checked={imageTranslation.useSharedConfig}
							onchange={(event) => imageTranslation.setUseSharedConfig(checked(event))}
						/>
					</label>
				{/if}
			</div>

			{#if imageServiceAccess.needed}
				<div class="alert">
					<FaIcon name="Lock" size={18} />
					<span>{m.imageTranslationHostAccess()}</span>
					<button class="btn btn-sm btn-primary" type="button" onclick={() => void imageServiceAccess.allow()}>
						{m.kagariRssHostAccessAllow()}
					</button>
				</div>
			{/if}

			{#if imageTranslation.provider === 'Qwen'}
				<p class="setting-description">{m.imageTranslationQwenNote()}</p>
			{/if}

			{#if imageTranslation.fields.length > 0}
				<div class="form-panel rounded-box border border-kagari-line bg-base-100">
					{#each imageTranslation.fields as field (field.id)}
						<label class="form-control">
							<span class="label-text">{imageTranslationText(field.title)}</span>
							{#if field.choices.length > 0}
								<select
									class="select select-bordered w-full"
									value={field.value}
									onchange={(event) => setImageTranslationField(field.id, selectValue<string>(event))}
								>
									{#if !field.choices.includes(field.value)}
										<option value={field.value}>{field.value}</option>
									{/if}
									{#each field.choices as choice, index (choice)}
										<option value={choice}>{imageTranslationText(field.choiceTitles[index] ?? choice)}</option>
									{/each}
								</select>
							{:else if field.multiline}
								<textarea
									class="textarea textarea-bordered min-h-32 w-full"
									value={field.value}
									placeholder={field.placeholder}
									use:saveWhileTyping
									onchange={(event) => setImageTranslationField(field.id, textValue(event))}
								></textarea>
							{:else}
								<input
									class="input input-bordered w-full"
									type={field.secret ? 'password' : 'text'}
									autocomplete="off"
									value={field.value}
									placeholder={field.placeholder}
									use:saveWhileTyping={!field.secret && field.id !== 'baseUrl'}
									onchange={(event) => setImageTranslationField(field.id, textValue(event))}
								/>
							{/if}
						</label>
					{/each}
				</div>
			{/if}
		</section>
	</div>
</div>

{#snippet Icon(icon: string)}
	<span class="setting-icon bg-base-200"><FaIcon name={icon} size={17} /></span>
{/snippet}

{#snippet Copy(title: string, description: string)}
	<span class="setting-copy">
		<span class="setting-title">{title}</span>
		<span class="setting-description">{description}</span>
	</span>
{/snippet}

<style>
	.settings-subpage {
		min-height: 100vh;
	}

	.settings-content {
		display: grid;
		gap: 1.2rem;
		padding: 1rem;
	}

	.settings-section,
	.form-panel,
	.setting-copy {
		display: grid;
		gap: 0.55rem;
		min-width: 0;
	}

	.form-panel {
		padding: 1rem;
	}

	.setting-row {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.75rem;
		min-height: 4.35rem;
		padding: 0.8rem 1rem;
	}

	.setting-icon {
		display: grid;
		width: 2.15rem;
		height: 2.15rem;
		place-items: center;
		border-radius: var(--radius-box);
	}

	.setting-title {
		font-weight: 650;
		overflow-wrap: anywhere;
	}

	.setting-description {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.79rem;
		line-height: 1.3;
		overflow-wrap: anywhere;
	}

	@media (max-width: 560px) {
		.setting-row {
			grid-template-columns: auto minmax(0, 1fr);
		}

		.setting-row > :global(select) {
			grid-column: 2;
			grid-row: 2;
			justify-self: start;
		}
	}
</style>
