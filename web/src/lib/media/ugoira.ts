export type UgoiraFrameSource = {
	url: string;
	delayMillis: number;
};

type ZipEntry = {
	method: number;
	compressedSize: number;
	localHeaderOffset: number;
};

function readEntries(bytes: Uint8Array): Map<string, ZipEntry> {
	const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
	let end = -1;
	for (let offset = bytes.length - 22; offset >= Math.max(0, bytes.length - 65_557); offset--) {
		if (view.getUint32(offset, true) === 0x06054b50) {
			end = offset;
			break;
		}
	}
	if (end < 0) throw new Error('zip: end of central directory not found');
	const count = view.getUint16(end + 10, true);
	let offset = view.getUint32(end + 16, true);
	const decoder = new TextDecoder();
	const entries = new Map<string, ZipEntry>();
	for (let index = 0; index < count; index++) {
		if (view.getUint32(offset, true) !== 0x02014b50) throw new Error('zip: broken central directory');
		const nameLength = view.getUint16(offset + 28, true);
		const extraLength = view.getUint16(offset + 30, true);
		const commentLength = view.getUint16(offset + 32, true);
		const name = decoder.decode(bytes.subarray(offset + 46, offset + 46 + nameLength));
		entries.set(name, {
			method: view.getUint16(offset + 10, true),
			compressedSize: view.getUint32(offset + 20, true),
			localHeaderOffset: view.getUint32(offset + 42, true),
		});
		offset += 46 + nameLength + extraLength + commentLength;
	}
	return entries;
}

async function readEntry(bytes: Uint8Array, entry: ZipEntry): Promise<Uint8Array<ArrayBuffer>> {
	const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
	const header = entry.localHeaderOffset;
	if (view.getUint32(header, true) !== 0x04034b50) throw new Error('zip: broken local header');
	const start = header + 30 + view.getUint16(header + 26, true) + view.getUint16(header + 28, true);
	const data = bytes.slice(start, start + entry.compressedSize);
	if (entry.method === 0) return data;
	if (entry.method !== 8) throw new Error(`zip: unsupported method ${entry.method}`);
	const stream = new Blob([data]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
	return new Uint8Array(await new Response(stream).arrayBuffer());
}

function imageType(file: string): string {
	const extension = file.split('.').pop()?.toLowerCase();
	if (extension === 'png') return 'image/png';
	if (extension === 'gif') return 'image/gif';
	return 'image/jpeg';
}

export async function loadUgoiraFrames(
	zipUrl: string,
	frames: { file: string; delayMillis: number }[],
	signal: AbortSignal
): Promise<UgoiraFrameSource[]> {
	const response = await fetch(zipUrl, { signal });
	if (!response.ok) throw new Error(`ugoira: ${response.status}`);
	const bytes = new Uint8Array(await response.arrayBuffer());
	const entries = readEntries(bytes);
	const sources: UgoiraFrameSource[] = [];
	try {
		for (const frame of frames) {
			signal.throwIfAborted();
			const entry = entries.get(frame.file);
			if (!entry) throw new Error(`ugoira: missing ${frame.file}`);
			const data = await readEntry(bytes, entry);
			sources.push({
				url: URL.createObjectURL(new Blob([data], { type: imageType(frame.file) })),
				delayMillis: frame.delayMillis,
			});
		}
	} catch (error) {
		releaseUgoiraFrames(sources);
		throw error;
	}
	return sources;
}

export function releaseUgoiraFrames(sources: UgoiraFrameSource[]) {
	for (const source of sources) URL.revokeObjectURL(source.url);
}
