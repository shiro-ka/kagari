<script lang="ts">
	import AppBackButton from '$lib/components/AppBackButton.svelte';
	import AppTopBar from '$lib/components/AppTopBar.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { appHref } from '$lib/routing';
	import UiTimelinePost from '$lib/components/UiTimeline/Post.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { deckLayout } from '$lib/deck/deckLayout.svelte';
	import { shortcutSettings } from '$lib/shortcuts/shortcutSettings.svelte';
	import {
		bottomBarBehaviors,
		resolveBottomBarBehavior,
		useEnvironmentSettings,
		type AvatarShape,
		type BottomBarBehavior,
		type BottomBarStyle,
		type PostActionStyle,
		type Theme,
		type TimelineAutoRefreshInterval,
		type TimelineDisplayMode,
		type VideoAutoplay,
	} from '$lib/environment/environmentSettings.svelte';
	import type { TimelineMediaLayout } from '@flare/web-presenters/settings.svelte';
	import type {
		KagariDeckButton,
		KagariReactionLayout,
		KagariRemoteReactionMode,
		KagariVerifiedBadge,
	} from '@flare/web-presenters/environmentSettings.svelte';
	import { createAppearancePresenter } from '@flare/web-presenters/appearance.svelte';
	import { createSettingsPresenter } from '@flare/web-presenters/settings.svelte';
	import HideSettings from '$lib/components/settings/HideSettings.svelte';
	import { getLocale, locales } from '$lib/paraglide/runtime';
	import type { UiTimelineV2Post as TimelinePost } from '@flare/web-presenters/timeline.svelte';

	type PageKind = 'look' | 'home' | 'post' | 'buttons' | 'media' | 'hide' | 'links';
	type SelectOption<T extends string> = {
		label: string;
		value: T;
	};

	let { kind }: { kind: PageKind } = $props();

	const environmentSettings = useEnvironmentSettings();
	const appearancePreview = createAppearancePresenter();
	const appearanceSettings = createSettingsPresenter();
	const globalAppearanceState = $derived(environmentSettings.globalAppearance());
	const globalAppearance = $derived(
		globalAppearanceState.type === 'Success' ? globalAppearanceState.data : null
	);
	const timelineAppearanceState = $derived(environmentSettings.timelineAppearance());
	const timelineAppearance = $derived(
		timelineAppearanceState.type === 'Success' ? timelineAppearanceState.data : null
	);
	const appSettingsState = $derived(environmentSettings.appSettings());
	const appSettings = $derived(
		appSettingsState.type === 'Success' ? appSettingsState.data : null
	);
	const pageTitle = $derived(titleForKind(kind));
	const languageName = currentLanguageName();

	function currentLanguageName(): string {
		const locale = getLocale();
		const language = locale.split('-')[0];
		const shared = new Set(locales.filter((item) => item.includes('-') && item.split('-')[0] === language)).size > 1;
		return new Intl.DisplayNames([locale], { type: 'language' }).of(shared ? locale : language) ?? locale;
	}
	const sampleStatus = $derived(appearancePreview.sampleStatus);

	const themeOptions = $derived<SelectOption<Theme>[]>([
		{ label: m.settingsAppearanceThemeAuto(), value: 'SYSTEM' },
		{ label: m.settingsAppearanceThemeLight(), value: 'LIGHT' },
		{ label: m.settingsAppearanceThemeDark(), value: 'DARK' },
	]);
	const avatarShapeOptions = $derived<SelectOption<AvatarShape>[]>([
		{ label: m.settingsAppearanceAvatarShapeRound(), value: 'CIRCLE' },
		{ label: m.settingsAppearanceAvatarShapeSquare(), value: 'SQUARE' },
	]);
	const timelineDisplayOptions = $derived<SelectOption<TimelineDisplayMode>[]>([
		{ label: m.settingsAppearanceTimelineDisplayModeCard(), value: 'Card' },
		{ label: m.settingsAppearanceTimelineDisplayModePlain(), value: 'Plain' },
		{ label: m.settingsAppearanceTimelineDisplayModeGallery(), value: 'Gallery' },
	]);
	const postActionOptions = $derived<SelectOption<PostActionStyle>[]>([
		{ label: m.settingsAppearancePostActionStyleHidden(), value: 'Hidden' },
		{ label: m.settingsAppearancePostActionStyleLeftAligned(), value: 'LeftAligned' },
		{ label: m.settingsAppearancePostActionStyleRightAligned(), value: 'RightAligned' },
		{ label: m.settingsAppearancePostActionStyleStretch(), value: 'Stretch' },
	]);
	const videoAutoplayOptions = $derived<SelectOption<VideoAutoplay>[]>([
		{ label: m.settingsAppearanceVideoAutoplayNever(), value: 'NEVER' },
		{ label: m.settingsAppearanceVideoAutoplayWifi(), value: 'WIFI' },
		{ label: m.settingsAppearanceVideoAutoplayAlways(), value: 'ALWAYS' },
	]);

	const bottomBarStyleOptions = $derived<SelectOption<BottomBarStyle>[]>([
		{ label: m.settingsAppearanceBottomBarStyleClassic(), value: 'Classic' },
		{ label: m.settingsAppearanceBottomBarStyleFloating(), value: 'Floating' },
		{ label: m.settingsAppearanceBottomBarStyleFloatingCompact(), value: 'FloatingCompact' },
	]);

	const bottomBarBehaviorLabels: Record<BottomBarBehavior, () => string> = {
		AlwaysShow: () => m.settingsAppearanceBottomBarBehaviorFixed(),
		MinimizeOnScroll: () => m.settingsAppearanceBottomBarBehaviorMinimize(),
		HideOnScroll: () => m.settingsAppearanceBottomBarBehaviorHide(),
	};

	const mediaLayoutOptions = $derived<SelectOption<TimelineMediaLayout>[]>([
		{ label: m.settingsAppearanceMediaLayoutGrid(), value: 'Grid' },
		{ label: m.settingsAppearanceMediaLayoutCarousel(), value: 'Carousel' },
	]);

	const deckButtonOptions = $derived<SelectOption<KagariDeckButton>[]>([
		{ label: m.kagariSettingsDeckButtonAuto(), value: 'Auto' },
		{ label: m.kagariSettingsDeckButtonAlways(), value: 'Always' },
		{ label: m.kagariSettingsDeckButtonNever(), value: 'Never' },
	]);

	const verifiedBadgeOptions = $derived<SelectOption<KagariVerifiedBadge>[]>([
		{ label: m.kagariSettingsVerifiedBadgeOff(), value: 'Off' },
		{ label: m.kagariSettingsVerifiedBadgeSimple(), value: 'Simple' },
		{ label: m.kagariSettingsVerifiedBadgeOn(), value: 'On' },
	]);
	const reactionLayoutOptions = $derived<SelectOption<KagariReactionLayout>[]>([
		{ label: m.kagariSettingsReactionLayoutFirstSixteen(), value: 'FirstSixteen' },
		{ label: m.kagariSettingsReactionLayoutTwoLines(), value: 'TwoLines' },
		{ label: m.kagariSettingsReactionLayoutOneLineScroll(), value: 'OneLineScroll' },
	]);

	const remoteReactionOptions = $derived<SelectOption<KagariRemoteReactionMode>[]>([
		{ label: m.kagariSettingsRemoteReactionsAsIs(), value: 'AsIs' },
		{ label: m.kagariSettingsRemoteReactionsMergeIntoHeart(), value: 'MergeIntoHeart' },
		{ label: m.kagariSettingsRemoteReactionsHidden(), value: 'Hidden' },
	]);

	const autoRefreshOptions = $derived<SelectOption<TimelineAutoRefreshInterval>[]>([
		{ label: m.settingsAutoRefreshDisabled(), value: 'DISABLED' },
		{ label: m.settingsAutoRefreshOneMinute(), value: 'ONE_MINUTE' },
		{ label: m.settingsAutoRefreshFiveMinutes(), value: 'FIVE_MINUTES' },
		{ label: m.settingsAutoRefreshFifteenMinutes(), value: 'FIFTEEN_MINUTES' },
		{ label: m.settingsAutoRefreshThirtyMinutes(), value: 'THIRTY_MINUTES' },
		{ label: m.settingsAutoRefreshOneHour(), value: 'ONE_HOUR' },
	]);

	function titleForKind(value: PageKind): string {
		switch (value) {
			case 'look':
				return m.kagariSetLook();
			case 'home':
				return m.kagariSetHome();
			case 'post':
				return m.kagariSettingsGroupPost();
			case 'buttons':
				return m.kagariSetButtons();
			case 'media':
				return m.kagariSetMedia();
			case 'hide':
				return m.kagariSetHide();
			case 'links':
				return m.kagariSetLinks();
		}
	}

	function checked(event: Event): boolean {
		return (event.currentTarget as HTMLInputElement).checked;
	}

	function numberValue(event: Event): number {
		return Number((event.currentTarget as HTMLInputElement).value);
	}

	function selectValue<T extends string>(event: Event): T {
		return (event.currentTarget as HTMLSelectElement).value as T;
	}

	function asTimelinePost(value: unknown): TimelinePost {
		return value as TimelinePost;
	}
</script>

<div class="appearance-page bg-base-200">
	<AppTopBar title={pageTitle}>
		{#snippet start()}
			<AppBackButton />
		{/snippet}
	</AppTopBar>

	<div class="appearance-content">
		{#if globalAppearance && timelineAppearance}
			{#if kind === 'look'}
				<section class="settings-group">
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow('Palette', m.settingsAppearanceTheme(), '', globalAppearance.theme, themeOptions, (event) =>
							appearanceSettings.updateTheme(selectValue<Theme>(event))
						)}
						{@render ToggleRow('Palette', m.kagariSetHighContrast(), '', globalAppearance.pureColorMode, (event) => appearanceSettings.updatePureColorMode(checked(event)))}
						{@render RangeRow(
							'Edit',
							m.kagariSetFontSize(),
							`${globalAppearance.fontSizeDiff > 0 ? '+' : ''}${globalAppearance.fontSizeDiff}`,
							-2,
							4,
							1,
							globalAppearance.fontSizeDiff,
							(event) => appearanceSettings.updateFontScale(numberValue(event))
						)}
						{@render SelectRow('Profile', m.settingsAppearanceAvatarShape(), '', timelineAppearance.avatarShape, avatarShapeOptions, (event) =>
							appearanceSettings.updateAvatarShape(selectValue<AvatarShape>(event))
						)}
						{@render LinkRow('Translate', m.settingsLanguageTitle(), '/settings/language', languageName)}
					</div>
				</section>
			{:else if kind === 'home'}
				{#if appSettings}
					<section class="settings-group">
						<h2 class="group-title">{m.kagariSetHomeRefresh()}</h2>
						<div class="list rounded-box border border-kagari-line bg-base-100">
							{@render ToggleRow('ChevronDown', m.kagariSettingsTimelineNewestAtBottom(), '', appSettings.timelineNewestAtBottom, (event) => appearanceSettings.updateTimelineNewestAtBottom(checked(event)))}
							{@render ToggleRow('Bookmark', m.kagariSetRememberPosition(), '', appSettings.rememberHomeTimelinePosition, (event) => appearanceSettings.updateRememberHomeTimelinePosition(checked(event)))}
							{@render ToggleRow('Refresh', m.kagariSetRefreshOnLaunch(), '', appSettings.refreshHomeTimelineOnLaunch, (event) => appearanceSettings.updateRefreshHomeTimelineOnLaunch(checked(event)))}
							{@render SelectRow('Refresh', m.kagariSetAutoRefresh(), '', appSettings.homeTimelineAutoRefreshInterval === 'REALTIME'
								? 'FIVE_MINUTES'
								: appSettings.homeTimelineAutoRefreshInterval, autoRefreshOptions, (event) =>
								appearanceSettings.updateHomeTimelineAutoRefreshInterval(selectValue<TimelineAutoRefreshInterval>(event))
							)}
						</div>
					</section>
				{/if}
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetHomeTabs()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render LinkRow('List', m.kagariSetEditTabs(), '/tabs', '')}
						{@render ToggleRow('TableList', m.settingsAppearanceDeckMode(), m.kagariSetDeckModeDesc(), globalAppearance.deckMode, (event) => appearanceSettings.updateDeckMode(checked(event)))}
						{@render ToggleRow('TableList', m.settingsDeckColumnsOnNarrow(), '', deckLayout.columnsOnNarrow, (event) => deckLayout.setColumnsOnNarrow(checked(event)))}
						{@render SelectRow('TableList', m.kagariSettingsDeckButton(), '', globalAppearance.kagariDeckButton, deckButtonOptions, (event) =>
							appearanceSettings.updateKagariDeckButton(selectValue<KagariDeckButton>(event))
						)}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetBottomBar()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow('Palette', m.kagariSetBarStyle(), '', globalAppearance.bottomBarStyle, bottomBarStyleOptions, (event) =>
							appearanceSettings.updateBottomBarStyle(selectValue<BottomBarStyle>(event))
						)}
						{@render SelectRow('Sliders', m.kagariSetBarScroll(), '', resolveBottomBarBehavior(globalAppearance.bottomBarStyle, globalAppearance.bottomBarBehavior), bottomBarBehaviors(globalAppearance.bottomBarStyle).map((value) => ({
							label: bottomBarBehaviorLabels[value](),
							value,
						})), (event) =>
							appearanceSettings.updateBottomBarBehavior(selectValue<BottomBarBehavior>(event))
						)}
						{@render ToggleRow('List', m.kagariSetBarLabels(), '', globalAppearance.showBottomBarLabels, (event) => appearanceSettings.updateShowBottomBarLabels(checked(event)))}
					</div>
				</section>
			{:else if kind === 'post'}
				{@render PreviewBlock()}
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetPostShape()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow('TableList', m.kagariSetDisplayMode(), '', timelineAppearance.timelineDisplayMode, timelineDisplayOptions, (event) =>
							appearanceSettings.updateTimelineDisplayMode(selectValue<TimelineDisplayMode>(event))
						)}
						{@render ToggleRow('News', m.kagariSetFullWidth(), '', timelineAppearance.fullWidthPost, (event) => appearanceSettings.updateFullWidthPost(checked(event)))}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetPostName()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('ClockRotateLeft', m.kagariSetAbsoluteTime(), m.kagariSetAbsoluteTimeDesc(), timelineAppearance.absoluteTimestamp, (event) => appearanceSettings.updateAbsoluteTimestamp(checked(event)))}
						{@render ToggleRow('World', m.kagariSetPlatformLogo(), '', timelineAppearance.showPlatformLogo, (event) => appearanceSettings.updateShowPlatformLogo(checked(event)))}
						{@render SelectRow('Verified', m.kagariSettingsVerifiedBadge(), '', globalAppearance.kagariVerifiedBadge, verifiedBadgeOptions, (event) =>
							appearanceSettings.updateKagariVerifiedBadge(selectValue<KagariVerifiedBadge>(event))
						)}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetPostLinks()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('World', m.kagariSetLinkCard(), '', timelineAppearance.showLinkPreview, (event) => appearanceSettings.updateShowLinkPreview(checked(event)))}
						{#if timelineAppearance.showLinkPreview}
							{@render ToggleRow('List', m.kagariSetLinkCardSmall(), '', timelineAppearance.compatLinkPreview, (event) => appearanceSettings.updateCompatLinkPreview(checked(event)))}
						{/if}
						{@render ToggleRow('Eye', m.kagariSetHiddenReplies(), m.kagariSetHiddenRepliesDesc(), globalAppearance.kagariShowHiddenReplies, (event) => appearanceSettings.updateKagariShowHiddenReplies(checked(event)))}
					</div>
				</section>
			{:else if kind === 'buttons'}
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetButtonsGroup()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow('Reply', m.kagariSetButtonsPosition(), '', timelineAppearance.postActionStyle, postActionOptions, (event) =>
							appearanceSettings.updatePostActionStyle(selectValue<PostActionStyle>(event))
						)}
						{#if timelineAppearance.postActionStyle !== 'Hidden'}
							{@render ToggleRow('List', m.kagariSetButtonsCounts(), '', timelineAppearance.showNumbers, (event) => appearanceSettings.updateShowNumbers(checked(event)))}
							{@render ToggleRow('Sliders', m.settingsPostActionFixedWidth(), '', timelineAppearance.postActionFixedWidth, (event) => appearanceSettings.updatePostActionFixedWidth(checked(event)))}
						{/if}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetReactionsGroup()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('FaceSmile', m.kagariSetReactionsShow(), '', timelineAppearance.showEmojiReactions, (event) => appearanceSettings.updateShowEmojiReactions(checked(event)))}
						{#if timelineAppearance.showEmojiReactions}
							{@render SelectRow('TableList', m.kagariSetReactionsAmount(), '', globalAppearance.kagariReactionLayout, reactionLayoutOptions, (event) =>
								appearanceSettings.updateKagariReactionLayout(selectValue<KagariReactionLayout>(event))
							)}
							{@render SelectRow('Misskey', m.kagariSetReactionsRemote(), 'Misskey', globalAppearance.kagariRemoteReactionMode, remoteReactionOptions, (event) =>
								appearanceSettings.updateKagariRemoteReactionMode(selectValue<KagariRemoteReactionMode>(event))
							)}
							{@render ToggleRow('Misskey', m.kagariSetReactionsAvailable(), 'Misskey', globalAppearance.kagariAvailableReactionsFirst, (event) => appearanceSettings.updateKagariAvailableReactionsFirst(checked(event)))}
						{/if}
					</div>
				</section>
			{:else if kind === 'media'}
				{@render PreviewBlock()}
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetMediaList()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('Image', m.kagariSetMediaShow(), '', timelineAppearance.showMedia, (event) => appearanceSettings.updateShowMedia(checked(event)))}
						{#if timelineAppearance.showMedia}
							{@render SelectRow('TableList', m.kagariSetMediaMany(), '', timelineAppearance.mediaLayout, mediaLayoutOptions, (event) =>
								appearanceSettings.updateMediaLayout(selectValue<TimelineMediaLayout>(event))
							)}
							{@render ToggleRow('Image', m.kagariSetMediaNine(), '', timelineAppearance.limitMediaGridToNine, (event) => appearanceSettings.updateLimitMediaGridToNine(checked(event)))}
							{@render ToggleRow('PhotoFilm', m.kagariSetMediaUncropped(), '', timelineAppearance.expandMediaSize, (event) => appearanceSettings.updateExpandMediaSize(checked(event)))}
							{#if timelineAppearance.expandMediaSize}
								{@render ToggleRow('PhotoFilm', m.kagariSetMediaTall(), '', timelineAppearance.limitSingleMediaHeight, (event) => appearanceSettings.updateLimitSingleMediaHeight(checked(event)))}
							{/if}
							{@render SelectRow('Video', m.settingsAppearanceVideoAutoplay(), '', timelineAppearance.videoAutoplay, videoAutoplayOptions, (event) =>
								appearanceSettings.updateVideoAutoplay(selectValue<VideoAutoplay>(event))
							)}
						{/if}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetMediaOpen()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('Comment', m.kagariSetMediaWithPost(), '', globalAppearance.showPostInMediaViewer, (event) => appearanceSettings.updateShowPostInMediaViewer(checked(event)))}
						{@render ToggleRow('Pixiv', m.kagariSetMediaPixiv(), '', globalAppearance.kagariPixivOpenPostOnMediaClick, (event) => appearanceSettings.updateKagariPixivOpenPostOnMediaClick(checked(event)))}
					</div>
				</section>
			{:else if kind === 'hide'}
				<HideSettings
					showSensitive={timelineAppearance.showSensitiveContent}
					showWarnedLabels={globalAppearance.kagariShowWarnedLabels}
					expandContentWarning={timelineAppearance.expandContentWarning}
					onShowSensitive={(value) => appearanceSettings.updateKagariShowSensitiveMedia(value)}
					onExpandContentWarning={(value) => appearanceSettings.updateExpandContentWarning(value)}
				/>
			{:else if kind === 'links'}
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetLinksPost()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('World', m.kagariSetLinksShorten(), 'Bluesky', globalAppearance.kagariShortenLinks, (event) => appearanceSettings.updateKagariShortenLinks(checked(event)))}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetLinksOpen()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('World', m.kagariSetLinksInApp(), '', globalAppearance.inAppBrowser, (event) => appearanceSettings.updateInAppBrowser(checked(event)))}
						{@render ToggleRow('CircleExclamation', m.kagariSetLinksMismatch(), '', globalAppearance.kagariWarnMismatchedLinks, (event) => appearanceSettings.updateKagariWarnMismatchedLinks(checked(event)))}
						{@render LinkRow('Share', m.kagariSetLinksBySite(), '/settings/link-defaults', '')}
					</div>
				</section>
				<section class="settings-group">
					<h2 class="group-title">{m.kagariSetLinksKeys()}</h2>
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render ToggleRow('Keyboard', m.kagariSettingsShortcuts(), '', shortcutSettings.enabled, (event) => shortcutSettings.setEnabled(checked(event)))}
						{@render LinkRow('Keyboard', m.kagariShortcutBindingsTitle(), '/settings/shortcuts', '')}
					</div>
				</section>
			{/if}
		{:else if globalAppearanceState.type === 'Error' || timelineAppearanceState.type === 'Error'}
			<div class="alert alert-error">
				<FaIcon name="CircleExclamation" size={18} />
				<span>{m.settingsAppearanceLoadError()}</span>
			</div>
		{:else}
			<div class="settings-loading rounded-box border border-kagari-line bg-base-100">
				<div class="skeleton h-14 w-full"></div>
				<div class="skeleton h-14 w-full"></div>
				<div class="skeleton h-14 w-full"></div>
			</div>
		{/if}
	</div>
</div>

{#snippet SelectRow<T extends string>(
	icon: string,
	title: string,
	description: string,
	value: T,
	options: SelectOption<T>[],
	onchange: (event: Event) => void
)}
	<label class="list-row setting-row">
		{@render Icon(icon)}
		{@render Copy(title, description)}
		<select class="select select-sm w-48 max-w-full" {value} {onchange}>
			{#each options as option (option.value)}
				<option value={option.value}>{option.label}</option>
			{/each}
		</select>
	</label>
{/snippet}

{#snippet LinkRow(icon: string, title: string, href: string, value: string)}
	<a class="list-row setting-row" href={appHref(href)}>
		{@render Icon(icon)}
		{@render Copy(title, '')}
		<span class="setting-trailing">
			{#if value}<span class="setting-description">{value}</span>{/if}
			<FaIcon name="ChevronRight" size={12} />
		</span>
	</a>
{/snippet}

{#snippet ToggleRow(
	icon: string,
	title: string,
	description: string,
	value: boolean,
	onchange: (event: Event) => void
)}
	<label class="list-row setting-row">
		{@render Icon(icon)}
		{@render Copy(title, description)}
		<input class="toggle toggle-sm" type="checkbox" checked={value} {onchange} />
	</label>
{/snippet}

{#snippet RangeRow(
	icon: string,
	title: string,
	description: string,
	min: number,
	max: number,
	step: number,
	value: number,
	oninput: (event: Event) => void
)}
	<label class="list-row setting-row range-row">
		{@render Icon(icon)}
		{@render Copy(title, description)}
		<input class="range range-xs" type="range" {min} {max} {step} {value} {oninput} />
	</label>
{/snippet}

{#snippet Icon(icon: string)}
	<span class="setting-icon bg-base-200 text-base-content">
		<FaIcon name={icon} size={18} />
	</span>
{/snippet}

{#snippet Copy(title: string, description: string)}
	<span class="setting-copy">
		<span class="setting-title">{title}</span>
		{#if description}<span class="setting-description">{description}</span>{/if}
	</span>
{/snippet}

{#snippet PreviewBlock()}
	{#if sampleStatus.type !== 'Error'}
		<section class="preview-section" aria-label={m.previewAriaLabel()}>
			{#if sampleStatus.type === 'Success'}
				<div class="preview-post">
					<UiTimelinePost
						post={asTimelinePost(sampleStatus.data)}
						forceHideActions={false}
						showParents={false}
					/>
				</div>
			{:else}
				<div class="preview-loading rounded-box border border-kagari-line bg-base-100">
					<div class="skeleton h-10 w-10 rounded-full"></div>
					<div class="grid gap-2">
						<div class="skeleton h-4 w-36"></div>
						<div class="skeleton h-4 w-full"></div>
						<div class="skeleton h-20 w-full"></div>
					</div>
				</div>
			{/if}
		</section>
	{/if}
{/snippet}

<style>
	.appearance-page {
		min-height: 100vh;
	}

	.appearance-content {
		display: grid;
		gap: 1rem;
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

	.settings-group {
		display: grid;
		gap: 0.45rem;
		min-width: 0;
	}

	.group-title {
		padding-inline: 0.25rem;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.8rem;
		font-weight: 700;
	}

	.setting-trailing {
		display: inline-flex;
		align-items: center;
		gap: 0.45rem;
	}

	.range-row {
		grid-template-columns: auto minmax(0, 1fr) minmax(10rem, 16rem);
	}

	.setting-icon {
		display: grid;
		width: 2.15rem;
		height: 2.15rem;
		place-items: center;
		border-radius: var(--radius-box);
	}

	.setting-copy {
		display: grid;
		gap: 0.18rem;
		min-width: 0;
	}

	.setting-title {
		overflow-wrap: anywhere;
		font-size: 0.96rem;
		font-weight: 650;
		line-height: 1.25;
	}

	.setting-description {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.79rem;
		line-height: 1.3;
		overflow-wrap: anywhere;
	}

	.preview-post {
		overflow: hidden;
		border: 1px solid var(--kagari-line);
		border-radius: var(--radius-box);
		background: var(--color-base-100);
	}

	.preview-loading {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr);
		gap: 0.75rem;
		padding: 1rem;
	}

	.settings-loading {
		display: grid;
		gap: 0.75rem;
		padding: 1rem;
	}

	@media (max-width: 560px) {
		.setting-row,
		.range-row {
			grid-template-columns: auto minmax(0, 1fr);
		}

		.setting-row > :global(.select),
		.setting-row > :global(.range) {
			grid-column: 2;
			grid-row: 2;
			justify-self: start;
		}

		.setting-row > :global(.range) {
			width: 100%;
		}
	}
</style>
