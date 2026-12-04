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

export type HostAccessGate = {
	readonly needed: boolean;
	allow(): Promise<boolean>;
};

export function createHostAccessGate(target: () => string | null | undefined): HostAccessGate {
	let needed = $state(false);
	const current = () => target()?.trim() || null;

	$effect(() => {
		const url = current();
		if (!url) {
			needed = false;
			return;
		}
		let active = true;
		void needsHostAccess(url).then((value) => {
			if (active) needed = value;
		});
		return () => {
			active = false;
		};
	});

	return {
		get needed() {
			return needed;
		},
		async allow() {
			const url = current();
			if (!url) return true;
			const granted = await requestHostAccess(url);
			if (granted && current() === url) needed = false;
			return granted;
		},
	};
}
