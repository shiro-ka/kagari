const segmenter = new Intl.Segmenter(undefined, { granularity: 'grapheme' });

export function graphemeCount(value: string): number {
	let count = 0;
	for (const _ of segmenter.segment(value)) count += 1;
	return count;
}
