<script lang="ts">
	import { page } from '$app/state';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { graphemeCount } from '$lib/text/graphemes';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariBlueskyProfileEditPresenterController } from '@flare/web-presenters/kagariBlueskyProfileEdit.svelte';
	import ProfileEditShell from './ProfileEditShell.svelte';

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

	$effect(() => {
		if (!draft || loaded) return;
		displayName = draft.displayName;
		description = draft.description;
		pronouns = draft.pronouns;
		links = draft.links.map((link) => ({ url: link.url, title: link.title, uri: link.uri, cid: link.cid }));
		loaded = true;
	});

	const linksValid = $derived(links.every((link) => !link.url.trim() || link.url.trim().startsWith('https://')));
	const fieldsValid = $derived(
		linksValid &&
			graphemeCount(displayName) <= NAME_MAX &&
			graphemeCount(description) <= DESCRIPTION_MAX &&
			graphemeCount(pronouns) <= PRONOUNS_MAX
	);
	const fieldsChanged = $derived(
		!!draft &&
			loaded &&
			(displayName.trim() !== draft.displayName ||
				description.trim() !== draft.description ||
				pronouns.trim() !== draft.pronouns ||
				JSON.stringify(cleanLinks()) !==
					JSON.stringify(draft.links.map((link) => ({ url: link.url, title: link.title, uri: link.uri, cid: link.cid }))))
	);

	function cleanLinks(): EditableLink[] {
		return links
			.filter((link) => link.url.trim())
			.map((link) => ({ url: link.url.trim(), title: link.title.trim(), uri: link.uri, cid: link.cid }));
	}

	function save(imagesJson: string, onResult: (ok: boolean) => void) {
		editor.save(
			displayName.trim(),
			description.trim(),
			pronouns.trim(),
			JSON.stringify(cleanLinks()),
			imagesJson,
			(ok) => {
				if (ok) loaded = false;
				onResult(ok);
			}
		);
	}
</script>

<ProfileEditShell
	loadState={editor.draft.type}
	{draft}
	saving={editor.saving}
	onRetry={() => editor.refresh()}
	{fieldsChanged}
	{fieldsValid}
	onSave={save}
>
	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditName()}</span>
		<input class="input w-full" class:input-error={graphemeCount(displayName) > NAME_MAX} bind:value={displayName} />
		<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: NAME_MAX - graphemeCount(displayName) })}</span>
	</label>

	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditDescription()}</span>
		<textarea
			class="textarea w-full"
			class:textarea-error={graphemeCount(description) > DESCRIPTION_MAX}
			rows="5"
			bind:value={description}
		></textarea>
		<span class="profile-edit-remaining">
			{m.kagariProfileEditRemaining({ count: DESCRIPTION_MAX - graphemeCount(description) })}
		</span>
	</label>

	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditPronouns()}</span>
		<input class="input w-full" class:input-error={graphemeCount(pronouns) > PRONOUNS_MAX} bind:value={pronouns} />
		<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: PRONOUNS_MAX - graphemeCount(pronouns) })}</span>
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
</ProfileEditShell>

<style>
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
</style>
