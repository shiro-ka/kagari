type ExtensionRuntime = { runtime?: { getManifest?: () => { version?: string } } };

export const appVersion =
	(globalThis as { browser?: ExtensionRuntime }).browser?.runtime?.getManifest?.().version ||
	__FLARE_APP_VERSION__;
