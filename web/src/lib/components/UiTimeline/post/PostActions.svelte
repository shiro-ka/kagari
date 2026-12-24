<script lang="ts">
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { useDeepLink } from '$lib/deeplink/deepLink.svelte';
	import type { TimelineAppearance } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import type { ActionMenu } from '@flare/web-presenters/timeline.svelte';
	import { actionLabel } from './postUtils';

	type ActionMenuActionItem = Extract<ActionMenu, { type: 'Item' }>;
	type ActionMenuActionColor = ActionMenuActionItem['color'];

	let {
		actions,
		appearance,
		detailActions = false,
		onLongPress,
	}: {
		actions: ActionMenu[];
		appearance: TimelineAppearance;
		detailActions?: boolean;
		onLongPress?: (action: ActionMenuActionItem) => boolean;
	} = $props();

	const LONG_PRESS_MS = 500;
	let pressTimer: ReturnType<typeof setTimeout> | undefined;
	let suppressClick = false;
	let menuOpenedAt = $state(Date.now());

	const deepLink = useDeepLink();
	const componentId = $props.id();
	const visibleActions = $derived(
		deepLink.supportedMenu(actions).filter((action) => action.type !== 'Divider'),
	);
	const lastAction = $derived(visibleActions.at(-1));
	const lastActionHasCount = $derived(
		lastAction?.type === 'Item' ? lastAction.count != null : lastAction?.displayItem.count != null,
	);

	function reservesCountSlot(count: unknown, index: number): boolean {
		return (
			appearance.postActionFixedWidth &&
			appearance.postActionStyle !== 'Stretch' &&
			count != null &&
			index !== visibleActions.length - 1
		);
	}

	function performAction(action: ActionMenuActionItem): void {
		if (suppressClick) {
			suppressClick = false;
			return;
		}
		deepLink.performClickEvent(action.clickEvent);
	}

	function startPress(event: PointerEvent, action: ActionMenuActionItem): void {
		if (!onLongPress || event.button !== 0 || event.pointerType === 'mouse') return;
		cancelPress();
		suppressClick = false;
		pressTimer = setTimeout(() => {
			pressTimer = undefined;
			if (onLongPress?.(action)) suppressClick = true;
		}, LONG_PRESS_MS);
	}

	function cancelPress(): void {
		clearTimeout(pressTimer);
		pressTimer = undefined;
	}

	function contextMenu(event: MouseEvent, action: ActionMenuActionItem): void {
		if (!onLongPress) return;
		const fired = pressTimer === undefined && suppressClick;
		cancelPress();
		if (fired || onLongPress(action)) {
			event.preventDefault();
			suppressClick = event instanceof PointerEvent && event.pointerType !== 'mouse';
		}
	}

	function performMenuAction(event: MouseEvent, action: ActionMenuActionItem): void {
		performAction(action);
		const menu = (event.currentTarget as HTMLElement).closest('[popover]') as HTMLElement | null;
		menu?.hidePopover?.();
	}

	function dropdownToken(index: number): string {
		return `post-action-${componentId.replace(/[^a-zA-Z0-9_-]/g, '-')}-${index}`;
	}

	function dropdownPopoverId(index: number): string {
		return `${dropdownToken(index)}-popover`;
	}

	function dropdownAnchorName(index: number): string {
		return `--${dropdownToken(index)}-anchor`;
	}

	function actionColorClass(color: ActionMenuActionColor): string | null {
		switch (color) {
			case 'PrimaryColor':
				return 'action-color-primary';
			case 'Red':
				return 'action-color-red';
			case 'ContentColor':
				return 'action-color-content';
			default:
				return null;
		}
	}
</script>

<div
	class:detail-actions={detailActions}
	class={`actions actions-${appearance.postActionStyle.toLowerCase()}`}
	class:trailing-count={lastActionHasCount}
	style={`--action-columns: ${visibleActions.length > 1 ? `repeat(${visibleActions.length - 1}, minmax(0, 1fr)) var(--last-action-width)` : 'minmax(0, 1fr)'};`}
	aria-label={m.postActionsAriaLabel()}
>
	{#each visibleActions as action, index}
		{@render ActionControl(action, appearance, index)}
	{/each}
</div>

{#snippet ActionControl(action: ActionMenu, appearance: TimelineAppearance, index: number)}
	{#if action.type === 'Item'}
		<button
			class={['btn btn-ghost btn-sm rounded-box action-button', actionColorClass(action.color)]}
			type="button"
			data-kagari-action={action.icon}
			title={actionLabel(action)}
			aria-label={actionLabel(action)}
			onclick={() => performAction(action)}
			onpointerdown={(event) => startPress(event, action)}
			onpointerup={cancelPress}
			onpointerleave={cancelPress}
			onpointercancel={cancelPress}
			oncontextmenu={(event) => contextMenu(event, action)}
		>
			<FaIcon name={action.icon} size={15} />
			{#if appearance.showNumbers && action.count}
				<span class="action-count" class:fixed-count={reservesCountSlot(action.count, index)}
					>{action.count.humanized}</span
				>
			{:else if reservesCountSlot(action.count, index)}
				<span class="action-count fixed-count" aria-hidden="true"></span>
			{/if}
		</button>
	{:else if action.type === 'Group'}
		{@const popoverId = dropdownPopoverId(index)}
		{@const anchorName = dropdownAnchorName(index)}
		<button
			class={[
				'btn btn-ghost btn-sm rounded-box action-button',
				actionColorClass(action.displayItem.color),
			]}
			type="button"
			title={actionLabel(action.displayItem)}
			aria-label={actionLabel(action.displayItem)}
			popovertarget={popoverId}
			style={`anchor-name: ${anchorName};`}
		>
			<FaIcon name={action.displayItem.icon} size={15} />
			{#if appearance.showNumbers && action.displayItem.count}
				<span class="action-count" class:fixed-count={reservesCountSlot(action.displayItem.count, index)}
					>{action.displayItem.count.humanized}</span
				>
			{:else if reservesCountSlot(action.displayItem.count, index)}
				<span class="action-count fixed-count" aria-hidden="true"></span>
			{/if}
		</button>
		<ul
			class="dropdown dropdown-end menu bg-base-100 rounded-box w-max min-w-52 max-w-xs shadow-sm"
			popover="auto"
			id={popoverId}
			style={`position-anchor: ${anchorName};`}
			ontoggle={(event) => {
				if ((event as ToggleEvent).newState === 'open') menuOpenedAt = Date.now();
			}}
		>
			{#each action.actions as child}
				{@render ActionMenuEntry(child, appearance)}
			{/each}
		</ul>
	{/if}
{/snippet}

{#snippet ActionMenuEntry(action: ActionMenu, appearance: TimelineAppearance)}
	{#if action.type === 'Divider'}
		<li class="action-menu-divider" aria-hidden="true"></li>
	{:else if action.type === 'Item' && !(action.kagariExpiresAt != null && menuOpenedAt >= action.kagariExpiresAt)}
		<li>
			<button
				class={['rounded-box action-menu-button', actionColorClass(action.color)]}
				type="button"
				data-kagari-action={action.icon}
				title={actionLabel(action)}
				onclick={(event) => performMenuAction(event, action)}
			>
				<FaIcon name={action.icon} size={14} />
				<span>{actionLabel(action)}</span>
				{#if appearance.showNumbers && action.count}
					<small>{action.count.humanized}</small>
				{/if}
			</button>
		</li>
	{:else if action.type === 'Group'}
		{#each action.actions as child}
			{@render ActionMenuEntry(child, appearance)}
		{/each}
	{/if}
{/snippet}

<style>
	.actions {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		min-height: 1.9rem;
		padding-top: 0;
		color: var(--post-text-muted);
	}

	.actions.detail-actions {
		min-height: 2.25rem;
		color: var(--post-text-readable);
		font-size: 0.95rem;
	}

	.actions.detail-actions :global(.btn) {
		min-height: 2.25rem;
		height: 2.25rem;
	}

	.action-button,
	.action-menu-button {
		color: var(--action-color, inherit);
		--btn-fg: var(--action-color, currentColor);
	}

	.action-color-primary {
		--action-color: var(--post-primary);
	}

	.action-color-red {
		--action-color: var(--post-error);
	}

	.action-color-content {
		--action-color: var(--post-text-readable);
	}

	.actions-rightaligned {
		justify-content: flex-end;
	}

	.actions-stretch {
		--last-action-width: calc(15px + 0.5rem + 2px);
		display: grid;
		grid-template-columns: var(--action-columns);
		gap: 0;
	}

	.actions-stretch.trailing-count {
		/* Reserve a stable count slot even when numbers are hidden or zero. */
		--last-action-width: calc(15px + 0.5rem + 2px + 0.25rem + 4ch);
	}

	.actions-stretch > .action-button {
		display: flex;
		width: 100%;
		min-width: 0;
		flex-wrap: nowrap;
		justify-content: flex-start;
		gap: 0.25rem;
		padding-inline: 0.25rem;
	}

	.actions-stretch .action-count {
		min-width: 0;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.action-count.fixed-count {
		min-width: 4ch;
		text-align: start;
	}

	.actions-leftaligned > button:last-of-type {
		margin-left: auto;
	}

	.dropdown button span {
		flex: 1 1 auto;
		min-width: 0;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.dropdown button small {
		color: var(--post-text-weak);
		font-size: 0.72rem;
	}

	.action-menu-divider {
		margin: 0.3rem 0.2rem;
	}
</style>
