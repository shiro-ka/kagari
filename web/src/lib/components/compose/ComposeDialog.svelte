<script lang="ts">
	import { parseMicroBlogKey } from '$lib/routeKeys';
	import { appHref, appUrl } from '$lib/routing';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import EmojiPicker from '$lib/components/emoji/EmojiPicker.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import PlatformIcon from '$lib/components/PlatformIcon.svelte';
	import UiTimelinePost from '$lib/components/UiTimeline/Post.svelte';
	import UserDisplay from '$lib/components/user/UserDisplay.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { useReactiveRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import { tick, untrack } from 'svelte';
	import {
		createComposePresenterController,
		type AccountType,
		type ComposeStatus,
		type MicroBlogKey,
		type UiEmoji,
		type UiMediaImage,
		type UiProfile,
		type UiTimelineV2,
		type UiTimelineV2PostVisibility,
	} from '@flare/web-presenters/compose.svelte';
	import type { UiTimelineV2Post } from '@flare/web-presenters/timeline.svelte';
	import type { UiProfile as TimelineUiProfile } from '@flare/web-presenters/timeline.svelte';

	type KagariThreadPost = {
		text: string;
		media: SelectedMedia[];
		contentWarningEnabled: boolean;
		spoilerText: string;
		language: string;
		dismissedLinkUrl: string | null;
		noLinkCard: boolean;
		overLimit: boolean;
	};

	type SelectedMedia = {
		file: File;
		previewUrl: string;
		altText: string;
	};

	type MediaCompressionLimit = {
		maxSize: number;
		maxWidth: number;
		maxHeight: number;
	};

	type KagariGateReply =
		| { type: 'anyone' }
		| { type: 'nobody' }
		| { type: 'some'; followers: boolean; following: boolean; mentioned: boolean; lists: string[] };

	type KagariGateSome = Extract<KagariGateReply, { type: 'some' }>;

	type KagariGate = {
		reply: KagariGateReply;
		allowQuote: boolean;
	};

	type KagariTokimekiPoll = {
		options: string[];
		durationMillis: number;
	};

	type KagariLinkCardPreview = {
		uri: string;
		title: string;
		domain: string;
		image: UiMediaImage | null;
	};

	type KagariMentionQuery = {
		text: string;
		start: number;
		end: number;
	};

	const kagariAdultLabels = ['sexual', 'nudity', 'porn'];
	const kagariGraphicLabel = 'graphic-media';
	const kagariHour = 60 * 60 * 1000;
	const kagariTokimekiDurations: { millis: number; label: () => string }[] = [
		{ millis: kagariHour, label: m.composeKagariTokimeki1Hour },
		{ millis: 6 * kagariHour, label: m.composeKagariTokimeki6Hours },
		{ millis: 12 * kagariHour, label: m.composeKagariTokimeki12Hours },
		{ millis: 24 * kagariHour, label: m.composeKagariTokimeki1Day },
		{ millis: 3 * 24 * kagariHour, label: m.composeKagariTokimeki3Days },
		{ millis: 7 * 24 * kagariHour, label: m.composeKagariTokimeki7Days },
	];
	const kagariTokimekiDefaultDuration = 24 * kagariHour;
	const kagariTokimekiMinOptions = 2;
	const kagariTokimekiMaxOptions = 4;

	let {
		onClose,
		routeUrl = null,
	}: {
		onClose?: () => void;
		routeUrl?: string | null;
	} = $props();

	const composeRouteUrl = $derived(routeUrl ? new URL(routeUrl, page.url.origin) : appUrl(page.url));
	const routeAccount = $derived(composeRouteUrl.searchParams.get('account'));
	const routeStatus = $derived(composeRouteUrl.searchParams.get('status'));
	const routeComposeType = $derived(composeRouteUrl.searchParams.get('type'));
	const routeRootId = $derived(composeRouteUrl.searchParams.get('rootId'));
	const routeDraft = $derived(composeRouteUrl.searchParams.get('draft'));
	const kagariRouteText = $derived(composeRouteUrl.searchParams.get('text'));
	const composeAccountType = $derived(routeAccount ? specificAccountType(parseMicroBlogKey(routeAccount)) : null);
	const composeStatus = $derived(parseComposeStatus(routeComposeType, routeStatus));
	const composePresenterKey = $derived(
		`compose:${routeAccount ?? ''}:${routeComposeType ?? ''}:${routeStatus ?? ''}:${routeRootId ?? ''}:${routeDraft ?? ''}`
	);
	const compose = useReactiveRetainedPresenter(
		() => composePresenterKey,
		() => createComposePresenterController(composeAccountType, composeStatus, routeDraft),
		{ ttlMs: 0 }
	);

	let text = $state('');
	let contentWarningEnabled = $state(false);
	let spoilerText = $state('');
	let selectedMedia = $state<SelectedMedia[]>([]);
	let pollEnabled = $state(false);
	let pollOptions = $state(['', '']);
	let pollSingleChoice = $state(true);
	let pollExpiredAfter = $state(5 * 60 * 1000);
	let selectedLanguage = $state(browserLanguageCode());
	let successHandled = $state(false);
	let showCloseConfirmDialog = $state(false);
	let draftSaveError = $state(false);
	let mediaPreparing = $state(false);
	let mediaError = $state<string | null>(null);
	let accountMenuAnchorElement = $state<HTMLElement | null>(null);
	let accountPopoverElement = $state<HTMLDivElement | null>(null);
	let accountPopoverLeft = $state(0);
	let accountPopoverTop = $state(0);
	let accountPopoverWidth = $state(288);
	let accountPopoverMaxHeight = $state(260);
	let mediaInputElement = $state<HTMLInputElement | null>(null);
	let textAreaElement = $state<HTMLTextAreaElement | null>(null);
	let emojiButtonElement = $state<HTMLButtonElement | null>(null);
	let emojiPopoverElement = $state<HTMLDivElement | null>(null);
	let emojiPopoverLeft = $state(0);
	let emojiPopoverTop = $state(0);
	let emojiPopoverWidth = $state(384);
	let emojiPopoverMaxHeight = $state(320);
	let textBackdropElement = $state<HTMLDivElement | null>(null);
	let languageButtonElement = $state<HTMLButtonElement | null>(null);
	let languagePopoverElement = $state<HTMLDivElement | null>(null);
	let languagePopoverLeft = $state(0);
	let languagePopoverTop = $state(0);
	let languagePopoverWidth = $state(240);
	let languagePopoverMaxHeight = $state(220);
	let kagariGate = $state<KagariGate>({ reply: { type: 'anyone' }, allowQuote: true });
	let kagariGateDialogOpen = $state(false);
	let kagariGateDraft = $state<KagariGateReply>({ type: 'anyone' });
	let kagariGateSaveDefault = $state(false);
	let kagariGateUserChanged = $state(false);
	const kagariAccountGate = $derived(kagariParseGate(compose.kagariDefaultGateJson));
	$effect(() => {
		const gate = kagariAccountGate;
		if (gate && !untrack(() => kagariGateUserChanged)) kagariGate = gate;
	});
	let kagariSelfLabels = $state<string[]>([]);
	let kagariSelfLabelDialogOpen = $state(false);
	let kagariTokimekiPoll = $state<KagariTokimekiPoll | null>(null);
	let kagariTokimekiDialogOpen = $state(false);
	let kagariTokimekiDraftOptions = $state<string[]>(['', '']);
	let kagariTokimekiDraftDuration = $state(kagariTokimekiDefaultDuration);
	let kagariDismissedLinkUrl = $state<string | null>(null);
	let kagariDraftNoLinkCardText = $state<string | null>(null);
	let kagariCursor = $state(0);
	let kagariCursorCollapsed = $state(true);
	let kagariThreadPosts = $state<KagariThreadPost[]>([]);
	let kagariLoadedDraftSnapshot = $state<string | null>(null);
	let kagariThreadActive = $state(0);

	const remainingLength = $derived(compose.remainingLength);
	const selectedProfiles = $derived(successProfiles(compose.selectedUsers));
	const otherProfiles = $derived(successProfiles(compose.otherUsers));
	const accountProfiles = $derived([...selectedProfiles, ...otherProfiles]);
	const sending = $derived(compose.directSendState.phase === 'Sending');
	const savingDraft = $derived(compose.kagariDraftSavePhase === 'Saving');
	const composeBusy = $derived(sending || mediaPreparing || savingDraft);
	const kagariTokimekiActive = $derived(compose.kagariTokimekiPollEnabled && kagariTokimekiPoll !== null);
	const kagariFirstHasMedia = $derived(
		kagariThreadActive === 0 ? selectedMedia.length > 0 : (kagariThreadPosts[0]?.media.length ?? 0) > 0
	);
	const kagariOthersHaveMedia = $derived(
		kagariThreadPosts.some((post, index) => index !== kagariThreadActive && post.media.length > 0)
	);
	const kagariTokimekiMediaConflict = $derived(kagariTokimekiActive && kagariFirstHasMedia);
	const kagariThreadMode = $derived(kagariThreadPosts.length > 1);
	const kagariThreadActiveHasContent = $derived(text.trim().length > 0 || selectedMedia.length > 0);
	const kagariThreadSendCount = $derived(
		kagariThreadMode
			? kagariThreadPosts.filter((post, index) =>
					index === kagariThreadActive ? kagariThreadActiveHasContent : kagariThreadHasContent(post)
				).length
			: 1
	);
	const kagariThreadOtherOverLimit = $derived(
		kagariThreadPosts.some((post, index) => index !== kagariThreadActive && post.overLimit)
	);
	const kagariThreadReady = $derived(
		selectedProfiles.length > 0 &&
			kagariThreadSendCount > 0 &&
			!(remainingLength !== null && remainingLength < 0) &&
			!kagariThreadOtherOverLimit
	);
	const kagariThreadCanAdd = $derived(compose.kagariThreadEnabled && !composeBusy);
	const canSubmit = $derived(
		(kagariThreadMode ? kagariThreadReady : compose.canSend) &&
			!composeBusy &&
			!kagariTokimekiMediaConflict &&
			!(compose.kagariDefaultGateLoading && !kagariGateUserChanged)
	);
	const kagariIsQuote = $derived(composeStatus?.type === 'Quote');
	const kagariFirstUrl = $derived(compose.kagariFirstLink ?? null);
	const kagariTextSegments = $derived(kagariSplitHighlights(text, compose.kagariLinkHighlights));
	const kagariLinkCardAttaches = $derived(
		selectedMedia.length === 0 &&
			!kagariIsQuote &&
			!kagariTokimekiActive &&
			kagariFirstUrl !== null &&
			kagariFirstUrl !== kagariDismissedLinkUrl
	);
	const kagariCardUrl = $derived(
		compose.kagariLinkCardEnabled && selectedMedia.length === 0 && !kagariIsQuote && !kagariTokimekiActive
			? kagariFirstUrl
			: null
	);
	const kagariLinkCardDismissed = $derived(kagariCardUrl !== null && kagariCardUrl === kagariDismissedLinkUrl);
	const kagariLinkCardRequestUrl = $derived(kagariCardUrl !== null && !kagariLinkCardDismissed ? kagariCardUrl : '');
	const kagariLinkCardPreview = $derived<KagariLinkCardPreview | null>(
		kagariLinkCardRequestUrl ? compose.kagariLinkCardPreview : null
	);
	const kagariSelfLabelsVisible = $derived(
		compose.kagariSelfLabelsEnabled && (selectedMedia.length > 0 || kagariOthersHaveMedia || kagariLinkCardAttaches)
	);
	const kagariMentionQuery = $derived(
		compose.kagariMentionSearchEnabled && kagariCursorCollapsed
			? kagariFindMentionQuery(text, kagariCursor)
			: null
	);
	const kagariMentionQueryText = $derived(kagariMentionQuery?.text ?? '');
	const kagariMentionCandidates = $derived<UiProfile[]>(
		kagariMentionQuery ? compose.kagariMentionCandidates : []
	);
	const visiblePollOptions = $derived(pollOptions);
	const currentVisibility = $derived(compose.visibility);
	const maxMediaCount = $derived(compose.mediaMaxCount > 0 ? compose.mediaMaxCount : 4);
	const selectedMediaLimit = $derived<MediaCompressionLimit>({
		maxSize: Number(compose.mediaCompressionMaxSizeBytes),
		maxWidth: compose.mediaCompressionMaxWidth,
		maxHeight: compose.mediaCompressionMaxHeight,
	});
	const pollAllowed = $derived(compose.pollMaxOptions !== null);
	const canPoll = $derived(pollAllowed && selectedMedia.length === 0);
	const canAddMedia = $derived(
		compose.mediaEnabled && selectedMedia.length < maxMediaCount && !pollEnabled
	);
	const maxPollOptions = $derived(compose.pollMaxOptions ?? 4);
	const hasTextContent = $derived(
		text.trim().length > 0 ||
			spoilerText.trim().length > 0 ||
			selectedMedia.length > 0 ||
			pollEnabled ||
			kagariTokimekiPoll !== null
	);
	const kagariHasAnyContent = $derived(
		hasTextContent ||
			kagariThreadPosts.some((post, index) => index !== kagariThreadActive && kagariThreadHasContent(post))
	);
	const allVisibilities = $derived(compose.allVisibilities);
	const emojiEnabled = $derived(compose.emojis.length > 0);
	const postReference = $derived(referencePost(compose.referencePost));

	$effect(() => {
		compose.setText(text);
		compose.setSpoilerText(contentWarningEnabled ? spoilerText.trim() || null : null);
		compose.setMediaMimeTypesJson(JSON.stringify(selectedMedia.map((item) => item.file.type)));
	});

	$effect(() => {
		const initial = kagariRouteText;
		if (!initial) return;
		untrack(() => {
			if (text.length > 0) return;
			text = initial;
			void tick().then(() => {
				textAreaElement?.focus();
				textAreaElement?.setSelectionRange(initial.length, initial.length);
			});
		});
	});

	$effect(() => {
		if (compose.languageCodes.length > 0 && !compose.languageCodes.includes(selectedLanguage)) {
			selectedLanguage = compose.languageCodes[0];
		}
	});

	$effect(() => {
		const json = compose.kagariLoadedDraftJson;
		if (!json) return;
		untrack(() => {
			applyLoadedDraft(json);
			compose.consumeLoadedDraft();
		});
		void tick().then(() => {
			kagariLoadedDraftSnapshot = kagariComposeSnapshot();
		});
	});

	$effect(() => {
		const pending = kagariDraftNoLinkCardText;
		if (pending === null) return;
		if (text !== pending) {
			kagariDraftNoLinkCardText = null;
			return;
		}
		const url = kagariFirstUrl;
		if (!url) return;
		kagariDismissedLinkUrl = url;
		kagariDraftNoLinkCardText = null;
	});

	$effect(() => {
		const phase = compose.kagariDraftSavePhase;
		if (phase === 'Saved') {
			untrack(() => {
				compose.kagariClearDraftSavePhase();
				showCloseConfirmDialog = false;
				clearMedia();
				navigateAway();
			});
		} else if (phase === 'Failed') {
			untrack(() => {
				compose.kagariClearDraftSavePhase();
				draftSaveError = true;
			});
		}
	});

	$effect(() => {
		if (compose.directSendState.phase !== 'Success' || successHandled) return;
		successHandled = true;
		text = '';
		contentWarningEnabled = false;
		spoilerText = '';
		clearMedia();
		pollEnabled = false;
		pollOptions = ['', ''];
		pollSingleChoice = true;
		pollExpiredAfter = 5 * 60 * 1000;
		kagariGate = kagariDefaultGate();
		kagariGateUserChanged = false;
		kagariSelfLabels = [];
		kagariTokimekiPoll = null;
		kagariDismissedLinkUrl = null;
		navigateAway();
	});

	$effect(() => {
		const query = kagariMentionQueryText;
		untrack(() => compose.kagariSearchMention(''));
		if (!query) return;
		const timer = setTimeout(() => {
			untrack(() => compose.kagariSearchMention(query));
		}, 250);
		return () => clearTimeout(timer);
	});

	$effect(() => {
		const url = kagariLinkCardRequestUrl;
		untrack(() => compose.kagariLoadLinkCard(''));
		if (!url) return;
		const timer = setTimeout(() => {
			untrack(() => compose.kagariLoadLinkCard(url));
		}, 700);
		return () => clearTimeout(timer);
	});

	function successProfiles(
		state: typeof compose.selectedUsers | typeof compose.otherUsers
	): UiProfile[] {
		if (state.type !== 'Success') return [];
		return state.data.flatMap((item) => (item.type === 'Success' ? [item.data] : []));
	}

	function displayName(profile: UiProfile): string {
		return profile.name.innerText || profile.handle.display || profile.handle.raw;
	}

	function handleText(profile: UiProfile): string {
		return profile.handle.display || profile.handle.raw;
	}

	function initials(profile: UiProfile): string {
		return Array.from(displayName(profile).trim() || handleText(profile).trim() || '?')
			.slice(0, 2)
			.join('')
			.toUpperCase();
	}

	function profileKey(profile: UiProfile): string {
		return `${profile.key.id}:${profile.key.host}`;
	}

	function isProfileSelected(profile: UiProfile): boolean {
		const key = profileKey(profile);
		return selectedProfiles.some((selectedProfile) => profileKey(selectedProfile) === key);
	}

	async function toggleAccountPopover(event: MouseEvent): Promise<void> {
		if (!accountPopoverElement) return;
		if (accountPopoverElement.matches(':popover-open')) {
			accountPopoverElement.hidePopover();
			return;
		}

		accountMenuAnchorElement = event.currentTarget as HTMLElement;
		const anchorRect = accountMenuAnchorElement.getBoundingClientRect();
		const width = Math.min(288, window.innerWidth - 16);
		const estimatedHeight = Math.min(
			260,
			accountProfiles.length * 48 + 16,
			window.innerHeight - 16
		);
		const left = Math.min(Math.max(8, anchorRect.left), window.innerWidth - width - 8);
		const top = Math.min(anchorRect.bottom + 8, window.innerHeight - estimatedHeight - 8);

		accountPopoverWidth = width;
		accountPopoverMaxHeight = estimatedHeight;
		accountPopoverLeft = left;
		accountPopoverTop = Math.max(8, top);
		await tick();
		accountPopoverElement.showPopover();
	}

	function selectAccount(key: MicroBlogKey): void {
		compose.selectAccount(key);
	}

	function setVisibility(value: UiTimelineV2PostVisibility): void {
		compose.setVisibility(value);
	}

	function specificAccountType(accountKey: MicroBlogKey): AccountType {
		return { type: 'Specific', accountKey };
	}

	function parseComposeStatus(type: string | null, status: string | null): ComposeStatus | null {
		if (!type || !status) return null;
		const statusKey = parseMicroBlogKey(status);
		switch (type) {
			case 'quote':
				return { type: 'Quote', statusKey };
			case 'reply':
				return { type: 'Reply', statusKey };
			default:
				return null;
		}
	}

	function referencePost(value: UiTimelineV2 | null): UiTimelineV2Post | null {
		return value?.type === 'Post' ? (value as unknown as UiTimelineV2Post) : null;
	}

	async function selectEmoji(emoji: UiEmoji): Promise<void> {
		if (composeBusy) return;
		const insertion = emoji.insertText;
		const start = textAreaElement?.selectionStart ?? text.length;
		const end = textAreaElement?.selectionEnd ?? start;
		text = `${text.slice(0, start)}${insertion}${text.slice(end)}`;
		await tick();
		textAreaElement?.focus();
		const cursor = start + insertion.length;
		textAreaElement?.setSelectionRange(cursor, cursor);
	}

	async function toggleEmojiPopover(): Promise<void> {
		if (!emojiButtonElement || !emojiPopoverElement || composeBusy) return;
		if (emojiPopoverElement.matches(':popover-open')) {
			emojiPopoverElement.hidePopover();
			return;
		}

		const buttonRect = emojiButtonElement.getBoundingClientRect();
		const width = Math.min(384, window.innerWidth - 16);
		const estimatedHeight = Math.min(320, window.innerHeight - 16);
		const left = Math.min(Math.max(8, buttonRect.left), window.innerWidth - width - 8);
		const hasRoomAbove = buttonRect.top >= estimatedHeight + 12;
		const top = hasRoomAbove
			? buttonRect.top - estimatedHeight - 8
			: Math.min(buttonRect.bottom + 8, window.innerHeight - estimatedHeight - 8);

		emojiPopoverWidth = width;
		emojiPopoverMaxHeight = estimatedHeight;
		emojiPopoverLeft = left;
		emojiPopoverTop = Math.max(8, top);
		await tick();
		emojiPopoverElement.showPopover();
	}

	function addPollOption(): void {
		if (pollOptions.length >= maxPollOptions) return;
		pollOptions = [...pollOptions, ''];
	}

	function removePollOption(index: number): void {
		if (pollOptions.length <= 2) return;
		pollOptions = pollOptions.filter((_, itemIndex) => itemIndex !== index);
	}

	function updatePollOption(index: number, value: string): void {
		pollOptions = pollOptions.map((item, itemIndex) => (itemIndex === index ? value : item));
	}

	function togglePoll(): void {
		if (!canPoll || composeBusy) return;
		pollEnabled = !pollEnabled;
		if (!pollEnabled) {
			pollOptions = ['', ''];
			pollSingleChoice = true;
			pollExpiredAfter = 5 * 60 * 1000;
		}
	}

	function toggleContentWarning(): void {
		contentWarningEnabled = !contentWarningEnabled;
		if (!contentWarningEnabled) {
			spoilerText = '';
		}
	}

	function kagariParseGate(json: string | null): KagariGate | null {
		if (!json) return null;
		try {
			return JSON.parse(json) as KagariGate;
		} catch {
			return null;
		}
	}

	function kagariDefaultGate(): KagariGate {
		return kagariAccountGate ?? { reply: { type: 'anyone' }, allowQuote: true };
	}

	function kagariGateSomeIsEmpty(reply: KagariGateSome): boolean {
		return !reply.followers && !reply.following && !reply.mentioned && reply.lists.length === 0;
	}

	function kagariGateRestricted(reply: KagariGateReply): boolean {
		return reply.type === 'nobody' || (reply.type === 'some' && !kagariGateSomeIsEmpty(reply));
	}

	function kagariGateSummary(reply: KagariGateReply): string {
		if (reply.type === 'nobody') return m.composeKagariGateNobody();
		if (reply.type === 'anyone' || kagariGateSomeIsEmpty(reply)) return m.composeKagariGateAnyone();
		const parts: string[] = [];
		if (reply.followers) parts.push(m.composeKagariGateSummaryFollowers());
		if (reply.following) parts.push(m.composeKagariGateSummaryFollowing());
		if (reply.mentioned) parts.push(m.composeKagariGateSummaryMentioned());
		return parts.join(m.composeKagariGateSummarySeparator());
	}

	function kagariGateIcon(reply: KagariGateReply): string {
		if (reply.type === 'nobody') return 'Lock';
		if (reply.type === 'some' && !kagariGateSomeIsEmpty(reply)) return 'Follow';
		return 'World';
	}

	function kagariGateDraftSome(): KagariGateSome {
		return kagariGateDraft.type === 'some'
			? kagariGateDraft
			: { type: 'some', followers: false, following: false, mentioned: false, lists: [] };
	}

	function updateKagariGateDraft(change: Partial<Omit<KagariGateSome, 'type'>>): void {
		const next: KagariGateSome = { ...kagariGateDraftSome(), ...change };
		kagariGateDraft = kagariGateSomeIsEmpty(next) ? { type: 'anyone' } : next;
	}

	function openKagariGateDialog(): void {
		if (composeBusy) return;
		const reply = kagariGate.reply;
		kagariGateDraft = reply.type === 'some' ? { ...reply, lists: [...reply.lists] } : { type: reply.type };
		kagariGateSaveDefault = false;
		kagariGateDialogOpen = true;
	}

	function saveKagariGate(): void {
		kagariGate = { ...kagariGate, reply: kagariGateDraft };
		kagariGateUserChanged = true;
		kagariGateDialogOpen = false;
		if (kagariGateSaveDefault) compose.kagariSaveDefaultGate(JSON.stringify(kagariGate));
	}

	function toggleKagariQuote(): void {
		kagariGate = { ...kagariGate, allowQuote: !kagariGate.allowQuote };
		kagariGateUserChanged = true;
	}

	function kagariSelfLabelName(label: string): string {
		switch (label) {
			case 'sexual':
				return m.composeKagariCwSexual();
			case 'nudity':
				return m.composeKagariCwNudity();
			case 'porn':
				return m.composeKagariCwPorn();
			default:
				return m.composeKagariCwGraphic();
		}
	}

	function kagariSelfLabelShortName(label: string): string {
		switch (label) {
			case 'porn':
				return m.composeKagariCwPornShort();
			case kagariGraphicLabel:
				return m.composeKagariCwGraphicShort();
			default:
				return kagariSelfLabelName(label);
		}
	}

	function kagariSelfLabelDescription(label: string): string {
		switch (label) {
			case 'sexual':
				return m.composeKagariCwSexualDescription();
			case 'nudity':
				return m.composeKagariCwNudityDescription();
			case 'porn':
				return m.composeKagariCwPornDescription();
			default:
				return m.composeKagariCwGraphicDescription();
		}
	}

	function kagariSelfLabelSummary(labels: string[]): string {
		if (labels.length === 0) return m.composeKagariCwNone();
		const order = [...kagariAdultLabels, kagariGraphicLabel];
		return [...labels]
			.sort((a, b) => order.indexOf(a) - order.indexOf(b))
			.map(kagariSelfLabelShortName)
			.join(m.composeKagariGateSummarySeparator());
	}

	function selectKagariAdultLabel(label: string): void {
		const others = kagariSelfLabels.filter((item) => !kagariAdultLabels.includes(item));
		kagariSelfLabels = kagariSelfLabels.includes(label) ? others : [...others, label];
	}

	function toggleKagariGraphicLabel(): void {
		kagariSelfLabels = kagariSelfLabels.includes(kagariGraphicLabel)
			? kagariSelfLabels.filter((item) => item !== kagariGraphicLabel)
			: [...kagariSelfLabels, kagariGraphicLabel];
	}

	function kagariTokimekiDurationLabel(millis: number): string {
		return (
			kagariTokimekiDurations.find((item) => item.millis === millis) ??
			kagariTokimekiDurations.find((item) => item.millis === kagariTokimekiDefaultDuration)!
		).label();
	}

	function openKagariTokimekiDialog(): void {
		if (composeBusy) return;
		const options = [...(kagariTokimekiPoll?.options ?? [])];
		while (options.length < kagariTokimekiMinOptions) options.push('');
		kagariTokimekiDraftOptions = options;
		kagariTokimekiDraftDuration = kagariTokimekiPoll?.durationMillis ?? kagariTokimekiDefaultDuration;
		kagariTokimekiDialogOpen = true;
	}

	function kagariTokimekiTrimmedOptions(): string[] {
		return kagariTokimekiDraftOptions.map((item) => item.trim()).filter(Boolean);
	}

	function updateKagariTokimekiOption(index: number, value: string): void {
		kagariTokimekiDraftOptions = kagariTokimekiDraftOptions.map((item, itemIndex) =>
			itemIndex === index ? value : item
		);
	}

	function removeKagariTokimekiOption(index: number): void {
		kagariTokimekiDraftOptions = kagariTokimekiDraftOptions.filter((_, itemIndex) => itemIndex !== index);
	}

	function addKagariTokimekiOption(): void {
		if (kagariTokimekiDraftOptions.length >= kagariTokimekiMaxOptions) return;
		kagariTokimekiDraftOptions = [...kagariTokimekiDraftOptions, ''];
	}

	function saveKagariTokimekiPoll(): void {
		const options = kagariTokimekiTrimmedOptions();
		if (options.length < kagariTokimekiMinOptions) return;
		kagariTokimekiPoll = { options, durationMillis: kagariTokimekiDraftDuration };
		kagariTokimekiDialogOpen = false;
	}

	function kagariSplitHighlights(
		value: string,
		bounds: readonly number[]
	): { text: string; highlighted: boolean }[] {
		const segments: { text: string; highlighted: boolean }[] = [];
		let index = 0;
		for (let i = 0; i + 1 < bounds.length; i += 2) {
			const start = bounds[i];
			const end = bounds[i + 1];
			if (start < index || end <= start || end > value.length) continue;
			if (start > index) segments.push({ text: value.slice(index, start), highlighted: false });
			segments.push({ text: value.slice(start, end), highlighted: true });
			index = end;
		}
		segments.push({ text: value.slice(index) + ' ', highlighted: false });
		return segments;
	}

	function syncKagariBackdrop(): void {
		if (!textAreaElement || !textBackdropElement) return;
		textBackdropElement.scrollTop = textAreaElement.scrollTop;
	}

	function dismissKagariLinkCard(): void {
		kagariDismissedLinkUrl = kagariCardUrl;
	}

	function kagariFindMentionQuery(value: string, cursor: number): KagariMentionQuery | null {
		if (cursor > value.length) return null;
		let index = cursor - 1;
		while (index >= 0 && /[A-Za-z0-9._-]/.test(value[index])) {
			index -= 1;
		}
		if (index < 0 || value[index] !== '@') return null;
		if (index > 0 && !/\s/.test(value[index - 1])) return null;
		const query = value.slice(index + 1, cursor);
		if (!query) return null;
		return { text: query, start: index, end: cursor };
	}

	function updateKagariCursor(): void {
		if (!textAreaElement) return;
		kagariCursor = textAreaElement.selectionStart;
		kagariCursorCollapsed = textAreaElement.selectionStart === textAreaElement.selectionEnd;
	}

	async function selectKagariMention(profile: UiProfile): Promise<void> {
		if (composeBusy) return;
		const query = kagariFindMentionQuery(text, textAreaElement?.selectionStart ?? kagariCursor);
		if (!query) return;
		const inserted = `@${profile.handle.raw.replace(/^@/, '')} `;
		text = `${text.slice(0, query.start)}${inserted}${text.slice(query.end)}`;
		untrack(() => compose.kagariSearchMention(''));
		await tick();
		const cursor = query.start + inserted.length;
		textAreaElement?.focus();
		textAreaElement?.setSelectionRange(cursor, cursor);
		updateKagariCursor();
	}

	function kagariOptionsJson(noLinkCard: boolean = kagariLinkCardDismissed, thread: unknown[] = []): string {
		return JSON.stringify({
			thread,
			interactionGate: compose.kagariInteractionGateEnabled ? kagariGate : null,
			selfLabels: kagariSelfLabelsVisible ? kagariSelfLabels : [],
			noLinkCard,
			tokimekiPoll:
				kagariTokimekiActive && kagariTokimekiPoll
					? {
							options: kagariTokimekiPoll.options,
							durationMillis: kagariTokimekiPoll.durationMillis,
							label: m.composeKagariTokimekiTitle(),
						}
					: null,
		});
	}

	function openMediaPicker(): void {
		if (!canAddMedia || composeBusy) return;
		mediaInputElement?.click();
	}

	function addMedia(files: FileList | File[] | null): void {
		if (!files || !canAddMedia || composeBusy) return;
		mediaError = null;
		const remainingSlots = Math.max(0, maxMediaCount - selectedMedia.length);
		const nextMedia = Array.from(files)
			.filter((file) => file.type.startsWith('image/'))
			.slice(0, remainingSlots)
			.map((file) => ({
				file,
				previewUrl: URL.createObjectURL(file),
				altText: '',
			}));
		selectedMedia = [...selectedMedia, ...nextMedia];
		if (mediaInputElement) {
			mediaInputElement.value = '';
		}
	}

	function imageFiles(transfer: DataTransfer | null): File[] {
		return Array.from(transfer?.files ?? []).filter((file) => file.type.startsWith('image/'));
	}

	function pasteMedia(event: ClipboardEvent): void {
		const files = imageFiles(event.clipboardData);
		if (files.length === 0) return;
		event.preventDefault();
		addMedia(files);
	}

	function allowMediaDrop(event: DragEvent): void {
		if (!event.dataTransfer?.types.includes('Files') || !canAddMedia || composeBusy) return;
		event.preventDefault();
		event.dataTransfer.dropEffect = 'copy';
	}

	function dropMedia(event: DragEvent): void {
		const files = imageFiles(event.dataTransfer);
		if (files.length === 0) return;
		event.preventDefault();
		addMedia(files);
	}

	function removeMedia(index: number): void {
		const item = selectedMedia[index];
		if (item) {
			URL.revokeObjectURL(item.previewUrl);
		}
		selectedMedia = selectedMedia.filter((_, itemIndex) => itemIndex !== index);
	}

	function clearMedia(): void {
		for (const item of selectedMedia) {
			URL.revokeObjectURL(item.previewUrl);
		}
		selectedMedia = [];
	}

	function updateMediaAltText(index: number, value: string): void {
		selectedMedia = selectedMedia.map((item, itemIndex) =>
			itemIndex === index ? { ...item, altText: value } : item
		);
	}

	function kagariThreadHasContent(post: KagariThreadPost): boolean {
		return post.text.trim().length > 0 || post.media.length > 0;
	}

	function kagariThreadCapture(): KagariThreadPost {
		return {
			text,
			media: selectedMedia,
			contentWarningEnabled,
			spoilerText,
			language: selectedLanguage,
			dismissedLinkUrl: kagariDismissedLinkUrl,
			noLinkCard: kagariLinkCardDismissed,
			overLimit: remainingLength !== null && remainingLength < 0,
		};
	}

	function kagariThreadEmpty(): KagariThreadPost {
		return {
			text: '',
			media: [],
			contentWarningEnabled: false,
			spoilerText: '',
			language: selectedLanguage,
			dismissedLinkUrl: null,
			noLinkCard: false,
			overLimit: false,
		};
	}

	function kagariThreadLoad(post: KagariThreadPost): void {
		text = post.text;
		selectedMedia = post.media;
		contentWarningEnabled = post.contentWarningEnabled;
		spoilerText = post.spoilerText;
		selectedLanguage = post.language;
		kagariDismissedLinkUrl = post.dismissedLinkUrl;
		kagariDraftNoLinkCardText = post.noLinkCard && post.dismissedLinkUrl === null ? post.text : null;
	}

	async function kagariThreadFocus(): Promise<void> {
		await tick();
		textAreaElement?.focus({ preventScroll: true });
		textAreaElement?.closest('.kagari-thread-post')?.scrollIntoView({ block: 'nearest' });
	}

	function addKagariThreadPost(): void {
		if (!kagariThreadCanAdd) return;
		const posts = kagariThreadPosts.length > 0 ? [...kagariThreadPosts] : [kagariThreadEmpty()];
		posts[kagariThreadActive] = kagariThreadCapture();
		posts.splice(kagariThreadActive + 1, 0, kagariThreadEmpty());
		kagariThreadPosts = posts;
		kagariThreadActive += 1;
		kagariThreadLoad(posts[kagariThreadActive]);
		void kagariThreadFocus();
	}

	function selectKagariThreadPost(index: number): void {
		if (composeBusy || index === kagariThreadActive) return;
		const posts = [...kagariThreadPosts];
		posts[kagariThreadActive] = kagariThreadCapture();
		kagariThreadPosts = posts;
		kagariThreadActive = index;
		kagariThreadLoad(posts[index]);
		void kagariThreadFocus();
	}

	function removeKagariThreadPost(index: number): void {
		if (composeBusy || index === 0 || index >= kagariThreadPosts.length) return;
		const posts = [...kagariThreadPosts];
		if (index === kagariThreadActive) {
			selectedMedia.forEach((item) => URL.revokeObjectURL(item.previewUrl));
			posts.splice(index, 1);
			kagariThreadActive = index - 1;
			kagariThreadLoad(posts[kagariThreadActive]);
		} else {
			posts[kagariThreadActive] = kagariThreadCapture();
			posts[index].media.forEach((item) => URL.revokeObjectURL(item.previewUrl));
			posts.splice(index, 1);
			if (index < kagariThreadActive) kagariThreadActive -= 1;
		}
		kagariThreadPosts = posts.length > 1 ? posts : [];
		if (posts.length <= 1) kagariThreadActive = 0;
		void kagariThreadFocus();
	}

	async function kagariThreadMediaPayload(post: KagariThreadPost): Promise<string> {
		return JSON.stringify(await Promise.all(post.media.map((item) => mediaPayload(item, selectedMediaLimit))));
	}

	function kagariThreadSendable(): KagariThreadPost[] {
		const posts = [...kagariThreadPosts];
		posts[kagariThreadActive] = kagariThreadCapture();
		kagariThreadPosts = posts;
		return posts.filter(kagariThreadHasContent);
	}

	async function kagariThreadArgs(
		first: KagariThreadPost,
		rest: KagariThreadPost[]
	): Promise<Parameters<typeof compose.sendDirect>> {
		const thread = await Promise.all(
			rest.map(async (post) => ({
				content: post.text,
				language: post.language,
				sensitive: false,
				spoilerText: post.contentWarningEnabled ? post.spoilerText.trim() || null : null,
				noLinkCard: post.noLinkCard,
				medias: JSON.parse(await kagariThreadMediaPayload(post)),
			}))
		);
		return [
			first.text,
			[],
			currentVisibility,
			first.language,
			false,
			first.contentWarningEnabled ? first.spoilerText.trim() || null : null,
			false,
			pollEnabled ? visiblePollOptions.map((item) => item.trim()).filter(Boolean).join('\n') : '',
			pollExpiredAfter,
			!pollSingleChoice,
			await kagariThreadMediaPayload(first),
			kagariOptionsJson(first.noLinkCard, thread),
		];
	}

	async function submitKagariThread(): Promise<void> {
		const sendable = kagariThreadSendable();
		const [first, ...rest] = sendable;
		if (!first) return;
		successHandled = false;
		mediaError = null;
		mediaPreparing = sendable.some((post) => post.media.length > 0);
		compose.clearDirectSendState();
		try {
			compose.sendDirect(...(await kagariThreadArgs(first, rest)));
		} catch (error) {
			mediaError = error instanceof Error ? error.message : m.composeUnableToPrepareMedia();
		} finally {
			mediaPreparing = false;
		}
	}

	function kagariComposeSnapshot(): string {
		const media = (items: SelectedMedia[]) => items.map((item) => [item.previewUrl, item.altText]);
		return JSON.stringify([
			text,
			contentWarningEnabled,
			spoilerText,
			selectedLanguage,
			pollEnabled,
			pollOptions,
			pollSingleChoice,
			pollExpiredAfter,
			media(selectedMedia),
			kagariGate,
			kagariSelfLabels,
			kagariTokimekiPoll,
			kagariThreadActive,
			kagariThreadPosts.map((post, index) =>
				index === kagariThreadActive
					? null
					: [post.text, media(post.media), post.contentWarningEnabled, post.spoilerText, post.language, post.noLinkCard]
			)
		]);
	}

	function closeDialog(): void {
		if (kagariHasAnyContent && kagariComposeSnapshot() !== kagariLoadedDraftSnapshot) {
			showCloseConfirmDialog = true;
			return;
		}
		navigateAway();
	}

	function discardAndClose(): void {
		showCloseConfirmDialog = false;
		kagariThreadPosts.forEach((post, index) => {
			if (index !== kagariThreadActive) post.media.forEach((item) => URL.revokeObjectURL(item.previewUrl));
		});
		clearMedia();
		navigateAway();
	}

	function navigateAway(): void {
		if (onClose) {
			onClose();
			return;
		}
		void goto(appHref('/'));
	}

	type LoadedDraft = {
		content: string;
		language: string | null;
		spoilerText: string | null;
		pollOptions: string[];
		pollExpiredAfter: number | null;
		pollMultiple: boolean;
		medias: LoadedDraftMedia[];
		kagariOptions: {
			interactionGate?: Partial<KagariGate> | null;
			selfLabels?: string[];
			noLinkCard?: boolean;
			tokimekiPoll?: { options: string[]; durationMillis: number } | null;
			thread?: LoadedDraftThreadItem[];
		};
	};

	type LoadedDraftMedia = { name: string | null; mimeType: string | null; bytesBase64: string; altText: string | null };

	type LoadedDraftThreadItem = {
		content: string;
		language: string | null;
		spoilerText: string | null;
		noLinkCard: boolean;
		medias: LoadedDraftMedia[];
	};

	function loadedDraftMedia(items: LoadedDraftMedia[]): SelectedMedia[] {
		return items.map((item) => {
			const type = item.mimeType ?? 'image/jpeg';
			const file = new File([base64ToBytes(item.bytesBase64)], item.name ?? 'image.jpg', { type });
			return { file, previewUrl: URL.createObjectURL(file), altText: item.altText ?? '' };
		});
	}

	function applyLoadedDraft(json: string): void {
		let draft: LoadedDraft;
		try {
			draft = JSON.parse(json) as LoadedDraft;
		} catch {
			return;
		}
		text = draft.content;
		contentWarningEnabled = draft.spoilerText !== null && draft.spoilerText.length > 0;
		spoilerText = draft.spoilerText ?? '';
		if (draft.language) selectedLanguage = draft.language;
		pollEnabled = draft.pollOptions.length > 0;
		pollOptions = draft.pollOptions.length > 0 ? [...draft.pollOptions] : ['', ''];
		pollSingleChoice = !draft.pollMultiple;
		if (draft.pollExpiredAfter !== null) pollExpiredAfter = draft.pollExpiredAfter;
		kagariThreadPosts.forEach((post, index) => {
			if (index !== kagariThreadActive) post.media.forEach((item) => URL.revokeObjectURL(item.previewUrl));
		});
		clearMedia();
		selectedMedia = loadedDraftMedia(draft.medias);
		const gate = draft.kagariOptions.interactionGate;
		kagariGate = gate ? { ...kagariDefaultGate(), ...gate } : kagariDefaultGate();
		kagariGateUserChanged = gate != null;
		kagariSelfLabels = draft.kagariOptions.selfLabels ?? [];
		kagariDismissedLinkUrl = null;
		kagariDraftNoLinkCardText = draft.kagariOptions.noLinkCard ? draft.content : null;
		const tokimeki = draft.kagariOptions.tokimekiPoll;
		kagariTokimekiPoll = tokimeki ? { options: tokimeki.options, durationMillis: tokimeki.durationMillis } : null;
		const thread = draft.kagariOptions.thread ?? [];
		kagariThreadActive = 0;
		kagariThreadPosts =
			thread.length > 0
				? [
						{ ...kagariThreadCapture(), noLinkCard: draft.kagariOptions.noLinkCard ?? false },
						...thread.map((item) => ({
							text: item.content,
							media: loadedDraftMedia(item.medias),
							contentWarningEnabled: item.spoilerText !== null && item.spoilerText.length > 0,
							spoilerText: item.spoilerText ?? '',
							language: item.language ?? selectedLanguage,
							dismissedLinkUrl: null,
							noLinkCard: item.noLinkCard,
							overLimit: false,
						})),
					]
				: [];
	}

	function base64ToBytes(value: string): Uint8Array<ArrayBuffer> {
		const binary = atob(value);
		const bytes = new Uint8Array(binary.length);
		for (let index = 0; index < binary.length; index += 1) {
			bytes[index] = binary.charCodeAt(index);
		}
		return bytes;
	}

	async function saveKagariThreadDraft(): Promise<void> {
		const sendable = kagariThreadSendable();
		const [first, ...rest] = sendable;
		if (!first) return;
		draftSaveError = false;
		mediaError = null;
		mediaPreparing = sendable.some((post) => post.media.length > 0);
		try {
			compose.kagariSaveDraftDirect(...(await kagariThreadArgs(first, rest)));
		} catch (error) {
			mediaError = error instanceof Error ? error.message : m.composeUnableToPrepareMedia();
		} finally {
			mediaPreparing = false;
		}
	}

	async function saveDraft(): Promise<void> {
		if (composeBusy || !kagariHasAnyContent) return;
		if (kagariThreadMode) {
			await saveKagariThreadDraft();
			return;
		}
		draftSaveError = false;
		mediaError = null;
		mediaPreparing = selectedMedia.length > 0;
		try {
			const mediaItemsJson = JSON.stringify(
				await Promise.all(selectedMedia.map((item) => mediaPayload(item, selectedMediaLimit)))
			);
			compose.kagariSaveDraftDirect(
				text,
				[],
				currentVisibility,
				selectedLanguage,
				false,
				contentWarningEnabled ? spoilerText.trim() || null : null,
				false,
				pollEnabled ? visiblePollOptions.map((item) => item.trim()).filter(Boolean).join('\n') : '',
				pollExpiredAfter,
				!pollSingleChoice,
				mediaItemsJson,
				kagariOptionsJson()
			);
		} catch (error) {
			mediaError = error instanceof Error ? error.message : m.composeUnableToPrepareMedia();
		} finally {
			mediaPreparing = false;
		}
	}

	async function submit(): Promise<void> {
		if (!canSubmit) return;
		if (kagariThreadMode) {
			await submitKagariThread();
			return;
		}
		successHandled = false;
		mediaError = null;
		mediaPreparing = selectedMedia.length > 0;
		compose.clearDirectSendState();
		try {
			const mediaItemsJson = JSON.stringify(
				await Promise.all(selectedMedia.map((item) => mediaPayload(item, selectedMediaLimit)))
			);
			compose.sendDirect(
				text,
				[],
				currentVisibility,
				selectedLanguage,
				false,
				contentWarningEnabled ? spoilerText.trim() || null : null,
				false,
				pollEnabled ? visiblePollOptions.map((item) => item.trim()).filter(Boolean).join('\n') : '',
				pollExpiredAfter,
				!pollSingleChoice,
				mediaItemsJson,
				kagariOptionsJson()
			);
		} catch (error) {
			mediaError = error instanceof Error ? error.message : m.composeUnableToPrepareMedia();
		} finally {
			mediaPreparing = false;
		}
	}

	async function mediaPayload(item: SelectedMedia, limit: MediaCompressionLimit): Promise<{
		name: string;
		mimeType: string;
		type: 'Image';
		bytesBase64: string;
		altText: string | null;
	}> {
		const blob = await compressImage(item.file, limit);
		return {
			name: jpegName(item.file.name),
			mimeType: blob.type || 'image/jpeg',
			type: 'Image',
			bytesBase64: await blobToBase64(blob),
			altText: item.altText.trim() || null,
		};
	}

	async function compressImage(file: File, limit: MediaCompressionLimit): Promise<Blob> {
		const image = await createImageBitmap(file);
		try {
			let canvas = drawImageToCanvas(image, limit);
			for (let attempt = 0; attempt < 5; attempt += 1) {
				const compressed = await compressCanvas(canvas, limit.maxSize);
				if (compressed.size <= limit.maxSize) {
					return compressed;
				}

				const nextWidth = Math.round(canvas.width * 0.8);
				const nextHeight = Math.round(canvas.height * 0.8);
				if (nextWidth < 50 || nextHeight < 50) {
					return compressed;
				}
				canvas = resizeCanvas(canvas, nextWidth, nextHeight);
			}
			return canvasToBlob(canvas, 0.05);
		} finally {
			image.close();
		}
	}

	function drawImageToCanvas(image: ImageBitmap, limit: MediaCompressionLimit): HTMLCanvasElement {
		const scale = Math.min(1, limit.maxWidth / image.width, limit.maxHeight / image.height);
		const width = Math.max(1, Math.round(image.width * scale));
		const height = Math.max(1, Math.round(image.height * scale));
		const canvas = createCanvas(width, height);
		canvas.getContext('2d')?.drawImage(image, 0, 0, width, height);
		return canvas;
	}

	function resizeCanvas(source: HTMLCanvasElement, width: number, height: number): HTMLCanvasElement {
		const canvas = createCanvas(width, height);
		canvas.getContext('2d')?.drawImage(source, 0, 0, width, height);
		return canvas;
	}

	function createCanvas(width: number, height: number): HTMLCanvasElement {
		const canvas = document.createElement('canvas');
		canvas.width = width;
		canvas.height = height;
		return canvas;
	}

	async function compressCanvas(canvas: HTMLCanvasElement, maxSize: number): Promise<Blob> {
		let minQuality = 0;
		let maxQuality = 100;
		let bestBlob: Blob | null = null;
		let smallestBlob: Blob | null = null;

		while (minQuality <= maxQuality) {
			const quality = Math.floor((minQuality + maxQuality) / 2);
			const blob = await canvasToBlob(canvas, quality / 100);
			if (!smallestBlob || blob.size < smallestBlob.size) {
				smallestBlob = blob;
			}

			if (blob.size <= maxSize) {
				bestBlob = blob;
				minQuality = quality + 1;
			} else {
				maxQuality = quality - 1;
			}
		}

		return bestBlob ?? smallestBlob ?? canvasToBlob(canvas, 0.05);
	}

	function canvasToBlob(canvas: HTMLCanvasElement, quality: number): Promise<Blob> {
		return new Promise((resolve, reject) => {
			canvas.toBlob(
				(blob) => {
					if (blob) {
						resolve(blob);
					} else {
						reject(new Error(m.composeUnableToCompressMedia()));
					}
				},
				'image/jpeg',
				quality
			);
		});
	}

	function blobToBase64(blob: Blob): Promise<string> {
		return new Promise((resolve, reject) => {
			const reader = new FileReader();
			reader.onload = () => {
				const result = typeof reader.result === 'string' ? reader.result : '';
				resolve(result.includes(',') ? result.slice(result.indexOf(',') + 1) : result);
			};
			reader.onerror = () => reject(reader.error ?? new Error(m.composeUnableToReadMedia()));
			reader.readAsDataURL(blob);
		});
	}

	function jpegName(name: string): string {
		const baseName = name.replace(/\.[^/.]+$/, '');
		return `${baseName || 'image'}.jpg`;
	}

	function visibilityTitle(item: UiTimelineV2PostVisibility): string {
		switch (item) {
			case 'Public':
			case 'Channel':
				return m.composeVisibilityPublic();
			case 'Home':
				return m.composeVisibilityHome();
			case 'Followers':
				return m.composeVisibilityFollowers();
			case 'Specified':
				return m.composeVisibilitySpecified();
			case 'Friends':
				return m.composeVisibilityFriends();
			case 'SelfOnly':
				return m.composeVisibilitySelf();
		}
	}

	function visibilityDescription(item: UiTimelineV2PostVisibility): string {
		switch (item) {
			case 'Public':
			case 'Channel':
				return m.composeVisibilityPublicDescription();
			case 'Home':
				return m.composeVisibilityHomeDescription();
			case 'Followers':
				return m.composeVisibilityFollowersDescription();
			case 'Specified':
				return m.composeVisibilitySpecifiedDescription();
			case 'Friends':
				return m.composeVisibilityFriendsDescription();
			case 'SelfOnly':
				return m.composeVisibilitySelfDescription();
		}
	}

	function visibilityIcon(item: UiTimelineV2PostVisibility): string {
		switch (item) {
			case 'Public':
			case 'Channel':
				return 'World';
			case 'Home':
				return 'Home';
			case 'Followers':
				return 'Lock';
			case 'Specified':
				return 'Mention';
			case 'Friends':
				return 'Heart';
			case 'SelfOnly':
				return 'Lock';
		}
	}

	function browserLanguageCode(): string {
		const language = typeof navigator === 'undefined' ? '' : navigator.language;
		return (language || 'en').split('-')[0].toLowerCase();
	}

	function languageName(code: string): string {
		return new Intl.DisplayNames([navigator.language || 'en'], { type: 'language' }).of(code) ?? code;
	}

	async function toggleLanguagePopover(): Promise<void> {
		if (!languageButtonElement || !languagePopoverElement) return;
		if (languagePopoverElement.matches(':popover-open')) {
			languagePopoverElement.hidePopover();
			return;
		}

		const buttonRect = languageButtonElement.getBoundingClientRect();
		const width = Math.min(172, window.innerWidth - 16);
		const estimatedHeight = Math.min(220, compose.languageCodes.length * 36 + 16, window.innerHeight - 16);
		const left = Math.min(Math.max(8, buttonRect.right - width), window.innerWidth - width - 8);
		const hasRoomAbove = buttonRect.top >= estimatedHeight + 12;
		const top = hasRoomAbove
			? buttonRect.top - estimatedHeight - 8
			: Math.min(buttonRect.bottom + 8, window.innerHeight - estimatedHeight - 8);

		languagePopoverWidth = width;
		languagePopoverMaxHeight = estimatedHeight;
		languagePopoverLeft = left;
		languagePopoverTop = Math.max(8, top);
		await tick();
		languagePopoverElement.showPopover();
	}

	function selectLanguage(code: string): void {
		selectedLanguage = code;
		languagePopoverElement?.hidePopover();
	}
</script>

{#snippet kagariThreadAvatar()}
	<span class="kagari-thread-avatar" aria-hidden="true">
		{#if selectedProfiles[0]?.avatar?.url}
			<img src={selectedProfiles[0].avatar.url} alt="" />
		{:else if selectedProfiles[0]}
			<span>{initials(selectedProfiles[0])}</span>
		{/if}
	</span>
{/snippet}

{#snippet kagariThreadPreview(post: KagariThreadPost, index: number)}
	<div class:kagari-thread-over={post.overLimit} class="kagari-thread-post kagari-thread-preview">
		{@render kagariThreadAvatar()}
		<button class="kagari-thread-preview-body" type="button" disabled={composeBusy} onclick={() => selectKagariThreadPost(index)}>
			{#if post.contentWarningEnabled && post.spoilerText.trim()}
				<span class="kagari-thread-preview-cw">{post.spoilerText}</span>
			{/if}
			<span class:kagari-thread-preview-empty={!post.text.trim()} class="kagari-thread-preview-text">
				{post.text.trim() ? post.text : index > 0 ? m.composeKagariThreadNextHint() : m.composeHint()}
			</span>
			{#if post.media.length > 0}
				<span class="kagari-thread-preview-media">
					{#each post.media as item (item.previewUrl)}
						<img src={item.previewUrl} alt={item.altText} />
					{/each}
				</span>
			{/if}
		</button>
		{#if post.overLimit}
			<span class="kagari-thread-over-icon" aria-hidden="true"><FaIcon name="CircleExclamation" size={14} /></span>
		{/if}
		{#if index > 0}
			<button
				class="btn btn-ghost btn-square btn-xs kagari-thread-remove"
				type="button"
				disabled={composeBusy}
				aria-label={m.composeKagariThreadRemove()}
				title={m.composeKagariThreadRemove()}
				onclick={() => removeKagariThreadPost(index)}
			>
				<FaIcon name="Close" size={12} />
			</button>
		{/if}
	</div>
{/snippet}

<div class="modal modal-open compose-modal" role="presentation">
	<div class="modal-box compose-dialog" role="presentation" ondragover={allowMediaDrop} ondrop={dropMedia}>
		<div class="compose-app-bar">
			<button class="btn btn-ghost btn-square btn-sm" type="button" disabled={composeBusy} aria-label={m.close()} onclick={closeDialog}>
				<FaIcon name="Close" size={16} />
			</button>
			{#if accountProfiles.length > 0}
				<div class="title-account-selector">
					{#if selectedProfiles.length > 0}
						<button class="account-avatar-list" type="button" disabled={composeBusy} aria-label={m.composeSelectAccounts()} onclick={toggleAccountPopover}>
							{#each selectedProfiles as profile (profileKey(profile))}
								<span class="account-avatar-button">
									<span class="account-avatar">
										{#if profile.avatar?.url}
											<img src={profile.avatar?.url} alt="" />
										{:else}
											<span>{initials(profile)}</span>
										{/if}
									</span>
									<span class="platform-badge bg-base-100 text-base-content">
										<PlatformIcon icon={profile.platformIcon} size={10} />
									</span>
								</span>
							{/each}
						</button>
					{/if}
					{#if otherProfiles.length > 0}
						<button
							class="btn btn-ghost btn-square btn-sm account-plus-button"
							type="button"
							disabled={composeBusy}
							aria-label={m.composeAddAccount()}
							onclick={toggleAccountPopover}
						>
							<FaIcon name="Plus" size={13} />
						</button>
					{/if}
				</div>
			{/if}
		</div>

		{#if compose.directSendState.phase === 'Error'}
			<div class="alert alert-error">
				<FaIcon name="CircleExclamation" size={16} />
				<span>{compose.directSendState.errorMessage ?? m.composeUnableToPublish()}</span>
			</div>
		{:else if mediaError}
			<div class="alert alert-error">
				<FaIcon name="CircleExclamation" size={16} />
				<span>{mediaError}</span>
			</div>
		{/if}

		<div class:kagari-thread-mode={kagariThreadMode} class="compose-scroll">
		{#if kagariThreadMode}
			{#each kagariThreadPosts as post, index (index)}
				{#if index < kagariThreadActive}
					{@render kagariThreadPreview(post, index)}
				{/if}
			{/each}
		{/if}
		<div class="kagari-thread-post kagari-thread-active">
		{#if kagariThreadMode}
			{@render kagariThreadAvatar()}
			{#if kagariThreadActive > 0}
				<button
					class="btn btn-ghost btn-square btn-xs kagari-thread-remove"
					type="button"
					disabled={composeBusy}
					aria-label={m.composeKagariThreadRemove()}
					title={m.composeKagariThreadRemove()}
					onclick={() => removeKagariThreadPost(kagariThreadActive)}
				>
					<FaIcon name="Close" size={12} />
				</button>
			{/if}
		{/if}
		{#if compose.contentWarningEnabled && contentWarningEnabled}
			<input
				class="input compose-inline-input"
				bind:value={spoilerText}
				disabled={composeBusy}
				autocapitalize="sentences"
				inputmode="text"
				placeholder={m.composeContentWarningHint()}
			/>
			<div class="compose-divider"></div>
		{/if}

		<div class="compose-text-field">
			<div bind:this={textBackdropElement} class="textarea compose-textarea compose-text-backdrop" aria-hidden="true">{#each kagariTextSegments as segment, index (index)}{#if segment.highlighted}<span class="compose-text-link">{segment.text}</span>{:else}{segment.text}{/if}{/each}</div>
			<textarea
				bind:this={textAreaElement}
				class="textarea compose-textarea compose-text-input"
				bind:value={text}
				disabled={composeBusy}
				autocapitalize="sentences"
				inputmode="text"
				placeholder={kagariThreadActive > 0 ? m.composeKagariThreadNextHint() : m.composeHint()}
				oninput={updateKagariCursor}
				onkeyup={updateKagariCursor}
				onclick={updateKagariCursor}
				onselect={updateKagariCursor}
				onscroll={syncKagariBackdrop}
				onpaste={pasteMedia}
			></textarea>
		</div>

		{#if kagariMentionCandidates.length > 0}
			<ul class="kagari-mention-list">
				{#each kagariMentionCandidates as profile (profileKey(profile))}
					<li>
						<button
							class="kagari-mention-item"
							type="button"
							disabled={composeBusy}
							onmousedown={(event) => event.preventDefault()}
							onclick={() => selectKagariMention(profile)}
						>
							<span class="account-avatar">
								{#if profile.avatar?.url}
									<img src={profile.avatar.url} alt="" />
								{:else}
									<span>{initials(profile)}</span>
								{/if}
							</span>
							<span class="kagari-mention-text">
								<strong>{displayName(profile)}</strong>
								<small>{handleText(profile)}</small>
							</span>
						</button>
					</li>
				{/each}
			</ul>
		{/if}

		{#if kagariLinkCardPreview}
			<div class="kagari-link-card">
				{#if kagariLinkCardPreview.image?.url}
					<img class="kagari-link-card-image" src={kagariLinkCardPreview.image.url} alt={kagariLinkCardPreview.title} />
				{/if}
				<div class="kagari-link-card-body">
					<strong>{kagariLinkCardPreview.title}</strong>
					{#if kagariLinkCardPreview.domain}
						<small>{kagariLinkCardPreview.domain}</small>
					{/if}
				</div>
				<button
					class="btn btn-ghost btn-square btn-xs kagari-link-card-remove"
					type="button"
					disabled={composeBusy}
					aria-label={m.composeKagariRemoveLinkCard()}
					title={m.composeKagariRemoveLinkCard()}
					onclick={dismissKagariLinkCard}
				>
					<FaIcon name="Close" size={12} />
				</button>
			</div>
		{/if}

		{#if kagariTokimekiActive && kagariTokimekiPoll && kagariThreadActive === 0}
			<div class="kagari-tokimeki-preview">
				<div class="kagari-tokimeki-box">
					<div class="kagari-tokimeki-header">
						<strong>{m.composeKagariTokimekiPoll()}</strong>
						<button class="btn btn-ghost btn-sm" type="button" disabled={composeBusy} onclick={openKagariTokimekiDialog}>
							{m.composeKagariTokimekiEdit()}
						</button>
						<button
							class="btn btn-ghost btn-square btn-sm"
							type="button"
							disabled={composeBusy}
							aria-label={m.composeKagariTokimekiRemovePoll()}
							onclick={() => (kagariTokimekiPoll = null)}
						>
							<FaIcon name="Close" size={13} />
						</button>
					</div>
					{#each kagariTokimekiPoll.options as option, index (index)}
						<span class="kagari-tokimeki-option">{option}</span>
					{/each}
					<small>
						{m.composeKagariTokimekiDurationValue({
							duration: kagariTokimekiDurationLabel(kagariTokimekiPoll.durationMillis),
						})}
					</small>
				</div>
				{#if kagariTokimekiMediaConflict}
					<small class="kagari-tokimeki-conflict">{m.composeKagariTokimekiMediaConflict()}</small>
				{/if}
			</div>
		{/if}

		{#if postReference && kagariThreadActive === 0}
			<div class="compose-reference-post">
				<UiTimelinePost
					post={postReference}
					isQuote={true}
					forceHideActions={true}
					showParents={false}
					showMedia={false}
				/>
			</div>
		{/if}

		{#if selectedMedia.length > 0}
			<div class="media-preview-list">
				{#each selectedMedia as item, index}
					<div class="media-preview-item">
						<img src={item.previewUrl} alt="" />
						<button
							class="btn btn-ghost btn-square btn-xs media-remove-button"
							type="button"
							disabled={composeBusy}
							aria-label={m.composeRemoveMedia()}
							onclick={() => removeMedia(index)}
						>
							<FaIcon name="Close" size={12} />
						</button>
						<input
							class="input input-sm media-alt-input"
							value={item.altText}
							disabled={composeBusy}
							autocapitalize="sentences"
							inputmode="text"
							placeholder={m.composeAltText()}
							oninput={(event) => updateMediaAltText(index, event.currentTarget.value)}
						/>
					</div>
				{/each}
			</div>
		{/if}

		{#if pollEnabled && kagariThreadActive === 0}
			<div class="poll-box">
				<div class="poll-header">
					<div class="join">
						<button
							class:btn-primary={pollSingleChoice}
							class="btn btn-sm join-item"
							type="button"
							disabled={composeBusy}
							onclick={() => (pollSingleChoice = true)}
						>
							{m.composePollSingleChoice()}
						</button>
						<button
							class:btn-primary={!pollSingleChoice}
							class="btn btn-sm join-item"
							type="button"
							disabled={composeBusy}
							onclick={() => (pollSingleChoice = false)}
						>
							{m.composePollMultipleChoice()}
						</button>
					</div>
					<button
						class="btn btn-ghost btn-square btn-sm"
						type="button"
						disabled={composeBusy || pollOptions.length >= maxPollOptions}
						aria-label={m.composeAddPollOption()}
						onclick={addPollOption}
					>
						<FaIcon name="Plus" size={13} />
					</button>
				</div>
				{#each visiblePollOptions as option, index}
					<div class="join w-full">
						<input
							class="input input-bordered join-item min-w-0 flex-1"
							value={option}
							disabled={composeBusy}
							autocapitalize="sentences"
							inputmode="text"
							placeholder={m.composePollOptionHint({ option: index + 1 })}
							oninput={(event) => updatePollOption(index, event.currentTarget.value)}
						/>
						<button
							class="btn join-item"
							type="button"
							disabled={composeBusy || pollOptions.length <= 2}
							aria-label={m.composeRemovePollOption()}
							onclick={() => removePollOption(index)}
						>
							<FaIcon name="Close" size={13} />
						</button>
					</div>
				{/each}
				<div class="poll-actions">
					<select class="select select-bordered select-sm" bind:value={pollExpiredAfter} disabled={composeBusy}>
						<option value={5 * 60 * 1000}>{m.composePollExpiration5Minutes()}</option>
						<option value={30 * 60 * 1000}>{m.composePollExpiration30Minutes()}</option>
						<option value={60 * 60 * 1000}>{m.composePollExpiration1Hour()}</option>
						<option value={6 * 60 * 60 * 1000}>{m.composePollExpiration6Hours()}</option>
						<option value={12 * 60 * 60 * 1000}>{m.composePollExpiration12Hours()}</option>
						<option value={24 * 60 * 60 * 1000}>{m.composePollExpiration1Day()}</option>
						<option value={3 * 24 * 60 * 60 * 1000}>{m.composePollExpiration3Days()}</option>
						<option value={7 * 24 * 60 * 60 * 1000}>{m.composePollExpiration7Days()}</option>
					</select>
				</div>
			</div>
		{/if}

		</div>
		{#if kagariThreadMode}
			{#each kagariThreadPosts as post, index (index)}
				{#if index > kagariThreadActive}
					{@render kagariThreadPreview(post, index)}
				{/if}
			{/each}
		{/if}
		</div>

		{#if kagariSelfLabelsVisible || compose.kagariInteractionGateEnabled}
			<div class="kagari-option-rows">
				{#if kagariSelfLabelsVisible}
					<button
						class="kagari-option-row"
						type="button"
						disabled={composeBusy}
						onclick={() => (kagariSelfLabelDialogOpen = true)}
					>
						<FaIcon name="Eye" size={14} />
						<span>{m.composeKagariCwTitle()}</span>
						<span class:kagari-option-active={kagariSelfLabels.length > 0} class="kagari-option-value">
							{kagariSelfLabelSummary(kagariSelfLabels)}
						</span>
					</button>
				{/if}
				{#if compose.kagariInteractionGateEnabled}
					<button
						class:kagari-option-active={kagariGateRestricted(kagariGate.reply)}
						class="kagari-option-row"
						type="button"
						disabled={composeBusy}
						aria-label={m.composeKagariGateReplyTitle()}
						onclick={openKagariGateDialog}
					>
						{#key kagariGateIcon(kagariGate.reply)}
							<FaIcon name={kagariGateIcon(kagariGate.reply)} size={14} />
						{/key}
						<span>
							{#if compose.kagariDefaultGateLoading && !kagariGateUserChanged}
								{m.composeKagariGateDefaultLoading()}
							{:else if compose.kagariDefaultGateFailed && !kagariGateUserChanged}
								{m.composeKagariGateDefaultLoadFailed({ summary: kagariGateSummary(kagariGate.reply) })}
							{:else if compose.kagariDefaultGateSaveFailed}
								{m.composeKagariGateDefaultSaveFailed({ summary: kagariGateSummary(kagariGate.reply) })}
							{:else}
								{m.composeKagariGateReplyLabel({ summary: kagariGateSummary(kagariGate.reply) })}
							{/if}
						</span>
					</button>
				{/if}
			</div>
		{/if}

		{#if sending}
			<progress
				class="progress progress-primary"
				value={compose.directSendState.current}
				max={Math.max(compose.directSendState.max, 1)}
			></progress>
		{/if}

		<div class="compose-toolbar">
			<input
				bind:this={mediaInputElement}
				class="media-file-input"
				type="file"
				accept="image/*"
				multiple
				disabled={composeBusy}
				onchange={(event) => addMedia(event.currentTarget.files)}
			/>
			{#if compose.mediaEnabled}
				<button
					class="btn btn-ghost btn-square btn-sm"
					type="button"
					disabled={composeBusy || !canAddMedia}
					aria-label={m.composeAddMedia()}
					onclick={openMediaPicker}
				>
					<FaIcon name="Image" size={16} />
				</button>
			{/if}
			{#if compose.kagariInteractionGateEnabled}
				<button
					class:kagari-quote-off={!kagariGate.allowQuote}
					class="btn btn-ghost btn-square btn-sm kagari-quote-button"
					type="button"
					disabled={composeBusy}
					aria-pressed={!kagariGate.allowQuote}
					aria-label={kagariGate.allowQuote ? m.composeKagariGateQuoteAllowed() : m.composeKagariGateQuoteDisabled()}
					title={kagariGate.allowQuote ? m.composeKagariGateQuoteAllowed() : m.composeKagariGateQuoteDisabled()}
					onclick={toggleKagariQuote}
				>
					<FaIcon name="Quote" size={16} />
				</button>
			{/if}
			{#if compose.kagariTokimekiPollEnabled}
				<button
					class:btn-active={kagariTokimekiPoll !== null}
					class="btn btn-ghost btn-square btn-sm"
					type="button"
					disabled={composeBusy || kagariThreadActive !== 0}
					aria-label={m.composeKagariTokimekiAddPoll()}
					title={m.composeKagariTokimekiAddPoll()}
					onclick={openKagariTokimekiDialog}
				>
					<FaIcon name="Poll" size={16} />
				</button>
			{/if}
			{#if pollAllowed}
				<button
					class:btn-active={pollEnabled}
					class="btn btn-ghost btn-square btn-sm"
					type="button"
					disabled={composeBusy || !canPoll || kagariThreadActive !== 0}
					aria-label={m.composePoll()}
					onclick={togglePoll}
				>
					<FaIcon name="Poll" size={16} />
				</button>
			{/if}
			{#if currentVisibility !== null && allVisibilities.length > 0}
				<div class="dropdown dropdown-top">
					<button class="btn btn-ghost btn-square btn-sm" type="button" disabled={composeBusy} tabindex="0" aria-label={m.composeVisibility()}>
						{#key currentVisibility}
							<FaIcon name={visibilityIcon(currentVisibility)} size={16} />
						{/key}
					</button>
					<ul class="menu dropdown-content z-30 mb-2 w-72 rounded-box bg-base-100 p-2 shadow">
						{#each allVisibilities as item}
							<li>
								<button type="button" disabled={composeBusy} onclick={() => setVisibility(item)}>
									<FaIcon name={visibilityIcon(item)} size={16} />
									<span>
										<strong>{visibilityTitle(item)}</strong>
										<small>{visibilityDescription(item)}</small>
									</span>
									<span class="visibility-menu-check" aria-hidden="true">
										{#if currentVisibility === item}
											<FaIcon name="Check" size={14} />
										{/if}
									</span>
								</button>
							</li>
						{/each}
					</ul>
				</div>
			{/if}
			{#if compose.contentWarningEnabled}
				<button
					class:btn-active={contentWarningEnabled}
					class="btn btn-ghost btn-square btn-sm"
					type="button"
					disabled={composeBusy}
					aria-label={m.composeContentWarningHint()}
					onclick={toggleContentWarning}
				>
					<FaIcon name="CircleExclamation" size={16} />
				</button>
			{/if}
			{#if emojiEnabled}
				<button
					bind:this={emojiButtonElement}
					class="btn btn-ghost btn-square btn-sm"
					type="button"
					disabled={composeBusy}
					aria-label={m.composeEmoji()}
					onclick={toggleEmojiPopover}
				>
					<FaIcon name="FaceSmile" size={16} />
				</button>
			{/if}
			{#if compose.languageCodes.length > 0}
				<button
					bind:this={languageButtonElement}
					class="btn btn-ghost btn-sm language-button"
					type="button"
					disabled={composeBusy}
					aria-label={m.composeLanguage()}
					onclick={toggleLanguagePopover}
				>
					{languageName(selectedLanguage)}
				</button>
			{/if}
			{#if compose.kagariThreadEnabled}
				<button
					class="btn btn-ghost btn-square btn-sm kagari-thread-add"
					type="button"
					disabled={!kagariThreadCanAdd}
					aria-label={m.composeKagariThreadAdd()}
					title={m.composeKagariThreadAdd()}
					onclick={addKagariThreadPost}
				>
					<FaIcon name="Plus" size={16} />
				</button>
			{/if}
			<span class="toolbar-spacer"></span>
			{#if draftSaveError}
				<span class="draft-save-error">{m.composeDraftSaveFailed()}</span>
			{/if}
			<button
				class="btn btn-ghost btn-square btn-sm"
				type="button"
				disabled={composeBusy || !kagariHasAnyContent}
				aria-label={m.composeSaveDraftAction()}
				title={m.composeSaveDraftAction()}
				onclick={saveDraft}
			>
				{#if savingDraft}
					<span class="loading loading-spinner loading-xs"></span>
				{:else}
					<FaIcon name="FloppyDisk" size={15} />
				{/if}
			</button>
			{#if remainingLength !== null}
				<span class:over-limit={remainingLength < 0} class="counter">{remainingLength}</span>
			{/if}
			<button
				class:btn-square={kagariThreadSendCount < 2}
				class="btn btn-primary btn-sm kagari-send-button"
				type="button"
				disabled={!canSubmit}
				aria-label={m.draftBoxSend()}
				onclick={submit}
			>
				{#if sending || mediaPreparing}
					<span class="loading loading-spinner loading-xs"></span>
				{:else}
					<FaIcon name="Send" size={15} />
				{/if}
				{#if kagariThreadSendCount > 1}
					<span>{m.composeKagariThreadCount({ count: String(kagariThreadSendCount) })}</span>
				{/if}
			</button>
		</div>
	</div>
	<button class="modal-backdrop" type="button" disabled={composeBusy} aria-label={m.composeClose()} onclick={closeDialog}></button>
</div>

{#if accountProfiles.length > 0}
	<div
		bind:this={accountPopoverElement}
		class="account-popover rounded-box bg-base-100 p-0 shadow"
		popover="auto"
		style={`left: ${accountPopoverLeft}px; top: ${accountPopoverTop}px; width: ${accountPopoverWidth}px; max-height: ${accountPopoverMaxHeight}px;`}
	>
		<ul class="menu account-menu p-0">
			{#each accountProfiles as profile (profileKey(profile))}
				{@const selected = isProfileSelected(profile)}
				<li>
					<button type="button" disabled={composeBusy} onclick={() => selectAccount(profile.key)}>
						<span class="account-menu-user">
							<UserDisplay
								user={profile as unknown as TimelineUiProfile}
								variant="account"
								clickable={false}
							/>
						</span>
						<span class:checked={selected} class="account-menu-checkbox" aria-hidden="true">
							{#if selected}
								<FaIcon name="Check" size={11} />
							{/if}
						</span>
					</button>
				</li>
			{/each}
		</ul>
	</div>
{/if}

{#if emojiEnabled}
	<div
		bind:this={emojiPopoverElement}
		class="emoji-picker rounded-box bg-base-100 p-2 shadow"
		popover="auto"
		style={`left: ${emojiPopoverLeft}px; top: ${emojiPopoverTop}px; width: ${emojiPopoverWidth}px; max-height: ${emojiPopoverMaxHeight}px;`}
	>
			<EmojiPicker
				accountType={compose.emojiAccountType}
				emojis={compose.emojis}
				disabled={composeBusy}
				onSelect={selectEmoji}
			/>
	</div>
{/if}

{#if showCloseConfirmDialog}
	<dialog class="modal" open>
		<div class="modal-box discard-dialog">
			<h3>{m.composeDiscardConfirmTitle()}</h3>
			<p>{m.composeDiscardConfirmMessage()}</p>
			{#if draftSaveError}
				<p class="draft-save-error">{m.composeDraftSaveFailed()}</p>
			{/if}
			<div class="modal-action">
				<button
					class="btn btn-ghost btn-sm"
					type="button"
					disabled={composeBusy}
					onclick={() => (showCloseConfirmDialog = false)}
				>
					{m.actionCancel()}
				</button>
				<button
					class="btn btn-error btn-sm"
					type="button"
					disabled={composeBusy}
					onclick={discardAndClose}
				>
					{m.composeCloseDiscard()}
				</button>
				{#if !kagariThreadMode}
					<button
						class="btn btn-primary btn-sm"
						type="button"
						disabled={composeBusy}
						onclick={saveDraft}
					>
						{#if savingDraft}
							<span class="loading loading-spinner loading-xs"></span>
						{/if}
						{m.composeSaveDraft()}
					</button>
				{/if}
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			disabled={composeBusy}
			aria-label={m.composeCancelDiscard()}
			onclick={() => (showCloseConfirmDialog = false)}
		></button>
	</dialog>
{/if}

{#if kagariGateDialogOpen}
	{@const some = kagariGateDraftSome()}
	<dialog class="modal" open>
		<div class="modal-box kagari-dialog">
			<h3>{m.composeKagariGateReplyTitle()}</h3>
			<div class="join">
				<button
					class:btn-primary={kagariGateDraft.type === 'anyone'}
					class="btn btn-sm join-item"
					type="button"
					onclick={() => (kagariGateDraft = { type: 'anyone' })}
				>
					{m.composeKagariGateAnyone()}
				</button>
				<button
					class:btn-primary={kagariGateDraft.type === 'nobody'}
					class="btn btn-sm join-item"
					type="button"
					onclick={() => (kagariGateDraft = { type: 'nobody' })}
				>
					{m.composeKagariGateNobody()}
				</button>
			</div>
			<label class="kagari-check-row">
				<input
					class="checkbox checkbox-sm"
					type="checkbox"
					checked={some.followers}
					onchange={(event) => updateKagariGateDraft({ followers: event.currentTarget.checked })}
				/>
				<span>{m.composeKagariGateFollowers()}</span>
			</label>
			<label class="kagari-check-row">
				<input
					class="checkbox checkbox-sm"
					type="checkbox"
					checked={some.following}
					onchange={(event) => updateKagariGateDraft({ following: event.currentTarget.checked })}
				/>
				<span>{m.composeKagariGateFollowing()}</span>
			</label>
			<label class="kagari-check-row">
				<input
					class="checkbox checkbox-sm"
					type="checkbox"
					checked={some.mentioned}
					onchange={(event) => updateKagariGateDraft({ mentioned: event.currentTarget.checked })}
				/>
				<span>{m.composeKagariGateMentioned()}</span>
			</label>
			<label class="kagari-check-row">
				<input class="checkbox checkbox-sm" type="checkbox" bind:checked={kagariGateSaveDefault} />
				<span>{m.composeKagariGateSaveDefault()}</span>
			</label>
			<div class="modal-action">
				<button class="btn btn-ghost btn-sm" type="button" onclick={() => (kagariGateDialogOpen = false)}>
					{m.actionCancel()}
				</button>
				<button class="btn btn-primary btn-sm" type="button" onclick={saveKagariGate}>
					{m.composeKagariGateSave()}
				</button>
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			aria-label={m.actionCancel()}
			onclick={() => (kagariGateDialogOpen = false)}
		></button>
	</dialog>
{/if}

{#if kagariSelfLabelDialogOpen}
	{@const adultLabel = kagariSelfLabels.find((item) => kagariAdultLabels.includes(item))}
	<dialog class="modal" open>
		<div class="modal-box kagari-dialog">
			<h3>{m.composeKagariCwDialogTitle()}</h3>
			<p>{m.composeKagariCwDialogDescription()}</p>
			<h4>{m.composeKagariCwAdult()}</h4>
			{#each kagariAdultLabels as label (label)}
				<label class="kagari-check-row">
					<input
						class="checkbox checkbox-sm"
						type="checkbox"
						checked={kagariSelfLabels.includes(label)}
						onchange={() => selectKagariAdultLabel(label)}
					/>
					<span>{kagariSelfLabelName(label)}</span>
				</label>
			{/each}
			{#if adultLabel}
				<p>{kagariSelfLabelDescription(adultLabel)}</p>
			{/if}
			<h4>{m.composeKagariCwOther()}</h4>
			<label class="kagari-check-row">
				<input
					class="checkbox checkbox-sm"
					type="checkbox"
					checked={kagariSelfLabels.includes(kagariGraphicLabel)}
					onchange={toggleKagariGraphicLabel}
				/>
				<span>{kagariSelfLabelName(kagariGraphicLabel)}</span>
			</label>
			{#if kagariSelfLabels.includes(kagariGraphicLabel)}
				<p>{kagariSelfLabelDescription(kagariGraphicLabel)}</p>
			{/if}
			<div class="modal-action">
				<button class="btn btn-primary btn-sm" type="button" onclick={() => (kagariSelfLabelDialogOpen = false)}>
					{m.composeKagariCwDone()}
				</button>
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			aria-label={m.composeKagariCwDone()}
			onclick={() => (kagariSelfLabelDialogOpen = false)}
		></button>
	</dialog>
{/if}

{#if kagariTokimekiDialogOpen}
	<dialog class="modal" open>
		<div class="modal-box kagari-dialog">
			<h3>{m.composeKagariTokimekiAddPoll()}</h3>
			{#each kagariTokimekiDraftOptions as option, index (index)}
				<div class="join w-full">
					<input
						class="input input-bordered join-item min-w-0 flex-1"
						value={option}
						autocapitalize="sentences"
						inputmode="text"
						placeholder={m.composeKagariTokimekiOption({ option: index + 1 })}
						oninput={(event) => updateKagariTokimekiOption(index, event.currentTarget.value)}
					/>
					{#if index >= kagariTokimekiMinOptions}
						<button
							class="btn join-item"
							type="button"
							aria-label={m.composeKagariTokimekiRemoveOption({ option: index + 1 })}
							onclick={() => removeKagariTokimekiOption(index)}
						>
							<FaIcon name="Close" size={13} />
						</button>
					{/if}
				</div>
			{/each}
			{#if kagariTokimekiDraftOptions.length < kagariTokimekiMaxOptions}
				<button class="btn btn-ghost btn-sm kagari-add-option" type="button" onclick={addKagariTokimekiOption}>
					<FaIcon name="Plus" size={13} />
					<span>{m.composeKagariTokimekiAddOption()}</span>
				</button>
			{/if}
			<h4>{m.composeKagariTokimekiDuration()}</h4>
			<div class="kagari-duration-list">
				{#each kagariTokimekiDurations as entry (entry.millis)}
					<button
						class:btn-primary={kagariTokimekiDraftDuration === entry.millis}
						class="btn btn-sm"
						type="button"
						onclick={() => (kagariTokimekiDraftDuration = entry.millis)}
					>
						{entry.label()}
					</button>
				{/each}
			</div>
			<div class="modal-action">
				<button class="btn btn-ghost btn-sm" type="button" onclick={() => (kagariTokimekiDialogOpen = false)}>
					{m.actionCancel()}
				</button>
				<button
					class="btn btn-primary btn-sm"
					type="button"
					disabled={kagariTokimekiTrimmedOptions().length < kagariTokimekiMinOptions}
					onclick={saveKagariTokimekiPoll}
				>
					{m.composeKagariTokimekiDone()}
				</button>
			</div>
		</div>
		<button
			class="modal-backdrop"
			type="button"
			aria-label={m.actionCancel()}
			onclick={() => (kagariTokimekiDialogOpen = false)}
		></button>
	</dialog>
{/if}

{#if compose.languageCodes.length > 0}
	<div
		bind:this={languagePopoverElement}
		class="language-popover rounded-box bg-base-100 p-2 shadow"
		popover="auto"
		style={`left: ${languagePopoverLeft}px; top: ${languagePopoverTop}px; width: ${languagePopoverWidth}px; max-height: ${languagePopoverMaxHeight}px;`}
	>
		<ul class="menu language-menu p-0">
			{#each compose.languageCodes as code}
				<li>
					<button type="button" disabled={composeBusy} onclick={() => selectLanguage(code)}>
						<span>{languageName(code)}</span>
						{#if selectedLanguage === code}
							<FaIcon name="Check" size={14} />
						{/if}
					</button>
				</li>
			{/each}
		</ul>
	</div>
{/if}

<style>
	.compose-modal {
		align-items: flex-start;
		padding-top: max(1rem, env(safe-area-inset-top));
	}

	.compose-dialog {
		display: flex;
		flex-direction: column;
		width: min(100vw - 1rem, 38rem);
		max-height: calc(100vh - 2rem);
		gap: 0.75rem;
		overflow: hidden;
		border-radius: var(--radius-box);
		padding: 0;
	}

	.compose-dialog > * {
		flex: none;
	}

	.compose-dialog > .compose-scroll {
		display: grid;
		flex: 1 1 auto;
		align-content: start;
		gap: 0.75rem;
		min-height: 0;
		overflow-y: auto;
		overscroll-behavior: contain;
	}

	.kagari-thread-post {
		position: relative;
		display: grid;
		gap: 0.75rem;
		min-width: 0;
	}

	.kagari-thread-mode > .kagari-thread-post {
		padding-left: 2.75rem;
	}

	.kagari-thread-mode > .kagari-thread-post:not(:last-child)::before {
		position: absolute;
		top: 2.25rem;
		bottom: -0.75rem;
		left: calc(1rem + 0.875rem - 1px);
		width: 2px;
		border-radius: 1px;
		background: var(--color-base-300);
		content: '';
	}

	.kagari-thread-avatar {
		position: absolute;
		top: 0;
		left: 1rem;
		display: grid;
		width: 1.75rem;
		height: 1.75rem;
		place-items: center;
		overflow: hidden;
		border-radius: 999px;
		background: var(--color-base-300);
		font-size: 0.75rem;
		font-weight: 700;
	}

	.kagari-thread-avatar img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.kagari-thread-remove {
		position: absolute;
		top: 0;
		right: 0.5rem;
		z-index: 1;
	}

	.kagari-thread-active > .kagari-thread-remove ~ .compose-text-field .compose-textarea,
	.kagari-thread-active > .kagari-thread-remove ~ .compose-inline-input {
		padding-right: 2.5rem;
	}

	.kagari-thread-mode .compose-textarea {
		min-height: 6rem;
	}

	.kagari-thread-preview-body {
		display: grid;
		gap: 0.25rem;
		min-width: 0;
		border: 0;
		border-radius: var(--radius-field);
		background: transparent;
		padding: 0.25rem 2.5rem 0.25rem 1rem;
		color: color-mix(in oklab, var(--color-base-content) 62%, transparent);
		text-align: left;
		cursor: text;
	}

	.kagari-thread-preview-body:hover:not(:disabled) {
		background: var(--color-base-200);
	}

	.kagari-thread-preview-cw {
		font-size: 0.8125rem;
		font-weight: 700;
	}

	.kagari-thread-preview-text {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 4;
		line-clamp: 4;
		white-space: pre-wrap;
		overflow-wrap: anywhere;
		line-height: 1.45;
	}

	.kagari-thread-preview-empty {
		font-style: italic;
		opacity: 0.7;
	}

	.kagari-thread-preview-media {
		display: flex;
		flex-wrap: wrap;
		gap: 0.25rem;
	}

	.kagari-thread-preview-media img {
		width: 2.5rem;
		height: 2.5rem;
		border-radius: var(--radius-field);
		object-fit: cover;
	}

	.kagari-thread-over .kagari-thread-preview-body {
		box-shadow: inset 2px 0 0 var(--color-error);
	}

	.kagari-thread-over-icon {
		position: absolute;
		top: 0.375rem;
		right: 2.25rem;
		color: var(--color-error);
	}

	.kagari-send-button {
		gap: 0.375rem;
	}

	.compose-app-bar {
		display: flex;
		min-height: 3.5rem;
		align-items: center;
		justify-content: flex-start;
		border-bottom: 1px solid var(--color-base-300);
		padding: 0.5rem 0.75rem;
		gap: 1rem;
	}

	.compose-dialog > .alert,
	.compose-reference-post,
	.poll-box,
	.kagari-link-card,
	.kagari-tokimeki-preview,
	.compose-toolbar {
		margin-right: 1rem;
		margin-left: 1rem;
	}

	.kagari-mention-list {
		display: grid;
		margin: 0;
		border-top: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
		border-bottom: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
		padding: 0;
		list-style: none;
	}

	.kagari-mention-item {
		display: grid;
		width: 100%;
		grid-template-columns: auto minmax(0, 1fr);
		align-items: center;
		gap: 0.75rem;
		border: 0;
		background: transparent;
		padding: 0.4rem 1rem;
		text-align: left;
	}

	.kagari-mention-item:hover,
	.kagari-mention-item:focus-visible {
		background: var(--color-base-200);
		outline: none;
	}

	.kagari-mention-text {
		display: grid;
		min-width: 0;
	}

	.kagari-mention-text strong,
	.kagari-mention-text small {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.kagari-mention-text strong {
		font-size: 0.875rem;
	}

	.kagari-mention-text small {
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.75rem;
	}

	.kagari-link-card {
		position: relative;
		display: grid;
		overflow: hidden;
		border: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
		border-radius: var(--radius-box);
	}

	.kagari-link-card-image {
		width: 100%;
		aspect-ratio: 1.91 / 1;
		background: var(--color-base-200);
		object-fit: cover;
	}

	.kagari-link-card-body {
		display: grid;
		gap: 0.25rem;
		padding: 0.75rem;
	}

	.kagari-link-card-body strong {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		font-size: 0.875rem;
	}

	.kagari-link-card-body small {
		overflow: hidden;
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.75rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.kagari-link-card-remove {
		position: absolute;
		top: 0.25rem;
		right: 0.25rem;
		background: color-mix(in oklab, var(--color-base-100) 86%, transparent);
	}

	.kagari-tokimeki-preview {
		display: grid;
		gap: 0.35rem;
	}

	.kagari-tokimeki-box {
		display: grid;
		gap: 0.4rem;
		border: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
		border-radius: var(--radius-box);
		padding: 0.25rem 0.5rem 0.75rem 0.75rem;
	}

	.kagari-tokimeki-header {
		display: flex;
		align-items: center;
		gap: 0.25rem;
	}

	.kagari-tokimeki-header strong {
		flex: 1 1 auto;
		color: var(--color-primary);
		font-size: 0.875rem;
	}

	.kagari-tokimeki-option {
		overflow: hidden;
		border: 1px solid color-mix(in oklab, var(--color-base-content) 14%, transparent);
		border-radius: var(--radius-field);
		padding: 0.4rem 0.6rem;
		font-size: 0.875rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.kagari-tokimeki-box small {
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.75rem;
	}

	.kagari-tokimeki-conflict {
		color: var(--color-error);
		font-size: 0.75rem;
	}

	.kagari-option-rows {
		display: grid;
	}

	.kagari-option-row {
		display: flex;
		width: 100%;
		align-items: center;
		gap: 0.5rem;
		border: 0;
		background: transparent;
		color: color-mix(in oklab, var(--color-base-content) 62%, transparent);
		padding: 0.4rem 1rem;
		font-size: 0.8125rem;
		text-align: left;
	}

	.kagari-option-row:hover:not(:disabled),
	.kagari-option-row:focus-visible {
		background: var(--color-base-200);
		outline: none;
	}

	.kagari-option-row.kagari-option-active,
	.kagari-option-value.kagari-option-active {
		color: var(--color-primary);
	}

	.kagari-option-value {
		margin-left: auto;
	}

	.kagari-quote-button {
		position: relative;
	}

	.kagari-quote-off {
		color: var(--color-primary);
	}

	.kagari-quote-off::after {
		position: absolute;
		top: 50%;
		left: 50%;
		width: 1.35rem;
		height: 2px;
		border-radius: 1px;
		background: currentColor;
		box-shadow: 0 0 0 1.5px var(--color-base-100);
		content: '';
		transform: translate(-50%, -50%) rotate(-45deg);
	}

	.kagari-dialog {
		display: grid;
		gap: 0.5rem;
	}

	.kagari-dialog h3,
	.kagari-dialog h4,
	.kagari-dialog p {
		margin: 0;
	}

	.kagari-dialog h3 {
		font-size: 1rem;
		font-weight: 700;
	}

	.kagari-dialog h4 {
		margin-top: 0.5rem;
		font-size: 0.875rem;
		font-weight: 700;
	}

	.kagari-dialog p {
		color: color-mix(in oklab, var(--color-base-content) 62%, transparent);
		font-size: 0.8125rem;
	}

	.kagari-check-row {
		display: flex;
		align-items: center;
		gap: 0.6rem;
		padding: 0.2rem 0;
		cursor: pointer;
		font-size: 0.875rem;
	}

	.kagari-add-option {
		justify-self: start;
	}

	.kagari-duration-list {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	.menu small {
		color: color-mix(in oklab, var(--color-base-content) 58%, transparent);
		font-size: 0.75rem;
	}

	.poll-box {
		display: grid;
		gap: 0.65rem;
	}

	.discard-dialog {
		display: grid;
		gap: 0.5rem;
	}

	.discard-dialog h3,
	.discard-dialog p {
		margin: 0;
	}

	.discard-dialog h3 {
		font-size: 1rem;
		font-weight: 700;
	}

	.discard-dialog p {
		color: color-mix(in oklab, var(--color-base-content) 62%, transparent);
		font-size: 0.875rem;
	}

	.title-account-selector {
		display: flex;
		min-width: 0;
		align-items: center;
		gap: 0.25rem;
	}

	.account-avatar-list {
		display: flex;
		width: fit-content;
		max-width: 100%;
		align-items: center;
		gap: 0.35rem;
		overflow-x: auto;
		border: 0;
		border-radius: var(--radius-box);
		background: transparent;
		padding: 0;
		text-align: left;
	}

	.account-avatar-list:focus-visible {
		outline: 2px solid var(--color-primary);
		outline-offset: 2px;
	}

	.account-plus-button {
		flex: 0 0 auto;
	}

	.account-avatar-button {
		position: relative;
		display: block;
		flex: 0 0 auto;
		width: 2.25rem;
		height: 2.25rem;
	}

	.account-avatar {
		display: grid;
		place-items: center;
		overflow: hidden;
		border-radius: 999px;
		background: var(--color-base-300);
		font-size: 0.72rem;
		font-weight: 800;
	}

	.account-avatar {
		width: 2.25rem;
		height: 2.25rem;
	}

	.account-avatar img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}

	.platform-badge {
		position: absolute;
		right: -0.1rem;
		bottom: -0.1rem;
		display: grid;
		width: 1rem;
		height: 1rem;
		place-items: center;
		border: 1px solid var(--color-base-100);
		border-radius: 999px;
		box-shadow: 0 1px 2px color-mix(in oklab, var(--color-base-content) 14%, transparent);
	}

	.account-popover {
		position: fixed;
		inset: unset;
		z-index: 9999;
		box-sizing: border-box;
		overflow-y: auto;
		border: 1px solid var(--color-base-300);
		color: var(--color-base-content);
	}

	.account-popover .account-menu {
		width: 100%;
	}

	.account-popover .account-menu li,
	.account-popover .account-menu button {
		box-sizing: border-box;
		width: 100%;
	}

	.account-popover .account-menu button {
		grid-template-columns: minmax(0, 1fr) 1.125rem;
	}

	.account-menu-user {
		min-width: 0;
	}

	.account-menu-checkbox {
		display: grid;
		width: 1.125rem;
		height: 1.125rem;
		place-items: center;
		border: 1px solid var(--color-base-300);
		border-radius: var(--radius-selector);
		color: var(--color-primary-content);
	}

	.account-menu-checkbox.checked {
		border-color: var(--color-primary);
		background: var(--color-primary);
	}

	.visibility-menu-check {
		display: grid;
		width: 1rem;
		place-items: center;
		color: var(--color-primary);
	}

	.compose-inline-input {
		width: 100%;
		border: 0;
		border-width: 0;
		border-radius: 0;
		background: transparent;
		box-shadow: none;
		padding-bottom: 0;
		padding-right: 1rem;
		padding-left: 1rem;
	}

	.compose-divider {
		height: 1px;
		background: var(--color-base-300);
	}

	.compose-reference-post {
		overflow: hidden;
		border: 1px solid var(--color-base-300);
		border-radius: var(--radius-box);
		padding: 0.5rem 1rem;
	}

	.compose-textarea {
		min-height: 11rem;
		width: 100%;
		border: 0;
		border-width: 0;
		border-radius: 0;
		background: transparent;
		box-shadow: none;
		padding-bottom: 0;
		padding-right: 1rem;
		padding-left: 1rem;
		resize: vertical;
		font-size: 1rem;
		line-height: 1.45;
	}

	.compose-text-field {
		position: relative;
		display: grid;
	}

	.compose-text-field .compose-textarea {
		scrollbar-gutter: stable;
		white-space: pre-wrap;
		overflow-wrap: break-word;
	}

	.compose-text-backdrop {
		position: absolute;
		inset: 0;
		overflow: hidden;
		pointer-events: none;
		resize: none;
		color: var(--color-base-content);
	}

	.compose-text-link {
		color: var(--color-primary);
	}

	.compose-text-input {
		position: relative;
		color: transparent;
		caret-color: var(--color-base-content);
	}

	.compose-text-input::placeholder {
		color: color-mix(in oklab, var(--color-base-content) 50%, transparent);
	}

	.compose-textarea:focus,
	.compose-inline-input:focus {
		outline: none;
	}

	.poll-header,
	.poll-actions {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
		flex-wrap: wrap;
	}

	.media-file-input {
		display: none;
	}

	.media-preview-list {
		display: grid;
		grid-template-columns: repeat(auto-fill, minmax(7.5rem, 1fr));
		gap: 0.5rem;
		margin-right: 1rem;
		margin-left: 1rem;
	}

	.media-preview-item {
		position: relative;
		display: grid;
		gap: 0.35rem;
		min-width: 0;
	}

	.media-preview-item img {
		width: 100%;
		aspect-ratio: 1 / 1;
		border-radius: var(--radius-box);
		background: var(--color-base-200);
		object-fit: cover;
	}

	.media-remove-button {
		position: absolute;
		top: 0.25rem;
		right: 0.25rem;
		background: color-mix(in oklab, var(--color-base-100) 86%, transparent);
	}

	.media-alt-input {
		width: 100%;
	}

	.compose-toolbar {
		display: flex;
		min-height: 3rem;
		align-items: center;
		gap: 0.25rem;
		border-top: 1px solid var(--color-base-300);
		padding-top: 0;
		padding-bottom: 0.35rem;
	}

	.draft-save-error {
		color: var(--color-error);
		font-size: 0.75rem;
	}

	.toolbar-spacer {
		flex: 1 1 auto;
		min-width: 0.5rem;
	}

	.emoji-picker {
		position: fixed;
		inset: unset;
		z-index: 9999;
		box-sizing: border-box;
		display: grid;
		grid-template-rows: auto minmax(0, 1fr);
		gap: 0.5rem;
		overflow: hidden;
		border: 1px solid var(--color-base-300);
		color: var(--color-base-content);
	}

	.emoji-picker:not(:popover-open) {
		display: none;
	}

	.language-button {
		max-width: min(8rem, 28vw);
		min-width: 0;
		overflow: hidden;
		padding-right: 0.5rem;
		padding-left: 0.5rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.language-popover {
		position: fixed;
		inset: unset;
		z-index: 9999;
		box-sizing: border-box;
		overflow-y: auto;
		border: 1px solid var(--color-base-300);
		color: var(--color-base-content);
		padding-right: 0;
	}

	.language-popover .language-menu li,
	.language-popover .language-menu button {
		width: 100%;
	}

	.language-popover .language-menu button {
		grid-template-columns: minmax(0, 1fr) auto;
	}

	.language-popover .language-menu button span {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.menu button {
		display: grid;
		grid-template-columns: auto minmax(0, 1fr) auto;
		align-items: center;
		gap: 0.65rem;
		text-align: left;
	}

	.menu strong,
	.menu small {
		display: block;
	}

	.counter {
		color: color-mix(in oklab, var(--color-base-content) 60%, transparent);
		font-size: 0.85rem;
		font-variant-numeric: tabular-nums;
	}

	.counter.over-limit {
		color: var(--color-error);
		font-weight: 700;
	}

	@media (max-width: 560px) {
		.compose-modal {
			align-items: stretch;
			padding: 0;
		}

		.compose-dialog {
			width: 100vw;
			height: 100dvh;
			max-height: 100dvh;
			min-height: 100dvh;
			border-radius: 0;
		}
	}
</style>
