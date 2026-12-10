package dev.dimension.flare.common

import android.content.Context
import androidx.core.content.edit
import dev.dimension.flare.data.datasource.microblog.KagariPushSource
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinGet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.UnifiedPush
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage

internal object KagariPush {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun enabled(context: Context): Boolean = KagariNotificationPolling.prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        KagariNotificationPolling.prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
        sync(context)
    }

    fun sync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            mutex.withLock {
                try {
                    syncNow(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    private suspend fun syncNow(context: Context) {
        val prefs = KagariNotificationPolling.prefs(context)
        val sources = pushSources()
        val registered = prefs.getStringSet(KEY_REGISTERED, emptySet()).orEmpty()
        val active = enabled(context) && UnifiedPush.getSavedDistributor(context) != null
        val wanted = if (active) sources.keys else emptySet()
        (registered - wanted).forEach { instance ->
            UnifiedPush.unregister(context, instance)
            sources[instance]?.let { source ->
                try {
                    source.kagariUnsubscribePush()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
        wanted.forEach { instance ->
            UnifiedPush.register(
                context,
                instance,
                MESSAGE_FOR_DISTRIBUTOR,
                sources.getValue(instance).kagariPushServerKey(),
            )
        }
        prefs.edit { putStringSet(KEY_REGISTERED, wanted) }
    }

    internal fun subscribe(
        instance: String,
        endpoint: String,
        publicKey: String,
        auth: String,
    ) {
        scope.launch {
            try {
                pushSources()[instance]?.kagariSubscribePush(
                    endpoint = endpoint,
                    publicKey = publicKey,
                    auth = auth,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    internal fun forget(
        context: Context,
        instance: String,
    ) {
        val prefs = KagariNotificationPolling.prefs(context)
        val registered = prefs.getStringSet(KEY_REGISTERED, emptySet()).orEmpty()
        prefs.edit { putStringSet(KEY_REGISTERED, registered - instance) }
    }

    private suspend fun pushSources(): Map<String, KagariPushSource> =
        koinGet<AccountService>()
            .allAccountServicesFlow()
            .first()
            .mapNotNull { account ->
                (account.dataSource as? KagariPushSource)?.let { account.accountKey.toString() to it }
            }.toMap()

    private const val KEY_ENABLED = "push_enabled"
    private const val KEY_REGISTERED = "push_registered"
    private const val MESSAGE_FOR_DISTRIBUTOR = "kagari"
}

internal class KagariPushService : PushService() {
    override fun onNewEndpoint(
        endpoint: PushEndpoint,
        instance: String,
    ) {
        val keys = endpoint.pubKeySet ?: return
        KagariPush.subscribe(
            instance = instance,
            endpoint = endpoint.url,
            publicKey = keys.pubKey,
            auth = keys.auth,
        )
    }

    override fun onMessage(
        message: PushMessage,
        instance: String,
    ) {
        KagariNotificationPolling.checkNow(applicationContext)
    }

    override fun onRegistrationFailed(
        reason: FailedReason,
        instance: String,
    ) {
        KagariPush.forget(applicationContext, instance)
    }

    override fun onUnregistered(instance: String) {
        KagariPush.forget(applicationContext, instance)
    }
}
