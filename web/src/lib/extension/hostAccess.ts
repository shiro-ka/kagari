type PermissionsApi = {
	contains(permissions: { origins: string[] }): Promise<boolean>;
	request(permissions: { origins: string[] }): Promise<boolean>;
};

function permissionsApi(): PermissionsApi | null {
	return (globalThis as { browser?: { permissions?: PermissionsApi } }).browser?.permissions ?? null;
}

function originPattern(url: string): string | null {
	try {
		const parsed = new URL(url);
		if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') return null;
		return `${parsed.protocol}//${parsed.hostname}/*`;
	} catch {
		return null;
	}
}

export async function needsHostAccess(url: string): Promise<boolean> {
	const api = permissionsApi();
	const pattern = originPattern(url);
	if (!api || !pattern) return false;
	try {
		return !(await api.contains({ origins: [pattern] }));
	} catch {
		return false;
	}
}

export function requestHostAccess(url: string): Promise<boolean> {
	const api = permissionsApi();
	const pattern = originPattern(url);
	if (!api || !pattern) return Promise.resolve(true);
	return api.request({ origins: [pattern] }).catch(() => false);
}
