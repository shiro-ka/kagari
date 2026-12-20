import type { AccountType, MicroBlogKey } from '@flare/web-presenters/statusContext.svelte';

export function parseAccountType(value: string | null): AccountType {
	if (!value || value === 'guest') return { type: 'Guest' };
	if (value.startsWith('guest@')) {
		return { type: 'GuestHost', host: value.slice('guest@'.length) };
	}
	return { type: 'Specific', accountKey: parseMicroBlogKey(value) };
}

export function parseMicroBlogKey(value: string): MicroBlogKey {
	let escaping = false;
	let idFinished = false;
	let id = '';
	let host = '';

	for (const char of value) {
		if (escaping) {
			if (idFinished) host += char;
			else id += char;
			escaping = false;
			continue;
		}

		if (char === '\\') {
			escaping = true;
			continue;
		}

		if (char === '@' && !idFinished) {
			idFinished = true;
			continue;
		}

		if (char === ',') break;

		if (idFinished) host += char;
		else id += char;
	}

	return { id, host };
}

export function formatMicroBlogKey(key: MicroBlogKey): string {
	return key.host ? `${escapeMicroBlogKeyPart(key.id)}@${escapeMicroBlogKeyPart(key.host)}` : key.id;
}

function escapeMicroBlogKeyPart(value: string): string {
	return value.replace(/[\\@,]/g, (char) => `\\${char}`);
}
