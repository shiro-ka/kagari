export function coversSensitiveMedia(
	post: { kagariLabelSensitive: boolean; kagariLabelWarnOnly: boolean },
	showSensitiveContent: boolean,
	showWarnedLabels: boolean
): boolean {
	return (
		!showSensitiveContent ||
		(post.kagariLabelSensitive && !(showWarnedLabels && post.kagariLabelWarnOnly))
	);
}
