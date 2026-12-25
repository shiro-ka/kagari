<script lang="ts">
	import { modal } from '$lib/dialog/modal';
	import { untrack } from 'svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { parseAccountType, parseMicroBlogKey } from '$lib/routeKeys';
	import { createKagariReportPresenter } from '@flare/web-presenters/kagariReport.svelte';

	let {
		routeUrl,
		onClose,
		onNotice,
	}: { routeUrl: string; onClose: () => void; onNotice: (message: string) => void } = $props();

	type Step = 'Category' | 'Reason' | 'Labeler' | 'Submit';
	type Category =
		| 'Misleading'
		| 'SexualAdultContent'
		| 'HarassmentHate'
		| 'ViolencePhysicalHarm'
		| 'ChildSafety'
		| 'SelfHarm'
		| 'RuleBreaking'
		| 'Other';

	const SUPPORT_URL = 'https://bsky.social/about/support';
	const NCII_URL = 'https://forms.bsky.app/f/ncii';
	const DETAILS_LIMIT = 300;

	const categories: { value: Category; title: () => string; description: () => string }[] = [
		{
			value: 'Misleading',
			title: m.kagariReportCategoryMisleadingTitle,
			description: m.kagariReportCategoryMisleadingDescription,
		},
		{
			value: 'SexualAdultContent',
			title: m.kagariReportCategorySexualAdultContentTitle,
			description: m.kagariReportCategorySexualAdultContentDescription,
		},
		{
			value: 'HarassmentHate',
			title: m.kagariReportCategoryHarassmentHateTitle,
			description: m.kagariReportCategoryHarassmentHateDescription,
		},
		{
			value: 'ViolencePhysicalHarm',
			title: m.kagariReportCategoryViolencePhysicalHarmTitle,
			description: m.kagariReportCategoryViolencePhysicalHarmDescription,
		},
		{
			value: 'ChildSafety',
			title: m.kagariReportCategoryChildSafetyTitle,
			description: m.kagariReportCategoryChildSafetyDescription,
		},
		{
			value: 'SelfHarm',
			title: m.kagariReportCategorySelfHarmTitle,
			description: m.kagariReportCategorySelfHarmDescription,
		},
		{
			value: 'RuleBreaking',
			title: m.kagariReportCategoryRuleBreakingTitle,
			description: m.kagariReportCategoryRuleBreakingDescription,
		},
		{
			value: 'Other',
			title: m.kagariReportCategoryOtherTitle,
			description: m.kagariReportCategoryOtherDescription,
		},
	];

	const reasons = {
		Misleading: [
			['MisleadingSpam', m.kagariReportReasonMisleadingSpam],
			['MisleadingScam', m.kagariReportReasonMisleadingScam],
			['MisleadingBot', m.kagariReportReasonMisleadingBot],
			['MisleadingImpersonation', m.kagariReportReasonMisleadingImpersonation],
			['MisleadingElections', m.kagariReportReasonMisleadingElections],
			['MisleadingOther', m.kagariReportReasonMisleadingOther],
		],
		SexualAdultContent: [
			['SexualUnlabeled', m.kagariReportReasonSexualUnlabeled],
			['SexualAbuseContent', m.kagariReportReasonSexualAbuseContent],
			['SexualNCII', m.kagariReportReasonSexualNcii],
			['SexualDeepfake', m.kagariReportReasonSexualDeepfake],
			['SexualAnimal', m.kagariReportReasonSexualAnimal],
			['SexualOther', m.kagariReportReasonSexualOther],
		],
		HarassmentHate: [
			['HarassmentTroll', m.kagariReportReasonHarassmentTroll],
			['HarassmentTargeted', m.kagariReportReasonHarassmentTargeted],
			['HarassmentHateSpeech', m.kagariReportReasonHarassmentHateSpeech],
			['HarassmentDoxxing', m.kagariReportReasonHarassmentDoxxing],
			['HarassmentOther', m.kagariReportReasonHarassmentOther],
		],
		ViolencePhysicalHarm: [
			['ViolenceAnimal', m.kagariReportReasonViolenceAnimal],
			['ViolenceThreats', m.kagariReportReasonViolenceThreats],
			['ViolenceGraphicContent', m.kagariReportReasonViolenceGraphicContent],
			['ViolenceGlorification', m.kagariReportReasonViolenceGlorification],
			['ViolenceExtremistContent', m.kagariReportReasonViolenceExtremistContent],
			['ViolenceTrafficking', m.kagariReportReasonViolenceTrafficking],
			['ViolenceOther', m.kagariReportReasonViolenceOther],
		],
		ChildSafety: [
			['ChildSafetyCSAM', m.kagariReportReasonChildSafetyCsam],
			['ChildSafetyGroom', m.kagariReportReasonChildSafetyGroom],
			['ChildSafetyPrivacy', m.kagariReportReasonChildSafetyPrivacy],
			['ChildSafetyHarassment', m.kagariReportReasonChildSafetyHarassment],
			['ChildSafetyOther', m.kagariReportReasonChildSafetyOther],
		],
		SelfHarm: [
			['SelfHarmContent', m.kagariReportReasonSelfHarmContent],
			['SelfHarmED', m.kagariReportReasonSelfHarmEd],
			['SelfHarmStunts', m.kagariReportReasonSelfHarmStunts],
			['SelfHarmSubstances', m.kagariReportReasonSelfHarmSubstances],
			['SelfHarmOther', m.kagariReportReasonSelfHarmOther],
		],
		RuleBreaking: [
			['RuleSiteSecurity', m.kagariReportReasonRuleSiteSecurity],
			['RuleProhibitedSales', m.kagariReportReasonRuleProhibitedSales],
			['RuleBanEvasion', m.kagariReportReasonRuleBanEvasion],
			['RuleOther', m.kagariReportReasonRuleOther],
		],
		Other: [['Other', m.kagariReportReasonOther]],
	} as const satisfies Record<Category, readonly (readonly [string, () => string])[]>;

	type Reason = (typeof reasons)[Category][number][0];

	const url = new URL(
		untrack(() => routeUrl),
		'https://kagari.invalid'
	);
	const status = url.searchParams.get('status');
	const user = url.searchParams.get('user');
	const presenter = createKagariReportPresenter(
		parseAccountType(url.searchParams.get('account') ?? ''),
		status ? parseMicroBlogKey(status) : null,
		user ? parseMicroBlogKey(user) : null
	);

	let step = $state<Step>('Category');
	let category = $state<Category | null>(null);
	let reason = $state<Reason | null>(null);
	let labelerDid = $state<string | null>(null);
	let askNcii = $state(false);
	let details = $state('');
	let showDetails = $state(false);

	const candidates = $derived(reason ? presenter.candidates(reason) : null);
	const candidateList = $derived(candidates?.type === 'Success' ? candidates.data : null);
	const labeler = $derived(candidateList?.find((item) => item.did === labelerDid) ?? null);
	const isOther = $derived(reason?.endsWith('Other') ?? false);
	const directCategory = $derived(category === 'Other');
	const beforeLabeler = $derived<Step>(directCategory ? 'Category' : 'Reason');
	const previous = $derived<Step | null>(
		step === 'Category'
			? null
			: step === 'Reason'
				? 'Category'
				: step === 'Labeler'
					? beforeLabeler
					: candidateList?.length === 1
						? beforeLabeler
						: 'Labeler'
	);
	const title = $derived(
		step === 'Category'
			? presenter.isAccount
				? m.kagariReportUserTitle()
				: m.kagariReportPostTitle()
			: step === 'Reason'
				? m.kagariReportSelectReason()
				: step === 'Labeler'
					? m.kagariReportSelectLabeler()
					: m.kagariReportSubmit()
	);

	$effect(() => {
		if (step === 'Labeler' && candidateList?.length === 1) {
			labelerDid = candidateList[0].did;
			step = 'Submit';
		}
	});

	function chooseCategory(value: Category): void {
		category = value;
		labelerDid = null;
		askNcii = false;
		if (value === 'Other') {
			reason = 'Other';
			step = 'Labeler';
		} else {
			reason = null;
			step = 'Reason';
		}
	}

	function chooseReason(value: Reason): void {
		reason = value;
		labelerDid = null;
		if (value === 'SexualNCII') {
			askNcii = true;
		} else {
			askNcii = false;
			step = 'Labeler';
		}
	}

	function chooseLabeler(did: string): void {
		labelerDid = did;
		step = 'Submit';
	}

	function goBack(): void {
		if (previous === null) {
			onClose();
		} else {
			askNcii = false;
			step = previous;
		}
	}

	function openNcii(): void {
		window.open(NCII_URL, '_blank', 'noopener');
		onClose();
	}

	function submit(): void {
		if (!labeler || !reason) return;
		presenter.send(labeler, reason, details, (ok) => {
			if (ok) {
				onNotice(m.kagariReportSent());
				onClose();
			} else {
				onNotice(m.kagariReportFailed());
			}
		});
	}

	const canSubmit = $derived(
		!presenter.sending && labeler !== null && reason !== null && details.length <= DETAILS_LIMIT
	);
</script>

<dialog class="modal" use:modal={onClose}>
	<div class="modal-box max-w-md rounded-box">
		{#if presenter.ready && !presenter.supported}
			<h2 class="text-lg font-bold">{m.reportTitle()}</h2>
			<p class="py-4">{m.kagariReportUserUnsupported()}</p>
		{:else if !presenter.supported}
			<div class="grid place-items-center py-6">
				<span class="loading loading-spinner"></span>
			</div>
		{:else}
			<h2 class="text-lg font-bold">{title}</h2>
			<div class="flex max-h-[60vh] flex-col gap-2 overflow-y-auto py-3">
				{#if step === 'Category'}
					<p>{presenter.isAccount ? m.kagariReportUserQuestion() : m.kagariReportPostQuestion()}</p>
					{#each categories as item (item.value)}
						<button
							class="report-card rounded-box border border-kagari-line px-4 py-3 text-left hover:bg-base-200"
							type="button"
							onclick={() => chooseCategory(item.value)}
						>
							<span class="block font-semibold">{item.title()}</span>
							<span class="block text-sm opacity-70">{item.description()}</span>
						</button>
					{/each}
					<a class="link link-primary self-start text-sm" href={SUPPORT_URL} target="_blank" rel="noopener">
						{m.kagariReportLegalLink()}
					</a>
				{:else if step === 'Reason' && category}
					{#each reasons[category] as [value, label] (value)}
						<button
							class="report-card rounded-box border border-kagari-line px-4 py-3 text-left hover:bg-base-200"
							class:bg-base-200={reason === value}
							type="button"
							onclick={() => chooseReason(value)}
						>
							<span class="block font-semibold">{label()}</span>
						</button>
					{/each}
					{#if askNcii}
						<p class="pt-2">{m.kagariReportNciiQuestion()}</p>
						<div class="flex justify-end gap-2">
							<button
								class="btn btn-ghost btn-sm"
								type="button"
								onclick={() => {
									askNcii = false;
									step = 'Labeler';
								}}
							>
								{m.kagariReportNo()}
							</button>
							<button class="btn btn-primary btn-sm" type="button" onclick={openNcii}>
								{m.kagariReportYes()}
							</button>
						</div>
					{/if}
				{:else if step === 'Labeler'}
					{#if candidates?.type === 'Success'}
						{#if candidates.data.length === 0}
							<p>{m.kagariReportNoLabeler()}</p>
						{:else}
							{#each candidates.data as item (item.did)}
								<button
									class="report-card rounded-box border border-kagari-line px-4 py-3 text-left hover:bg-base-200"
									class:bg-base-200={labelerDid === item.did}
									type="button"
									onclick={() => chooseLabeler(item.did)}
								>
									<span class="block font-semibold">{item.name}</span>
									<span class="block text-sm opacity-70">
										{m.kagariReportLabelerBy({ value: `@${item.handle}` })}
									</span>
								</button>
							{/each}
						{/if}
					{:else if candidates?.type === 'Error'}
						<div class="flex flex-wrap items-center gap-2">
							<p>{m.kagariReportLoadFailed()}</p>
							<button class="btn btn-sm" type="button" onclick={() => presenter.refresh()}>{m.actionRetry()}</button>
						</div>
					{:else}
						<div class="grid place-items-center py-4">
							<span class="loading loading-spinner"></span>
						</div>
					{/if}
				{:else if step === 'Submit'}
					<p>{m.kagariReportSentTo({ value: labeler?.name ?? '' })}</p>
					{#if isOther || showDetails}
						<label class="flex flex-col gap-1">
							<span class="text-sm opacity-70">{m.kagariReportDetailsLabel()}</span>
							<textarea
								class="textarea textarea-bordered w-full"
								class:textarea-error={details.length > DETAILS_LIMIT}
								rows="3"
								bind:value={details}
							></textarea>
							<span class="self-end text-xs opacity-70">{details.length}/{DETAILS_LIMIT}</span>
						</label>
					{:else}
						<button class="btn btn-ghost btn-sm self-start" type="button" onclick={() => (showDetails = true)}>
							{m.kagariReportAddDetails()}
						</button>
					{/if}
				{/if}
			</div>
		{/if}
		<div class="modal-action">
			<button class="btn btn-ghost" type="button" onclick={goBack}>
				{previous === null || !presenter.supported ? m.actionCancel() : m.kagariReportBack()}
			</button>
			{#if presenter.supported && step === 'Submit'}
				<button class="btn btn-primary" type="button" disabled={!canSubmit} onclick={submit}>
					{#if presenter.sending}
						<span class="loading loading-spinner loading-sm"></span>
					{/if}
					{m.kagariReportSubmit()}
				</button>
			{/if}
		</div>
	</div>
	<button class="modal-backdrop" type="button" aria-label={m.actionCancel()} onclick={onClose}></button>
</dialog>
