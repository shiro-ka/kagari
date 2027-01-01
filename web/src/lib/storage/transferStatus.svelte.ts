export const transferStatus = $state({
	message: null as string | null,
	error: null as string | null,
	importing: false,
});

export function clearTransferStatus(): void {
	transferStatus.message = null;
	transferStatus.error = null;
}
