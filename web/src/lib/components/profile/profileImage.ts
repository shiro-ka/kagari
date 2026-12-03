export type EncodedProfileImage = {
	bytesBase64: string;
	mimeType: string;
	previewUrl: string;
};

const LIMIT_BYTES = 950_000;

const SIZES = {
	avatar: { width: 1000, height: 1000 },
	banner: { width: 1500, height: 500 },
} as const;

export async function encodeProfileImage(
	file: File,
	kind: keyof typeof SIZES
): Promise<EncodedProfileImage> {
	const bitmap = await createImageBitmap(file);
	const target = SIZES[kind];
	const ratio = target.width / target.height;
	const sw = bitmap.width / bitmap.height > ratio ? bitmap.height * ratio : bitmap.width;
	const sh = sw / ratio;
	const sx = (bitmap.width - sw) / 2;
	const sy = (bitmap.height - sh) / 2;
	const canvas = document.createElement('canvas');
	canvas.width = Math.round(Math.min(target.width, sw));
	canvas.height = Math.round(canvas.width / ratio);
	const context = canvas.getContext('2d');
	if (!context) throw new Error('canvas');
	context.drawImage(bitmap, sx, sy, sw, sh, 0, 0, canvas.width, canvas.height);
	bitmap.close();

	let quality = 0.92;
	let blob = await toBlob(canvas, quality);
	while (blob.size > LIMIT_BYTES && quality > 0.4) {
		quality -= 0.08;
		blob = await toBlob(canvas, quality);
	}
	const bytes = new Uint8Array(await blob.arrayBuffer());
	return {
		bytesBase64: toBase64(bytes),
		mimeType: 'image/jpeg',
		previewUrl: URL.createObjectURL(blob),
	};
}

function toBlob(canvas: HTMLCanvasElement, quality: number): Promise<Blob> {
	return new Promise((resolve, reject) => {
		canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('toBlob'))), 'image/jpeg', quality);
	});
}

function toBase64(bytes: Uint8Array): string {
	let binary = '';
	for (let index = 0; index < bytes.length; index += 0x8000) {
		binary += String.fromCharCode(...bytes.subarray(index, index + 0x8000));
	}
	return btoa(binary);
}
