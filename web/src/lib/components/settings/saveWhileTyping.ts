const IDLE_MS = 500;

export function saveWhileTyping(node: HTMLInputElement | HTMLTextAreaElement, enabled = true) {
	let timer: ReturnType<typeof setTimeout> | null = null;
	let active = enabled;

	const save = () => {
		timer = null;
		node.dispatchEvent(new Event('change', { bubbles: true }));
	};

	const onInput = () => {
		if (timer !== null) clearTimeout(timer);
		timer = active ? setTimeout(save, IDLE_MS) : null;
	};

	const onChange = (event: Event) => {
		if (event.isTrusted && timer !== null) {
			clearTimeout(timer);
			timer = null;
		}
	};

	node.addEventListener('input', onInput);
	node.addEventListener('change', onChange);

	return {
		update(next = true) {
			active = next;
			if (!active && timer !== null) {
				clearTimeout(timer);
				timer = null;
			}
		},
		destroy() {
			if (timer !== null) clearTimeout(timer);
			node.removeEventListener('input', onInput);
			node.removeEventListener('change', onChange);
		},
	};
}
