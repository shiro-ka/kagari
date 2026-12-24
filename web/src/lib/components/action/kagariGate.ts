import { m } from '$lib/paraglide/messages.js';

export type KagariGateSome = {
	type: 'some';
	followers: boolean;
	following: boolean;
	mentioned: boolean;
	lists: string[];
};

export type KagariGateReply = { type: 'anyone' } | { type: 'nobody' } | KagariGateSome;

export type KagariGateListItem = { uri: string; name: string };

export const KAGARI_GATE_MAX_RULES = 5;

export const kagariGateEmptySome: KagariGateSome = {
	type: 'some',
	followers: false,
	following: false,
	mentioned: false,
	lists: [],
};

export function kagariGateSomeIsEmpty(reply: KagariGateSome): boolean {
	return !reply.followers && !reply.following && !reply.mentioned && reply.lists.length === 0;
}

export function kagariGateRuleCount(reply: KagariGateSome): number {
	return [reply.followers, reply.following, reply.mentioned].filter(Boolean).length + reply.lists.length;
}

export function kagariGateRestricted(reply: KagariGateReply): boolean {
	return reply.type === 'nobody' || (reply.type === 'some' && !kagariGateSomeIsEmpty(reply));
}

export function kagariGateSummary(reply: KagariGateReply): string {
	if (reply.type === 'nobody') return m.kagariGateNobody();
	if (reply.type === 'anyone' || kagariGateSomeIsEmpty(reply)) return m.kagariGateAnyone();
	const parts: string[] = [];
	if (reply.followers) parts.push(m.kagariGateSummaryFollowers());
	if (reply.following) parts.push(m.kagariGateSummaryFollowing());
	if (reply.mentioned) parts.push(m.kagariGateSummaryMentioned());
	if (reply.lists.length > 0) parts.push(m.kagariGateSummaryLists({ count: reply.lists.length }));
	return parts.join(m.kagariGateSummarySeparator());
}
