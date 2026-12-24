<script lang="ts">
	import { createKagariDecksPresenter } from '@flare/web-presenters/kagariDecks.svelte';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { useEnvironmentSettings } from '$lib/environment/environmentSettings.svelte';
	import { m } from '$lib/paraglide/messages.js';
	import { KAGARI_DECK_SWITCH_EVENT } from '$lib/shortcuts/kagariShortcuts';

	let {
		placement = 'below',
		buttonClass = 'btn btn-ghost btn-square rounded-box',
		iconSize = 16,
		dock = false,
		yieldToDock = false,
		onSwitched,
	}: {
		placement?: 'below' | 'right' | 'above';
		buttonClass?: string;
		iconSize?: number;
		dock?: boolean;
		yieldToDock?: boolean;
		onSwitched?: () => void;
	} = $props();

	const presenter = createKagariDecksPresenter();

	let menuElement = $state<HTMLElement | null>(null);
	let anchorElement = $state<HTMLElement | null>(null);
	let adding = $state(false);
	let newName = $state('');
	let renamingId = $state<string | null>(null);
	let renameValue = $state('');
	let deletingId = $state<string | null>(null);

	const decks = $derived(presenter.decks.type === 'Success' ? presenter.decks.data : []);
	const environmentSettings = useEnvironmentSettings();
	const deckButton = $derived.by(() => {
		const appearance = environmentSettings.globalAppearance();
		return appearance.type === 'Success' ? appearance.data.kagariDeckButton : 'Auto';
	});
	const dockShows = $derived(
		(deckButton === 'Always' && decks.length >= 1) || (deckButton === 'Auto' && decks.length >= 2)
	);
	const visible = $derived(!dock || dockShows);
	const activeIndex = $derived(decks.findIndex((deck) => deck.active));
	const activeDeckName = $derived(
		activeIndex >= 0 ? deckName(decks[activeIndex].name, activeIndex) : m.kagariDeckMenuLabel()
	);

	function deckName(name: string, index: number): string {
		return name || m.kagariDeckDefaultName({ number: index + 1 });
	}

	function placeMenu(): void {
		if (!menuElement || !anchorElement) return;
		const anchor = anchorElement.getBoundingClientRect();
		const menu = menuElement.getBoundingClientRect();
		const left = placement === 'right' ? anchor.right + 8 : anchor.left;
		const top =
			placement === 'right'
				? anchor.top
				: placement === 'above'
					? anchor.top - menu.height - 8
					: anchor.bottom + 4;
		menuElement.style.left = `${Math.max(8, Math.min(left, window.innerWidth - menu.width - 8))}px`;
		menuElement.style.top = `${Math.max(8, Math.min(top, window.innerHeight - menu.height - 8))}px`;
	}

	function toggleMenu(event: MouseEvent): void {
		if (!menuElement) return;
		if (menuElement.matches(':popover-open')) {
			menuElement.hidePopover();
			return;
		}
		anchorElement = event.currentTarget as HTMLElement;
		menuElement.showPopover();
		requestAnimationFrame(placeMenu);
	}

	function resetEditing(): void {
		adding = false;
		newName = '';
		renamingId = null;
		renameValue = '';
		deletingId = null;
	}

	let buttonElement = $state<HTMLElement | null>(null);

	$effect(() => {
		const onSwitch = (event: Event) => {
			if (!buttonElement || buttonElement.getClientRects().length === 0) return;
			const deck = decks[(event as CustomEvent<number>).detail];
			if (deck && !deck.active) switchTo(deck.id);
		};
		window.addEventListener(KAGARI_DECK_SWITCH_EVENT, onSwitch);
		return () => window.removeEventListener(KAGARI_DECK_SWITCH_EVENT, onSwitch);
	});

	function switchTo(id: string): void {
		presenter.switchTo(id);
		menuElement?.hidePopover();
		onSwitched?.();
	}

	function submitAdd(event: SubmitEvent): void {
		event.preventDefault();
		presenter.addFromCurrent(newName.trim() || m.kagariDeckDefaultName({ number: decks.length + 1 }));
		resetEditing();
	}

	function submitRename(event: SubmitEvent): void {
		event.preventDefault();
		if (renamingId) presenter.rename(renamingId, renameValue);
		resetEditing();
	}
</script>

{#if visible}
	<div class="deck-switcher-root" class:dock-deck={dock} class:yields-to-dock={yieldToDock && dockShows}>
		<button
			class="deck-switcher {buttonClass}"
			bind:this={buttonElement}
			type="button"
			aria-label={m.kagariDeckMenuLabel()}
			data-tip={placement === 'right' ? activeDeckName : undefined}
			title={placement === 'right' ? undefined : activeDeckName}
			onclick={toggleMenu}
		>
			{#if dock}
				<span class="nav-icon-indicator indicator">
					<FaIcon name="TableList" size={iconSize} />
				</span>
				<span class="dock-label">{m.kagariDeckMenuLabel()}</span>
			{:else}
				<FaIcon name="TableList" size={iconSize} />
			{/if}
		</button>

		<div
			class="deck-menu rounded-box border border-kagari-line bg-base-100 shadow"
			popover="auto"
			bind:this={menuElement}
			ontoggle={(event) => {
				if ((event as ToggleEvent).newState === 'closed') resetEditing();
			}}
		>
			<p class="deck-menu-title">{m.kagariDeckMenuLabel()}</p>
			<ul class="deck-menu-list">
				{#each decks as deck, index (deck.id)}
					<li class="deck-menu-row" class:active={deck.active}>
						{#if renamingId === deck.id}
							<form class="deck-menu-form" onsubmit={submitRename}>
								<!-- svelte-ignore a11y_autofocus -->
								<input
									class="input input-sm"
									bind:value={renameValue}
									placeholder={m.kagariDeckNamePlaceholder()}
									aria-label={m.kagariDeckNamePlaceholder()}
									autofocus
								/>
								<button class="btn btn-primary btn-sm" type="submit">{m.kagariDeckSave()}</button>
							</form>
						{:else}
							<button class="deck-menu-pick" type="button" onclick={() => switchTo(deck.id)}>
								<span class="deck-menu-check">
									{#if deck.active}<FaIcon name="Check" size={13} />{/if}
								</span>
								<span class="deck-menu-name">{deckName(deck.name, index)}</span>
								<span class="deck-menu-count">{m.kagariDeckColumns({ count: deck.columnCount })}</span>
							</button>
							<button
								class="btn btn-ghost btn-square btn-xs"
								type="button"
								aria-label={m.kagariDeckRename()}
								title={m.kagariDeckRename()}
								onclick={() => {
									resetEditing();
									renamingId = deck.id;
									renameValue = deck.name;
								}}
							>
								<FaIcon name="Edit" size={12} />
							</button>
							{#if decks.length > 1}
								<button
									class="btn btn-ghost btn-xs"
									class:btn-square={deletingId !== deck.id}
									class:text-error={deletingId === deck.id}
									type="button"
									aria-label={m.kagariDeckDelete()}
									title={m.kagariDeckDelete()}
									onclick={() => {
										if (deletingId === deck.id) {
											presenter.remove(deck.id);
											resetEditing();
										} else {
											resetEditing();
											deletingId = deck.id;
										}
									}}
								>
									{#if deletingId === deck.id}
										{m.kagariDeckDeleteConfirm()}
									{:else}
										<FaIcon name="Delete" size={12} />
									{/if}
								</button>
							{/if}
						{/if}
					</li>
				{/each}
			</ul>
			{#if adding}
				<form class="deck-menu-form" onsubmit={submitAdd}>
					<!-- svelte-ignore a11y_autofocus -->
					<input
						class="input input-sm"
						bind:value={newName}
						placeholder={m.kagariDeckDefaultName({ number: decks.length + 1 })}
						aria-label={m.kagariDeckNamePlaceholder()}
						autofocus
					/>
					<button class="btn btn-primary btn-sm" type="submit">{m.kagariDeckSave()}</button>
				</form>
			{:else}
				<button
					class="deck-menu-add btn btn-ghost btn-sm"
					type="button"
					onclick={() => {
						resetEditing();
						adding = true;
					}}
				>
					<FaIcon name="Plus" size={13} />
					{m.kagariDeckAdd()}
				</button>
			{/if}
		</div>
	</div>
{/if}

<style>
	.deck-switcher-root {
		display: contents;
	}

	.deck-switcher {
		flex: 0 0 auto;
	}

	.deck-switcher-root.dock-deck {
		display: flex;
	}

	@media (max-width: 760px) {
		.deck-switcher-root.yields-to-dock {
			display: none;
		}
	}

	.dock-deck .deck-switcher {
		display: flex;
		flex: 1 1 auto;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 1px;
		width: 100%;
		height: 100%;
		cursor: pointer;
	}

	.deck-menu {
		position: fixed;
		inset: auto;
		width: min(20rem, calc(100vw - 16px));
		margin: 0;
		padding: 0.5rem;
	}

	.deck-menu-title {
		padding: 0.25rem 0.5rem 0.5rem;
		font-size: 0.8rem;
		font-weight: 600;
		opacity: 0.7;
	}

	.deck-menu-list {
		display: flex;
		flex-direction: column;
		gap: 2px;
	}

	.deck-menu-row {
		display: flex;
		align-items: center;
		gap: 0.25rem;
		border-radius: var(--radius-field);
		padding-inline-end: 0.25rem;
	}

	.deck-menu-row.active {
		background: color-mix(in oklab, var(--color-primary) 12%, transparent);
	}

	.deck-menu-pick {
		display: flex;
		flex: 1 1 auto;
		min-width: 0;
		align-items: center;
		gap: 0.5rem;
		padding: 0.5rem;
		text-align: start;
		cursor: pointer;
	}

	.deck-menu-check {
		display: inline-flex;
		width: 1rem;
		flex: 0 0 auto;
		color: var(--color-primary);
	}

	.deck-menu-name {
		flex: 1 1 auto;
		min-width: 0;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.deck-menu-count {
		flex: 0 0 auto;
		font-size: 0.75rem;
		opacity: 0.6;
	}

	.deck-menu-form {
		display: flex;
		flex: 1 1 auto;
		gap: 0.375rem;
		padding: 0.25rem;
	}

	.deck-menu-form .input {
		flex: 1 1 auto;
		min-width: 0;
	}

	.deck-menu-add {
		width: 100%;
		justify-content: flex-start;
		margin-top: 0.25rem;
	}
</style>
