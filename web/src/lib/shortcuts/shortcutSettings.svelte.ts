const enabledKey = 'kagari.shortcuts.enabled';

function readEnabled(): boolean {
	try {
		return globalThis.localStorage?.getItem(enabledKey) !== 'false';
	} catch {
		return true;
	}
}

class ShortcutSettings {
	enabled = $state(readEnabled());

	setEnabled(value: boolean): void {
		this.enabled = value;
		try {
			globalThis.localStorage?.setItem(enabledKey, String(value));
		} catch {
			return;
		}
	}
}

export const shortcutSettings = new ShortcutSettings();
