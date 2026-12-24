<script lang="ts">
	let { container }: { container: HTMLElement | null } = $props();

	let tipElement = $state<HTMLElement | null>(null);
	let text = $state('');
	let current: HTMLElement | null = null;

	function show(target: HTMLElement): void {
		const tip = target.dataset.tip;
		if (!tip || !tipElement) return;
		current = target;
		text = tip;
		if (!tipElement.matches(':popover-open')) tipElement.showPopover();
		requestAnimationFrame(() => {
			if (!tipElement || current !== target) return;
			const anchor = target.getBoundingClientRect();
			const height = tipElement.getBoundingClientRect().height;
			tipElement.style.left = `${anchor.right + 8}px`;
			tipElement.style.top = `${anchor.top + anchor.height / 2 - height / 2}px`;
		});
	}

	function hide(): void {
		current = null;
		if (tipElement?.matches(':popover-open')) tipElement.hidePopover();
	}

	$effect(() => {
		const root = container;
		if (!root) return;

		const enter = (event: Event) => {
			const target = (event.target as Element | null)?.closest<HTMLElement>('[data-tip]');
			if (target && root.contains(target)) show(target);
			else hide();
		};
		const leave = (event: Event) => {
			const next = (event as PointerEvent | FocusEvent).relatedTarget as Node | null;
			if (!next || !current?.contains(next)) hide();
		};

		root.addEventListener('pointerover', enter);
		root.addEventListener('focusin', enter);
		root.addEventListener('pointerout', leave);
		root.addEventListener('focusout', leave);
		root.addEventListener('click', hide);
		return () => {
			root.removeEventListener('pointerover', enter);
			root.removeEventListener('focusin', enter);
			root.removeEventListener('pointerout', leave);
			root.removeEventListener('focusout', leave);
			root.removeEventListener('click', hide);
		};
	});
</script>

<div class="sidebar-tip" popover="manual" role="tooltip" bind:this={tipElement}>{text}</div>

<style>
	.sidebar-tip {
		position: fixed;
		inset: auto;
		margin: 0;
		max-width: 16rem;
		padding: 0.25rem 0.5rem;
		border: 0;
		border-radius: var(--radius-field);
		background: var(--color-neutral);
		color: var(--color-neutral-content);
		font-size: 0.875rem;
		line-height: 1.25rem;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
		pointer-events: none;
	}
</style>
