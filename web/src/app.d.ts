// See https://svelte.dev/docs/kit/types#app.d.ts
// for information about these interfaces
declare global {
	const __FLARE_APP_VERSION__: string | undefined;

	namespace App {
		// interface Error {}
		// interface Locals {}
		// interface PageData {}
		interface PageState {
			statusPopup?: {
				accountKey: string;
				statusKey: string;
				basePath: string;
				depth: number;
			};
		}
		// interface Platform {}
	}
}

export {};
