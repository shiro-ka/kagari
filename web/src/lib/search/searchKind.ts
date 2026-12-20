import { m } from '$lib/paraglide/messages.js';

export type KagariSearchKindName = 'Posts' | 'Top' | 'Latest' | 'Users' | 'Media' | 'Oldest' | 'Popular';

export function kagariSearchKindLabel(kind: KagariSearchKindName): string {
	switch (kind) {
		case 'Posts':
			return m.kagariSearchKindPosts();
		case 'Top':
			return m.kagariSearchKindTop();
		case 'Latest':
			return m.kagariSearchKindLatest();
		case 'Users':
			return m.kagariSearchKindUsers();
		case 'Media':
			return m.kagariSearchKindMedia();
		case 'Oldest':
			return m.kagariSearchKindOldest();
		case 'Popular':
			return m.kagariSearchKindPopular();
	}
}
