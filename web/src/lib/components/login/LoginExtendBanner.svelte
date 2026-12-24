<script lang="ts">
	import { appHref } from '$lib/routing';
	import { m } from '$lib/paraglide/messages.js';
	import { useRetainedPresenter } from '$lib/presenter/presenterStore.svelte';
	import {
		createBlueskyLoginExtendPresenterController,
		type BlueskyLoginExtendAccount
	} from '@flare/web-presenters/blueskyLoginExtend.svelte';

	const loginExtend = useRetainedPresenter(
		'home:bluesky-login-extend',
		() => createBlueskyLoginExtendPresenterController(),
		{ ttlMs: Infinity }
	);

	function message(account: BlueskyLoginExtendAccount): string {
		return account.daysLeft > 0
			? m.kagariLoginExtendDaysLeft({ label: account.label, count: account.daysLeft })
			: m.kagariLoginExtendExpired({ label: account.label });
	}

	function extendHref(account: BlueskyLoginExtendAccount): string {
		const params = new URLSearchParams({
			host: account.accountKey.host,
			method: 'OAuth',
			account: account.accountKey.id
		});
		return appHref(`/login?${params.toString()}`);
	}
</script>

<section class="login-extend">
	{#each loginExtend.accounts as account (`${account.accountKey.id}@${account.accountKey.host}`)}
		<div class="login-extend-row rounded-box border border-kagari-line bg-base-100">
			<span class="login-extend-message">{message(account)}</span>
			<a class="btn btn-primary btn-sm rounded-box" href={extendHref(account)}>
				{m.kagariLoginExtendButton()}
			</a>
		</div>
	{/each}
</section>

<style>
	.login-extend {
		display: grid;
		gap: 0.5rem;
		min-width: 0;
	}

	.login-extend-row {
		display: flex;
		align-items: center;
		gap: 0.75rem;
		margin-inline: 0.75rem;
		padding: 0.6rem 0.75rem;
	}

	.login-extend-row:first-child {
		margin-top: 0.5rem;
	}

	.login-extend-row:last-child {
		margin-bottom: 0.5rem;
	}

	.login-extend-message {
		flex: 1 1 auto;
		min-width: 0;
		font-size: 0.88rem;
		line-height: 1.4;
	}
</style>
