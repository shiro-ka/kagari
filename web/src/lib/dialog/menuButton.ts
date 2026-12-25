type MenuButtonOptions = {
	menu: HTMLElement | null;
	above?: boolean;
	alignEnd?: boolean;
};

export function menuButton(button: HTMLButtonElement, options: MenuButtonOptions) {
	let current = options;
	let attached: HTMLElement | null = null;

	function place(): void {
		const { menu, above, alignEnd } = current;
		if (!menu) return;
		const anchor = button.getBoundingClientRect();
		const { width, height } = menu.getBoundingClientRect();
		const left = alignEnd ? anchor.right - width : anchor.left;
		const top = above ? anchor.top - height - 4 : anchor.bottom + 4;
		menu.style.left = `${Math.max(8, Math.min(left, window.innerWidth - width - 8))}px`;
		menu.style.top = `${Math.max(8, Math.min(top, window.innerHeight - height - 8))}px`;
	}

	function onBeforeToggle(event: Event): void {
		if ((event as ToggleEvent).newState === 'open') requestAnimationFrame(place);
	}

	function attach(menu: HTMLElement | null): void {
		if (attached === menu) return;
		attached?.removeEventListener('beforetoggle', onBeforeToggle);
		attached = menu;
		button.popoverTargetElement = menu;
		menu?.addEventListener('beforetoggle', onBeforeToggle);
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
