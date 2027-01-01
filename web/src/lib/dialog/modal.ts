export function modal(node: HTMLDialogElement, onClose: () => void) {
	let close = onClose;
	const cancel = (event: Event) => {
		event.preventDefault();
		close();
	};
	node.addEventListener('cancel', cancel);
	if (!node.open) node.showModal();
	return {
		update(next: () => void) {
			close = next;
		},
		destroy() {
			node.removeEventListener('cancel', cancel);
			if (node.open) node.close();
		}
	};
}
