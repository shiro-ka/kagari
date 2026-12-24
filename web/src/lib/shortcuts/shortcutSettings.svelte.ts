const enabledKey = 'kagari.shortcuts.enabled';
const bindingsKey = 'kagari.shortcuts.bindings';

function readEnabled(): boolean {
	try {
		return globalThis.localStorage?.getItem(enabledKey) !== 'false';
	} catch {
		return true;
	}
}

function readBindings(): Record<string, string[]> {
	try {
		const parsed = JSON.parse(globalThis.localStorage?.getItem(bindingsKey) ?? '{}');
		if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
		return Object.fromEntries(
			Object.entries(parsed).filter(
				(entry): entry is [string, string[]] =>
					Array.isArray(entry[1]) && entry[1].every((key) => typeof key === 'string'),
			),
		);
	} catch {
		return {};
	}
}

function write(key: string, value: string): void {
	try {
		globalThis.localStorage?.setItem(key, value);
	} catch {
		return;
	}
}

class ShortcutSettings {
	enabled = $state(readEnabled());
	bindings = $state<Record<string, string[]>>(readBindings());

	setEnabled(value: boolean): void {
		this.enabled = value;
		write(enabledKey, String(value));
	}

	keysFor(id: string, defaults: readonly string[]): readonly string[] {
		return this.bindings[id] ?? defaults;
	}

	isOverridden(id: string): boolean {
		return id in this.bindings;
	}

	setKeys(id: string, keys: string[], defaults: readonly string[]): void {
		const next = { ...this.bindings };
		if (keys.length === defaults.length && keys.every((key, index) => key === defaults[index])) delete next[id];
		else next[id] = keys;
		this.bindings = next;
		write(bindingsKey, JSON.stringify(next));
	}

	reset(id: string): void {
		const next = { ...this.bindings };
		delete next[id];
		this.bindings = next;
		write(bindingsKey, JSON.stringify(next));
	}
}

export const shortcutSettings = new ShortcutSettings();
