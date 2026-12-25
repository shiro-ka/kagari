<script lang="ts">
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { Snippet } from 'svelte';
	import { encodeProfileImage, type CropRect, type EncodedProfileImage, type ProfileImageKind } from './profileImage';
	import ProfileImageCropper from './ProfileImageCropper.svelte';

	type DraftImages = { avatarUrl: string | null; bannerUrl: string | null };

	let {
		loadState,
		draft,
		saving,
		fieldsChanged,
		fieldsValid,
		onSave,
		onRetry,
		children,
	}: {
		loadState: 'Loading' | 'Error' | 'Success';
		draft: DraftImages | null;
		saving: boolean;
		fieldsChanged: boolean;
		fieldsValid: boolean;
		onSave: (imagesJson: string, onResult: (ok: boolean) => void) => void;
		onRetry: () => void;
		children: Snippet;
	} = $props();

	let avatar = $state<EncodedProfileImage | null>(null);
	let banner = $state<EncodedProfileImage | null>(null);
	let bannerRemoved = $state(false);
	let failed = $state(false);
	let discardDialog = $state<HTMLDialogElement | null>(null);
	let avatarInput = $state<HTMLInputElement | null>(null);
	let bannerInput = $state<HTMLInputElement | null>(null);

	const avatarPreview = $derived(avatar?.previewUrl ?? draft?.avatarUrl ?? null);
	const bannerPreview = $derived(banner?.previewUrl ?? (bannerRemoved ? null : (draft?.bannerUrl ?? null)));
	const changed = $derived(fieldsChanged || avatar !== null || banner !== null || bannerRemoved);

	let cropping = $state<{ bitmap: ImageBitmap; kind: ProfileImageKind } | null>(null);
	let imageFailed = $state(false);

	async function pickImage(event: Event, kind: ProfileImageKind) {
		const input = event.currentTarget as HTMLInputElement;
		const file = input.files?.[0];
		input.value = '';
		if (!file) return;
		imageFailed = false;
		let bitmap: ImageBitmap;
		try {
			bitmap = await createImageBitmap(file);
		} catch {
			imageFailed = true;
			return;
		}
		cropping?.bitmap.close();
		cropping = { bitmap, kind };
	}

	function cancelCrop() {
		cropping?.bitmap.close();
		cropping = null;
	}

	async function applyCrop(crop: CropRect) {
		if (!cropping) return;
		const { bitmap, kind } = cropping;
		cropping = null;
		let encoded: Awaited<ReturnType<typeof encodeProfileImage>>;
		try {
			encoded = await encodeProfileImage(bitmap, kind, crop);
		} catch {
			imageFailed = true;
			return;
		} finally {
			bitmap.close();
		}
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
		if (!changed || !fieldsValid || saving) return;
		failed = false;
		const images = {
			avatar: avatar ? { bytesBase64: avatar.bytesBase64, mimeType: avatar.mimeType } : null,
			banner: banner ? { bytesBase64: banner.bytesBase64, mimeType: banner.mimeType } : null,
			removeBanner: bannerRemoved && banner === null,
		};
		onSave(JSON.stringify(images), (ok) => {
			if (ok) {
				avatar = null;
				banner = null;
				bannerRemoved = false;
				globalThis.history.back();
			} else {
				failed = true;
			}
		});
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

<svelte:head>
	<title>{m.kagariProfileEditTitle()} | kagari</title>
</svelte:head>

<div class="profile-edit-page bg-base-100">
	<AppTopBar title={m.kagariProfileEditTitle()}>
		{#snippet start()}
			<button class="btn btn-ghost btn-sm btn-square" type="button" aria-label={m.actionCancel()} onclick={goBack}>
				<FaIcon name="Back" size={14} />
			</button>
		{/snippet}
		{#snippet end()}
			<button class="btn btn-primary btn-sm" type="button" disabled={!changed || !fieldsValid || saving} onclick={save}>
				{saving ? m.kagariProfileEditSaving() : m.kagariProfileEditSave()}
			</button>
		{/snippet}
	</AppTopBar>

	{#if loadState === 'Loading'}
		<div class="profile-edit-state">
			<span class="loading loading-spinner loading-md"></span>
		</div>
	{:else if loadState === 'Error'}
		<div class="profile-edit-state">
			<div class="alert alert-error">
				<span>{m.kagariProfileEditLoadFailed()}</span>
				<button class="btn btn-sm" type="button" onclick={onRetry}>{m.actionRetry()}</button>
			</div>
		</div>
	{:else}
		<div class="profile-edit-content">
			{#if failed}
				<div class="alert alert-error"><span>{m.kagariProfileEditFailed()}</span></div>
			{/if}
			{#if imageFailed}
				<div class="alert alert-error"><span>{m.kagariProfileImageFailed()}</span></div>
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

			{@render children()}
		</div>
	{/if}
</div>

{#if cropping}
	<ProfileImageCropper bitmap={cropping.bitmap} kind={cropping.kind} oncancel={cancelCrop} oncropped={applyCrop} />
{/if}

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
		border-radius: 999px;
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

	.profile-edit-dialog-title {
		font-weight: 700;
	}

	.profile-edit-content :global(.profile-edit-field) {
		display: grid;
		gap: 0.375rem;
	}

	.profile-edit-content :global(.profile-edit-label) {
		font-size: 0.9rem;
		font-weight: 700;
	}

	.profile-edit-content :global(.profile-edit-remaining) {
		justify-self: end;
		font-size: 0.75rem;
		opacity: 0.6;
	}
</style>
