const columnsOnNarrowKey = 'kagari.deck.columnsOnNarrow';
const wideQuery = '(min-width: 761px)';

function readColumnsOnNarrow(): boolean {
	try {
		return globalThis.localStorage?.getItem(columnsOnNarrowKey) === 'true';
	} catch {
		return false;
	}
}

class DeckLayout {
	columnsOnNarrow = $state(readColumnsOnNarrow());
	wide = $state(globalThis.matchMedia?.(wideQuery).matches ?? true);

	constructor() {
		globalThis.matchMedia?.(wideQuery).addEventListener('change', (event) => {
			this.wide = event.matches;
		});
	}

	get active(): boolean {
		return this.wide || this.columnsOnNarrow;
	}

	setColumnsOnNarrow(value: boolean): void {
		this.columnsOnNarrow = value;
		try {
			globalThis.localStorage?.setItem(columnsOnNarrowKey, String(value));
		} catch {
			return;
		}
	}
}

export const deckLayout = new DeckLayout();
