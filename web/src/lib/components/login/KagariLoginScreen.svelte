<script lang="ts">
	import { appHref } from '$lib/routing';
	import FaIcon from '$lib/components/FaIcon.svelte';
	import { m } from '$lib/paraglide/messages.js';
</script>

<section class="kagari-login">
	<a
		class="kagari-login-settings btn btn-ghost btn-square rounded-box"
		href={appHref('/settings')}
		aria-label={m.settingsTitle()}
		title={m.settingsTitle()}
	>
		<FaIcon name="Settings" size={18} />
	</a>
	<div class="kagari-login-body">
		<h1 class="kagari-login-name">kagari</h1>
		<a class="btn btn-primary rounded-box" href={appHref('/login')}>{m.loginButton()}</a>
	</div>
</section>

<style>
	.kagari-login {
		position: relative;
		display: grid;
		min-height: 100vh;
		place-items: center;
		background: var(--color-base-100);
	}

	.kagari-login-settings {
		position: absolute;
		top: 0.5rem;
		right: 0.5rem;
		color: color-mix(in oklab, var(--color-base-content) 64%, transparent);
	}

	.kagari-login-body {
		display: grid;
		justify-items: center;
		gap: 1.5rem;
	}

	.kagari-login-name {
		font-size: 1.75rem;
		font-weight: 400;
	}
</style>
