type MenuButtonOptions = {
	menu: HTMLElement | null;
	placement?: 'below' | 'above' | 'right';
	alignEnd?: boolean;
};

export function menuButton(button: HTMLButtonElement, options: MenuButtonOptions) {
	let current = options;
	let attached: HTMLElement | null = null;

	function place(): void {
		const { menu, placement = 'below', alignEnd } = current;
		if (!menu) return;
		const anchor = button.getBoundingClientRect();
		const { width, height } = menu.getBoundingClientRect();
		const left =
			placement === 'right' ? anchor.right + 8 : alignEnd ? anchor.right - width : anchor.left;
		const top =
			placement === 'right'
				? anchor.top
				: placement === 'above'
					? anchor.top - height - 4
					: anchor.bottom + 4;
		menu.style.left = `${Math.max(8, Math.min(left, window.innerWidth - width - 8))}px`;
		menu.style.top = `${Math.max(8, Math.min(top, window.innerHeight - height - 8))}px`;
	}

	function onBeforeToggle(event: Event): void {
		if ((event as ToggleEvent).newState === 'open') requestAnimationFrame(place);
	}

	const resizeObserver = new ResizeObserver(() => {
		if (attached?.matches(':popover-open')) place();
	});

	function attach(menu: HTMLElement | null): void {
		if (attached === menu) return;
		attached?.removeEventListener('beforetoggle', onBeforeToggle);
		resizeObserver.disconnect();
		attached = menu;
		button.popoverTargetElement = menu;
		menu?.addEventListener('beforetoggle', onBeforeToggle);
		if (menu) resizeObserver.observe(menu);
	}

	attach(options.menu);
	return {
		update(next: MenuButtonOptions) {
			current = next;
			attach(next.menu);
		},
		destroy() {
			attach(null);
		},
	};
}
