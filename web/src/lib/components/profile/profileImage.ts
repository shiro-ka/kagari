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

export type ProfileImageKind = keyof typeof SIZES;

export type CropRect = { x: number; y: number; width: number; height: number };

export function profileImageAspect(kind: ProfileImageKind): number {
	return SIZES[kind].width / SIZES[kind].height;
}

export function centerCrop(bitmap: ImageBitmap, kind: ProfileImageKind): CropRect {
	const ratio = profileImageAspect(kind);
	const width = bitmap.width / bitmap.height > ratio ? bitmap.height * ratio : bitmap.width;
	const height = width / ratio;
	return { x: (bitmap.width - width) / 2, y: (bitmap.height - height) / 2, width, height };
}

export async function encodeProfileImage(
	bitmap: ImageBitmap,
	kind: ProfileImageKind,
	crop: CropRect = centerCrop(bitmap, kind)
): Promise<EncodedProfileImage> {
	const ratio = profileImageAspect(kind);
	const canvas = document.createElement('canvas');
	canvas.width = Math.max(1, Math.round(Math.min(SIZES[kind].width, crop.width)));
	canvas.height = Math.max(1, Math.round(canvas.width / ratio));
	const context = canvas.getContext('2d');
	if (!context) throw new Error('canvas');
	context.fillStyle = '#ffffff';
	context.fillRect(0, 0, canvas.width, canvas.height);
	context.drawImage(bitmap, crop.x, crop.y, crop.width, crop.height, 0, 0, canvas.width, canvas.height);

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
