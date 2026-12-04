import { m } from '$lib/paraglide/messages.js';

const titles: Record<string, () => string> = {
	Automatic: () => m.imageTranslationAutomatic(),
	'Original file': () => m.imageTranslationOriginalFile(),
	Off: () => m.imageTranslationOff(),
	'Tencent Cloud': () => m.imageTranslationTencent(),
	'OpenAI Images compatible': () => m.imageTranslationOpenai(),
	'API key': () => m.imageTranslationApiKey(),
	'Secret ID': () => m.imageTranslationSecretId(),
	'Secret key': () => m.imageTranslationSecretKey(),
	'Service URL': () => m.imageTranslationServiceUrl(),
	'Image model': () => m.imageTranslationModel(),
	Region: () => m.imageTranslationRegion(),
	Mode: () => m.imageTranslationMode(),
	'Translation prompt': () => m.imageTranslationPrompt(),
	'Image input format': () => m.imageTranslationInputFormat(),
	Pro: () => m.imageTranslationPro(),
	Lite: () => m.imageTranslationLite(),
};

const errors: Record<string, () => string> = {
	NotConfigured: () => m.imageTranslationNotConfigured(),
	UnsupportedInput: () => m.imageTranslationUnsupported(),
	Authentication: () => m.imageTranslationAuthentication(),
	RateLimited: () => m.imageTranslationRateLimited(),
	Rejected: () => m.imageTranslationRejected(),
	NoImage: () => m.imageTranslationNoImage(),
	InvalidImage: () => m.imageTranslationInvalidImage(),
	Network: () => m.imageTranslationNetwork(),
	Timeout: () => m.imageTranslationTimeout(),
};

export function imageTranslationText(value: string): string {
	return titles[value]?.() ?? value;
}

export function imageTranslationError(code: string): string {
	return errors[code]?.() ?? m.imageTranslationNetwork();
}
