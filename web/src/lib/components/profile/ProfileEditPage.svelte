<script lang="ts">
	import { page } from '$app/state';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariBlueskyProfileEditPresenterController } from '@flare/web-presenters/kagariBlueskyProfileEdit.svelte';
	import { encodeProfileImage, type EncodedProfileImage } from './profileImage';

	const NAME_MAX = 64;
	const DESCRIPTION_MAX = 256;
	const PRONOUNS_MAX = 20;
	const LINK_TITLE_MAX = 40;
	const LINKS_MAX = 10;

	type EditableLink = { url: string; title: string; uri: string | null; cid: string | null };

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const editor = useReactiveRetainedPresenter(
		() => `profile-edit:${routeAccountKey}`,
		() => createKagariBlueskyProfileEditPresenterController(parseMicroBlogKey(routeAccountKey))
	);
	const draft = $derived(editor.draft.type === 'Success' ? editor.draft.data : null);

	let loaded = $state(false);
	let displayName = $state('');
	let description = $state('');
	let pronouns = $state('');
	let links = $state<EditableLink[]>([]);
	let avatar = $state<EncodedProfileImage | null>(null);
	let banner = $state<EncodedProfileImage | null>(null);
	let bannerRemoved = $state(false);
	let failed = $state(false);
	let discardDialog = $state<HTMLDialogElement | null>(null);
	let avatarInput = $state<HTMLInputElement | null>(null);
	let bannerInput = $state<HTMLInputElement | null>(null);

	$effect(() => {
		if (!draft || loaded) return;
		displayName = draft.displayName;
		description = draft.description;
		pronouns = draft.pronouns;
		links = draft.links.map((link) => ({ url: link.url, title: link.title, uri: link.uri, cid: link.cid }));
		loaded = true;
	});

	const avatarPreview = $derived(avatar?.previewUrl ?? draft?.avatarUrl ?? null);
	const bannerPreview = $derived(banner?.previewUrl ?? (bannerRemoved ? null : (draft?.bannerUrl ?? null)));
	const linksValid = $derived(links.every((link) => !link.url.trim() || link.url.trim().startsWith('https://')));
	const fieldsValid = $derived(
		linksValid &&
			displayName.length <= NAME_MAX &&
			description.length <= DESCRIPTION_MAX &&
			pronouns.length <= PRONOUNS_MAX
	);
	const changed = $derived(
		!!draft &&
			loaded &&
			(displayName.trim() !== draft.displayName ||
				description.trim() !== draft.description ||
				pronouns.trim() !== draft.pronouns ||
				JSON.stringify(cleanLinks()) !==
					JSON.stringify(draft.links.map((link) => ({ url: link.url, title: link.title, uri: link.uri, cid: link.cid }))) ||
				avatar !== null ||
				banner !== null ||
				bannerRemoved)
	);

	function cleanLinks(): EditableLink[] {
		return links
			.filter((link) => link.url.trim())
			.map((link) => ({ url: link.url.trim(), title: link.title.trim(), uri: link.uri, cid: link.cid }));
	}

	async function pickImage(event: Event, kind: 'avatar' | 'banner') {
		const input = event.currentTarget as HTMLInputElement;
		const file = input.files?.[0];
		input.value = '';
		if (!file) return;
		const encoded = await encodeProfileImage(file, kind);
		if (kind === 'avatar') {
			avatar = encoded;
		} else {
			banner = encoded;
			bannerRemoved = false;
		}
	}

	function removeBanner() {
		banner = null;
		bannerRemoved = true;
	}

	function save() {
		if (!changed || !fieldsValid || editor.saving) return;
		failed = false;
		const images = {
			avatar: avatar ? { bytesBase64: avatar.bytesBase64, mimeType: avatar.mimeType } : null,
			banner: banner ? { bytesBase64: banner.bytesBase64, mimeType: banner.mimeType } : null,
			removeBanner: bannerRemoved && banner === null,
		};
		editor.save(
			displayName.trim(),
			description.trim(),
			pronouns.trim(),
			JSON.stringify(cleanLinks()),
			JSON.stringify(images),
			(ok) => {
				if (ok) {
					loaded = false;
					avatar = null;
					banner = null;
					bannerRemoved = false;
					globalThis.history.back();
				} else {
					failed = true;
				}
			}
		);
	}

	function goBack() {
		if (changed) {
			discardDialog?.showModal();
		} else {
			globalThis.history.back();
		}
	}

	function discard() {
		discardDialog?.close();
		globalThis.history.back();
	}
</script>

<div class="profile-edit-page bg-base-100">
	<AppTopBar title={m.kagariProfileEditTitle()}>
		{#snippet start()}
			<button class="btn btn-ghost btn-sm btn-square" type="button" aria-label={m.actionCancel()} onclick={goBack}>
				<FaIcon name="Back" size={14} />
			</button>
		{/snippet}
		{#snippet end()}
			<button
				class="btn btn-primary btn-sm"
				type="button"
				disabled={!changed || !fieldsValid || editor.saving}
				onclick={save}
			>
				{editor.saving ? m.kagariProfileEditSaving() : m.kagariProfileEditSave()}
			</button>
		{/snippet}
	</AppTopBar>

	{#if editor.draft.type === 'Loading'}
		<div class="profile-edit-state">
			<span class="loading loading-spinner loading-md"></span>
		</div>
	{:else if editor.draft.type === 'Error'}
		<div class="profile-edit-state">
			<div class="alert alert-error"><span>{m.kagariProfileEditLoadFailed()}</span></div>
		</div>
	{:else}
		<div class="profile-edit-content">
			{#if failed}
				<div class="alert alert-error"><span>{m.kagariProfileEditFailed()}</span></div>
			{/if}

			<div class="profile-edit-images">
				<div class="profile-edit-banner bg-base-300">
					{#if bannerPreview}
						<img src={bannerPreview} alt="" />
					{/if}
				</div>
				<div class="profile-edit-avatar bg-base-300">
					{#if avatarPreview}
						<img src={avatarPreview} alt="" />
					{/if}
				</div>
			</div>
			<div class="profile-edit-image-actions">
				<button class="btn btn-sm" type="button" onclick={() => avatarInput?.click()}>
					{m.kagariProfileEditChangeAvatar()}
				</button>
				<button class="btn btn-sm" type="button" onclick={() => bannerInput?.click()}>
					{m.kagariProfileEditChangeBanner()}
				</button>
				{#if bannerPreview}
					<button class="btn btn-sm btn-ghost" type="button" onclick={removeBanner}>
						{m.kagariProfileEditRemoveBanner()}
					</button>
				{/if}
				<input
					class="profile-edit-file"
					type="file"
					accept="image/*"
					bind:this={avatarInput}
					onchange={(event) => pickImage(event, 'avatar')}
				/>
				<input
					class="profile-edit-file"
					type="file"
					accept="image/*"
					bind:this={bannerInput}
					onchange={(event) => pickImage(event, 'banner')}
				/>
			</div>

			<label class="profile-edit-field">
				<span class="profile-edit-label">{m.kagariProfileEditName()}</span>
				<input class="input w-full" class:input-error={displayName.length > NAME_MAX} bind:value={displayName} />
				<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: NAME_MAX - displayName.length })}</span>
			</label>

			<label class="profile-edit-field">
				<span class="profile-edit-label">{m.kagariProfileEditDescription()}</span>
				<textarea
					class="textarea w-full"
					class:textarea-error={description.length > DESCRIPTION_MAX}
					rows="5"
					bind:value={description}
				></textarea>
				<span class="profile-edit-remaining">
					{m.kagariProfileEditRemaining({ count: DESCRIPTION_MAX - description.length })}
				</span>
			</label>

			<label class="profile-edit-field">
				<span class="profile-edit-label">{m.kagariProfileEditPronouns()}</span>
				<input class="input w-full" class:input-error={pronouns.length > PRONOUNS_MAX} bind:value={pronouns} />
				<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: PRONOUNS_MAX - pronouns.length })}</span>
			</label>

			<div class="profile-edit-field">
				<span class="profile-edit-label">{m.kagariProfileEditLinks()}</span>
				{#each links as link, index (index)}
					<div class="profile-edit-link">
						<div class="profile-edit-link-inputs">
							<input
								class="input w-full"
								class:input-error={!!link.url.trim() && !link.url.trim().startsWith('https://')}
								placeholder={m.kagariProfileEditLinkUrl()}
								aria-label={m.kagariProfileEditLinkUrl()}
								bind:value={link.url}
							/>
							<input
								class="input w-full"
								maxlength={LINK_TITLE_MAX}
								placeholder={m.kagariProfileEditLinkTitle()}
								aria-label={m.kagariProfileEditLinkTitle()}
								bind:value={link.title}
							/>
						</div>
						<button
							class="btn btn-ghost btn-sm btn-square"
							type="button"
							aria-label={m.kagariProfileEditRemoveLink()}
							onclick={() => links.splice(index, 1)}
						>
							<FaIcon name="Delete" size={14} />
						</button>
					</div>
				{/each}
				{#if links.length < LINKS_MAX}
					<button
						class="btn btn-sm btn-ghost profile-edit-add-link"
						type="button"
						onclick={() => links.push({ url: 'https://', title: '', uri: null, cid: null })}
					>
						{m.kagariProfileEditAddLink()}
					</button>
				{/if}
			</div>
		</div>
	{/if}
</div>

<dialog class="modal" bind:this={discardDialog}>
	<div class="modal-box">
		<p class="profile-edit-dialog-title">{m.kagariProfileEditDiscardTitle()}</p>
		<div class="modal-action">
			<button class="btn" type="button" onclick={() => discardDialog?.close()}>{m.actionCancel()}</button>
			<button class="btn btn-error" type="button" onclick={discard}>{m.kagariProfileEditDiscard()}</button>
		</div>
	</div>
	<form method="dialog" class="modal-backdrop">
		<button type="submit">{m.actionCancel()}</button>
	</form>
</dialog>

<style>
	.profile-edit-page {
		min-height: 100vh;
	}

	.profile-edit-state {
		display: grid;
		place-items: center;
		padding: 1.5rem 1rem;
	}

	.profile-edit-content {
		display: grid;
		gap: 1.25rem;
		max-width: 40rem;
		padding: 1rem;
	}

	.profile-edit-images {
		position: relative;
		padding-block-end: 2.5rem;
	}

	.profile-edit-banner {
		aspect-ratio: 3 / 1;
		overflow: hidden;
		border-radius: var(--radius-box);
	}

	.profile-edit-banner img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.profile-edit-avatar {
		position: absolute;
		inset-block-end: 0;
		inset-inline-start: 1rem;
		width: 5rem;
		height: 5rem;
		overflow: hidden;
		border: 3px solid var(--color-base-100);
		border-radius: 9999px;
	}

	.profile-edit-avatar img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.profile-edit-image-actions {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	.profile-edit-file {
		display: none;
	}

	.profile-edit-field {
		display: grid;
		gap: 0.375rem;
	}

	.profile-edit-label {
		font-size: 0.9rem;
		font-weight: 700;
	}

	.profile-edit-remaining {
		justify-self: end;
		font-size: 0.75rem;
		opacity: 0.6;
	}

	.profile-edit-link {
		display: flex;
		align-items: center;
		gap: 0.5rem;
	}

	.profile-edit-link-inputs {
		display: grid;
		flex: 1;
		gap: 0.25rem;
		min-width: 0;
	}

	.profile-edit-add-link {
		justify-self: start;
	}

	.profile-edit-dialog-title {
		font-weight: 700;
	}
</style>
