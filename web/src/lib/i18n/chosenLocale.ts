import { locales, type Locale } from '$lib/paraglide/runtime';

const KEY = 'kagari-locale';

export function readChosenLocale(): Locale | undefined {
	try {
		const value = localStorage.getItem(KEY);
		return (locales as readonly string[]).includes(value ?? '') ? (value as Locale) : undefined;
	} catch {
		return undefined;
	}
}

export function writeChosenLocale(locale: Locale | null): boolean {
	try {
		if (locale) localStorage.setItem(KEY, locale);
		else localStorage.removeItem(KEY);
		return true;
	} catch {
		return false;
	}
}
