const MODIFIER_KEYS = new Set([
	'Shift',
	'Control',
	'Alt',
	'Meta',
	'CapsLock',
	'AltGraph',
	'Fn',
	'OS',
	'NumLock',
	'ScrollLock',
	'Hyper',
	'Super',
]);
const UNUSABLE_KEYS = new Set(['Process', 'Dead', 'Unidentified', 'Compose']);
const MODIFIER_PREFIX = /^(ctrl|alt|meta|shift)\+/;
const DISPLAY_KEYS: Record<string, string> = {
	ArrowUp: '↑',
	ArrowDown: '↓',
	ArrowLeft: '←',
	ArrowRight: '→',
	Escape: 'Esc',
};
const DISPLAY_MODIFIERS: Record<string, string> = { ctrl: 'Ctrl', alt: 'Alt', meta: 'Meta', shift: 'Shift' };

export function comboFromEvent(event: KeyboardEvent): string | null {
	if (event.isComposing || event.keyCode === 229) return null;
	const raw = event.key;
	if (!raw || MODIFIER_KEYS.has(raw) || UNUSABLE_KEYS.has(raw)) return null;
	const digit = raw === '/' || raw === '?' ? null : /^Digit([0-9])$/.exec(event.code);
	let key = raw;
	let shift = event.shiftKey;
	if (digit) key = digit[1];
	else if (raw === ' ') key = 'Space';
	else if (raw.length === 1 && /[a-z]/i.test(raw)) key = raw.toLowerCase();
	else if (raw.length === 1) shift = false;
	return (
		(event.ctrlKey ? 'ctrl+' : '') +
		(event.altKey ? 'alt+' : '') +
		(event.metaKey ? 'meta+' : '') +
		(shift ? 'shift+' : '') +
		key
	);
}

export function comboParts(combo: string): string[] {
	const parts: string[] = [];
	let rest = combo;
	let match = MODIFIER_PREFIX.exec(rest);
	while (match && rest.length > match[0].length) {
		parts.push(DISPLAY_MODIFIERS[match[1]]);
		rest = rest.slice(match[0].length);
		match = MODIFIER_PREFIX.exec(rest);
	}
	parts.push(DISPLAY_KEYS[rest] ?? rest);
	return parts;
}

const DIGITS = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];

export function shortcutKeyLabels(keys: readonly string[]): string[] {
	for (const prefix of ['', 'shift+']) {
		if (keys.length === DIGITS.length && keys.every((key, index) => key === prefix + DIGITS[index])) {
			return [[...comboParts(prefix + '1').slice(0, -1), '1–9'].join(' + ')];
		}
	}
	return [...new Set(keys.filter(Boolean).map((key) => comboParts(key).join(' + ')))];
}
