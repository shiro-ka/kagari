const IDLE_MS = 500;

export function saveWhileTyping(node: HTMLInputElement | HTMLTextAreaElement) {
	let timer: ReturnType<typeof setTimeout> | null = null;

	const save = () => {
		timer = null;
		node.dispatchEvent(new Event('change', { bubbles: true }));
	};

	const onInput = () => {
		if (timer !== null) clearTimeout(timer);
		timer = setTimeout(save, IDLE_MS);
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
		destroy() {
			if (timer !== null) clearTimeout(timer);
			node.removeEventListener('input', onInput);
			node.removeEventListener('change', onChange);
		},
	};
}
