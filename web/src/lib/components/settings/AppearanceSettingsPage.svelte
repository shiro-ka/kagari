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
	import type { UiTimelineV2Post as TimelinePost } from '@flare/web-presenters/timeline.svelte';

	type PageKind = 'theme' | 'frame' | 'timeline' | 'post' | 'reactions' | 'behavior' | 'media';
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
			case 'theme':
				return m.settingsAppearanceThemeGroupTitle();
			case 'frame':
				return m.kagariSettingsGroupFrame();
			case 'timeline':
				return m.kagariSettingsGroupTimeline();
			case 'post':
				return m.kagariSettingsGroupPost();
			case 'reactions':
				return m.kagariSettingsGroupReactions();
			case 'behavior':
				return m.kagariSettingsGroupBehavior();
			case 'media':
				return m.settingsAppearanceMediaGroupTitle();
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
			{#if kind === 'theme'}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render SelectRow(
						'Palette',
						m.settingsAppearanceTheme(),
						m.settingsAppearanceThemeDescription(),
						globalAppearance.theme,
						themeOptions,
						(event) => appearanceSettings.updateTheme(selectValue<Theme>(event))
					)}
					{@render ToggleRow(
						'Palette',
						m.settingsAppearancePureColor(),
						m.settingsAppearancePureColorDescription(),
						globalAppearance.pureColorMode,
						(event) => appearanceSettings.updatePureColorMode(checked(event))
					)}
					{@render SelectRow(
						'Profile',
						m.settingsAppearanceAvatarShape(),
						m.settingsAppearanceAvatarShapeDescription(),
						timelineAppearance.avatarShape,
						avatarShapeOptions,
						(event) => appearanceSettings.updateAvatarShape(selectValue<AvatarShape>(event))
					)}
					{@render RangeRow(
						'Edit',
						m.settingsAppearanceFontSizeDiff(),
						`${globalAppearance.fontSizeDiff > 0 ? '+' : ''}${globalAppearance.fontSizeDiff}`,
						-2,
						4,
						1,
						globalAppearance.fontSizeDiff,
						(event) => appearanceSettings.updateFontScale(numberValue(event))
					)}
				</div>
			{:else if kind === 'frame'}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render SelectRow(
						'Palette',
						m.settingsAppearanceBottomBarStyle(),
						m.settingsAppearanceBottomBarStyleDescription(),
						globalAppearance.bottomBarStyle,
						bottomBarStyleOptions,
						(event) => appearanceSettings.updateBottomBarStyle(selectValue<BottomBarStyle>(event))
					)}
					{@render SelectRow(
						'Sliders',
						m.settingsAppearanceBottomBarBehavior(),
						m.settingsAppearanceBottomBarBehaviorDescription(),
						resolveBottomBarBehavior(globalAppearance.bottomBarStyle, globalAppearance.bottomBarBehavior),
						bottomBarBehaviors(globalAppearance.bottomBarStyle).map((value) => ({
							label: bottomBarBehaviorLabels[value](),
							value,
						})),
						(event) => appearanceSettings.updateBottomBarBehavior(selectValue<BottomBarBehavior>(event))
					)}
					{@render ToggleRow(
						'List',
						m.settingsAppearanceShowBottomBarLabels(),
						m.settingsAppearanceShowBottomBarLabelsDescription(),
						globalAppearance.showBottomBarLabels,
						(event) => appearanceSettings.updateShowBottomBarLabels(checked(event))
					)}
					{@render SelectRow(
						'TableList',
						m.kagariSettingsDeckButton(),
						m.kagariSettingsDeckButtonDescription(),
						globalAppearance.kagariDeckButton,
						deckButtonOptions,
						(event) => appearanceSettings.updateKagariDeckButton(selectValue<KagariDeckButton>(event))
					)}
				</div>
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'TableList',
						m.settingsAppearanceDeckMode(),
						m.settingsAppearanceDeckModeDescription(),
						globalAppearance.deckMode,
						(event) => appearanceSettings.updateDeckMode(checked(event))
					)}
					{@render ToggleRow(
						'TableList',
						m.settingsDeckColumnsOnNarrow(),
						m.settingsDeckColumnsOnNarrowDescription(),
						deckLayout.columnsOnNarrow,
						(event) => deckLayout.setColumnsOnNarrow(checked(event))
					)}
				</div>
			{:else if kind === 'timeline'}
				{@render PreviewBlock()}

				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render SelectRow(
						'TableList',
						m.settingsAppearanceTimelineDisplayMode(),
						m.settingsAppearanceTimelineDisplayModeDescription(),
						timelineAppearance.timelineDisplayMode,
						timelineDisplayOptions,
						(event) =>
							appearanceSettings.updateTimelineDisplayMode(selectValue<TimelineDisplayMode>(event))
					)}
					{@render ToggleRow(
						'News',
						m.settingsAppearanceFullWidthPost(),
						m.settingsAppearanceFullWidthPostDescription(),
						timelineAppearance.fullWidthPost,
						(event) => appearanceSettings.updateFullWidthPost(checked(event))
					)}
				</div>
				{#if appSettings}
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow(
							'Refresh',
							m.settingsHomeTimelineAutoRefreshInterval(),
							m.settingsHomeTimelineAutoRefreshIntervalDescription(),
							appSettings.homeTimelineAutoRefreshInterval === 'REALTIME'
								? 'FIVE_MINUTES'
								: appSettings.homeTimelineAutoRefreshInterval,
							autoRefreshOptions,
							(event) =>
								appearanceSettings.updateHomeTimelineAutoRefreshInterval(
									selectValue<TimelineAutoRefreshInterval>(event)
								)
						)}
						{@render ToggleRow(
							'ChevronDown',
							m.kagariSettingsTimelineNewestAtBottom(),
							m.kagariSettingsTimelineNewestAtBottomDescription(),
							appSettings.timelineNewestAtBottom,
							(event) => appearanceSettings.updateTimelineNewestAtBottom(checked(event))
						)}
						{@render ToggleRow(
							'Refresh',
							m.kagariSettingsRefreshHomeTimelineOnLaunch(),
							m.kagariSettingsRefreshHomeTimelineOnLaunchDescription(),
							appSettings.refreshHomeTimelineOnLaunch,
							(event) => appearanceSettings.updateRefreshHomeTimelineOnLaunch(checked(event))
						)}
						{@render ToggleRow(
							'Bookmark',
							m.kagariSettingsRememberHomeTimelinePosition(),
							m.kagariSettingsRememberHomeTimelinePositionDescription(),
							appSettings.rememberHomeTimelinePosition,
							(event) => appearanceSettings.updateRememberHomeTimelinePosition(checked(event))
						)}
					</div>
				{/if}
			{:else if kind === 'post'}
				{@render PreviewBlock()}

				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'News',
						m.settingsAppearanceAbsoluteTimestamp(),
						m.settingsAppearanceAbsoluteTimestampDescription(),
						timelineAppearance.absoluteTimestamp,
						(event) => appearanceSettings.updateAbsoluteTimestamp(checked(event))
					)}
					{@render ToggleRow(
						'World',
						m.settingsAppearanceShowPlatformLogo(),
						m.settingsAppearanceShowPlatformLogoDescription(),
						timelineAppearance.showPlatformLogo,
						(event) => appearanceSettings.updateShowPlatformLogo(checked(event))
					)}
					{@render SelectRow(
						'Verified',
						m.kagariSettingsVerifiedBadge(),
						m.kagariSettingsVerifiedBadgeDescription(),
						globalAppearance.kagariVerifiedBadge,
						verifiedBadgeOptions,
						(event) =>
							appearanceSettings.updateKagariVerifiedBadge(selectValue<KagariVerifiedBadge>(event))
					)}
					{@render ToggleRow(
						'Eye',
						m.kagariSettingsShowHiddenReplies(),
						m.kagariSettingsShowHiddenRepliesDescription(),
						globalAppearance.kagariShowHiddenReplies,
						(event) => appearanceSettings.updateKagariShowHiddenReplies(checked(event))
					)}
					{@render ToggleRow(
						'World',
						m.kagariSettingsShortenLinks(),
						m.kagariSettingsShortenLinksDescription(),
						globalAppearance.kagariShortenLinks,
						(event) => appearanceSettings.updateKagariShortenLinks(checked(event))
					)}
					{@render ToggleRow(
						'CircleExclamation',
						m.kagariSettingsWarnMismatchedLinks(),
						m.kagariSettingsWarnMismatchedLinksDescription(),
						globalAppearance.kagariWarnMismatchedLinks,
						(event) => appearanceSettings.updateKagariWarnMismatchedLinks(checked(event))
					)}
				</div>
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'World',
						m.settingsAppearanceShowLinkPreviews(),
						m.settingsAppearanceShowLinkPreviewsDescription(),
						timelineAppearance.showLinkPreview,
						(event) => appearanceSettings.updateShowLinkPreview(checked(event))
					)}
					{#if timelineAppearance.showLinkPreview}
						{@render ToggleRow(
							'List',
							m.settingsAppearanceCompatLinkPreviews(),
							m.settingsAppearanceCompatLinkPreviewsDescription(),
							timelineAppearance.compatLinkPreview,
							(event) => appearanceSettings.updateCompatLinkPreview(checked(event))
						)}
					{/if}
				</div>
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render SelectRow(
						'Reply',
						m.settingsAppearancePostActionStyle(),
						m.settingsAppearancePostActionStyleDescription(),
						timelineAppearance.postActionStyle,
						postActionOptions,
						(event) =>
							appearanceSettings.updatePostActionStyle(selectValue<PostActionStyle>(event))
					)}
					{#if timelineAppearance.postActionStyle !== 'Hidden'}
						{@render ToggleRow(
							'List',
							m.settingsAppearanceShowNumbers(),
							m.settingsAppearanceShowNumbersDescription(),
							timelineAppearance.showNumbers,
							(event) => appearanceSettings.updateShowNumbers(checked(event))
						)}
						{@render ToggleRow(
							'Sliders',
							m.settingsPostActionFixedWidth(),
							m.settingsPostActionFixedWidthDescription(),
							timelineAppearance.postActionFixedWidth,
							(event) => appearanceSettings.updatePostActionFixedWidth(checked(event))
						)}
					{/if}
				</div>

			{:else if kind === 'reactions'}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'FaceSmile',
						m.settingsAppearanceShowReactions(),
						m.settingsAppearanceShowReactionsDescription(),
						timelineAppearance.showEmojiReactions,
						(event) => appearanceSettings.updateShowEmojiReactions(checked(event))
					)}
					{#if timelineAppearance.showEmojiReactions}
						{@render SelectRow(
							'Misskey',
							m.kagariSettingsRemoteReactions(),
							m.kagariSettingsRemoteReactionsDescription(),
							globalAppearance.kagariRemoteReactionMode,
							remoteReactionOptions,
							(event) =>
								appearanceSettings.updateKagariRemoteReactionMode(
									selectValue<KagariRemoteReactionMode>(event)
								)
						)}
						{@render SelectRow(
							'TableList',
							m.kagariSettingsReactionLayout(),
							m.kagariSettingsReactionLayoutDescription(),
							globalAppearance.kagariReactionLayout,
							reactionLayoutOptions,
							(event) =>
								appearanceSettings.updateKagariReactionLayout(
									selectValue<KagariReactionLayout>(event)
								)
						)}
						{@render ToggleRow(
							'Misskey',
							m.kagariSettingsAvailableReactionsFirst(),
							m.kagariSettingsAvailableReactionsFirstDescription(),
							globalAppearance.kagariAvailableReactionsFirst,
							(event) => appearanceSettings.updateKagariAvailableReactionsFirst(checked(event))
						)}
					{/if}
				</div>
			{:else if kind === 'behavior'}
				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'World',
						m.settingsAppearanceInAppBrowser(),
						m.settingsAppearanceInAppBrowserDescription(),
						globalAppearance.inAppBrowser,
						(event) => appearanceSettings.updateInAppBrowser(checked(event))
					)}
					{@render ToggleRow(
						'Keyboard',
						m.kagariSettingsShortcuts(),
						m.kagariSettingsShortcutsDescription(),
						shortcutSettings.enabled,
						(event) => shortcutSettings.setEnabled(checked(event))
					)}
					<a class="list-row setting-row" href={appHref('/settings/shortcuts')}>
						{@render Icon('Keyboard')}
						{@render Copy(m.kagariShortcutBindingsTitle(), m.kagariShortcutBindingsDescription())}
						<FaIcon name="ChevronRight" size={12} />
					</a>
					<a class="list-row setting-row" href={appHref('/settings/link-defaults')}>
						{@render Icon('Share')}
						{@render Copy(m.kagariLinkOpenDefaultsTitle(), m.kagariLinkOpenDefaultsDescription())}
						<FaIcon name="ChevronRight" size={12} />
					</a>
				</div>
			{:else if kind === 'media'}
				{@render PreviewBlock()}

				<div class="list rounded-box border border-kagari-line bg-base-100">
					{@render ToggleRow(
						'Image',
						m.settingsAppearanceShowMedia(),
						m.settingsAppearanceShowMediaDescription(),
						timelineAppearance.showMedia,
						(event) => appearanceSettings.updateShowMedia(checked(event))
					)}
					{#if timelineAppearance.showMedia}
						{@render ToggleRow(
							'Comment',
							m.settingsAppearanceShowPostInMediaViewer(),
							m.settingsAppearanceShowPostInMediaViewerDescription(),
							globalAppearance.showPostInMediaViewer,
							(event) => appearanceSettings.updateShowPostInMediaViewer(checked(event))
						)}
						{@render ToggleRow(
							'Pixiv',
							m.settingsKagariPixivOpenPostOnMediaClick(),
							m.settingsKagariPixivOpenPostOnMediaClickDescription(),
							globalAppearance.kagariPixivOpenPostOnMediaClick,
							(event) => appearanceSettings.updateKagariPixivOpenPostOnMediaClick(checked(event))
						)}
						{@render ToggleRow(
							'PhotoFilm',
							m.settingsAppearanceExpandMedia(),
							m.settingsAppearanceExpandMediaDescription(),
							timelineAppearance.expandMediaSize,
							(event) => appearanceSettings.updateExpandMediaSize(checked(event))
						)}
						{@render ToggleRow(
							'CircleExclamation',
							m.settingsAppearanceShowCwImg(),
							m.settingsAppearanceShowCwImgDescription(),
							timelineAppearance.showSensitiveContent,
							(event) => appearanceSettings.updateShowSensitiveContent(checked(event))
						)}
						{@render ToggleRow(
							'Eye',
							m.settingsAppearanceExpandContentWarning(),
							m.settingsAppearanceExpandContentWarningDescription(),
							timelineAppearance.expandContentWarning,
							(event) => appearanceSettings.updateExpandContentWarning(checked(event))
						)}
						{@render SelectRow(
							'Video',
							m.settingsAppearanceVideoAutoplay(),
							m.settingsAppearanceVideoAutoplayDescription(),
							timelineAppearance.videoAutoplay,
							videoAutoplayOptions,
							(event) =>
								appearanceSettings.updateVideoAutoplay(selectValue<VideoAutoplay>(event))
						)}
					{/if}
				</div>
				{#if timelineAppearance.showMedia}
					<div class="list rounded-box border border-kagari-line bg-base-100">
						{@render SelectRow(
							'TableList',
							m.settingsAppearanceMediaLayout(),
							m.settingsAppearanceMediaLayoutDescription(),
							timelineAppearance.mediaLayout,
							mediaLayoutOptions,
							(event) =>
								appearanceSettings.updateMediaLayout(selectValue<TimelineMediaLayout>(event))
						)}
						{@render ToggleRow(
							'Image',
							m.settingsAppearanceLimitMediaGridToNine(),
							m.settingsAppearanceLimitMediaGridToNineDescription(),
							timelineAppearance.limitMediaGridToNine,
							(event) => appearanceSettings.updateLimitMediaGridToNine(checked(event))
						)}
						{#if timelineAppearance.expandMediaSize}
							{@render ToggleRow(
								'PhotoFilm',
								m.settingsAppearanceLimitSingleMediaHeight(),
								m.settingsAppearanceLimitSingleMediaHeightDescription(),
								timelineAppearance.limitSingleMediaHeight,
								(event) => appearanceSettings.updateLimitSingleMediaHeight(checked(event))
							)}
						{/if}
					</div>
				{/if}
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
		<span class="setting-description">{description}</span>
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
		.setting-row > :global(.toggle),
		.setting-row > :global(.range) {
			grid-column: 2;
			justify-self: start;
		}

		.setting-row > :global(.range) {
			width: 100%;
		}
	}
</style>
