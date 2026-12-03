type ExtensionApi = {
	runtime: { getManifest(): { host_permissions?: string[] } };
	permissions: { request(permissions: { permissions: string[] }): Promise<boolean> };
	downloads?: { download(options: { url: string; filename?: string }): Promise<number> };
};

function extensionApi(): ExtensionApi | null {
	return (globalThis as { browser?: ExtensionApi }).browser ?? null;
}

function matchesHostPermission(url: URL, pattern: string): boolean {
	if (pattern === '<all_urls>') return true;
	const match = /^(\*|https?):\/\/([^/]+)\//.exec(pattern);
	if (!match) return false;
	const [, scheme, host] = match;
	if (scheme !== '*' && `${scheme}:` !== url.protocol) return false;
	if (host === '*') return true;
	if (host.startsWith('*.')) return url.hostname === host.slice(2) || url.hostname.endsWith(host.slice(1));
	return url.hostname === host;
}

export function fetchableFromPage(url: string): boolean {
	const api = extensionApi();
	if (!api) return true;
	const target = new URL(url);
	return (api.runtime.getManifest().host_permissions ?? []).some((pattern) =>
		matchesHostPermission(target, pattern)
	);
}

export function downloadWithExtension(url: string, filename?: string): Promise<void> | null {
	const api = extensionApi();
	if (!api) return null;
	return api.permissions.request({ permissions: ['downloads'] }).then(async (granted) => {
		if (!granted || !api.downloads) throw new Error('downloads permission was not granted');
		await api.downloads.download(filename ? { url, filename } : { url });
	});
}
