<script lang="ts">
	import { page } from '$app/state';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariTwitterProfileEditPresenterController } from '@flare/web-presenters/kagariTwitterProfileEdit.svelte';
	import ProfileEditShell from './ProfileEditShell.svelte';

	const NAME_MAX = 50;
	const DESCRIPTION_MAX = 160;
	const LOCATION_MAX = 30;
	const URL_MAX = 100;

	const routeAccountKey = $derived(page.params.accountKey ?? '');
	const editor = useReactiveRetainedPresenter(
		() => `profile-edit-twitter:${routeAccountKey}`,
		() => createKagariTwitterProfileEditPresenterController(parseMicroBlogKey(routeAccountKey))
	);
	const draft = $derived(editor.draft.type === 'Success' ? editor.draft.data : null);

	let loaded = $state(false);
	let name = $state('');
	let description = $state('');
	let location = $state('');
	let url = $state('');

	$effect(() => {
		if (!draft || loaded) return;
		name = draft.name;
		description = draft.description;
		location = draft.location;
		url = draft.url;
		loaded = true;
	});

	const fieldsValid = $derived(
		!!name.trim() &&
			name.length <= NAME_MAX &&
			description.length <= DESCRIPTION_MAX &&
			location.length <= LOCATION_MAX &&
			url.length <= URL_MAX
	);
	const fieldsChanged = $derived(
		!!draft &&
			loaded &&
			(name.trim() !== draft.name ||
				description.trim() !== draft.description ||
				location.trim() !== draft.location ||
				url.trim() !== draft.url)
	);

	function save(imagesJson: string, onResult: (ok: boolean) => void) {
		editor.save(name.trim(), description.trim(), location.trim(), url.trim(), imagesJson, (ok) => {
			if (ok) loaded = false;
			onResult(ok);
		});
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
		<input class="input w-full" class:input-error={!name.trim() || name.length > NAME_MAX} bind:value={name} />
		<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: NAME_MAX - name.length })}</span>
	</label>

	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditDescription()}</span>
		<textarea
			class="textarea w-full"
			class:textarea-error={description.length > DESCRIPTION_MAX}
			rows="4"
			bind:value={description}
		></textarea>
		<span class="profile-edit-remaining">
			{m.kagariProfileEditRemaining({ count: DESCRIPTION_MAX - description.length })}
		</span>
	</label>

	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditLocation()}</span>
		<input class="input w-full" class:input-error={location.length > LOCATION_MAX} bind:value={location} />
		<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: LOCATION_MAX - location.length })}</span>
	</label>

	<label class="profile-edit-field">
		<span class="profile-edit-label">{m.kagariProfileEditWebsite()}</span>
		<input class="input w-full" type="url" class:input-error={url.length > URL_MAX} bind:value={url} />
		<span class="profile-edit-remaining">{m.kagariProfileEditRemaining({ count: URL_MAX - url.length })}</span>
	</label>
</ProfileEditShell>
