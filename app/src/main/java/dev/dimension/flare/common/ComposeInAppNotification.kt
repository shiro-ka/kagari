package dev.dimension.flare.common

import androidx.annotation.StringRes
import dev.dimension.flare.R
import dev.dimension.flare.data.repository.LoginExpiredException
import dev.dimension.flare.ui.presenter.login.ReloginTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

internal sealed interface Notification {
    data class Progress(
        val percentage: Float,
        val upload: ComposeUploadProgress? = null,
    ) : Notification

    data class StringNotification(
        @param:StringRes
        @field:StringRes
        val messageId: Int,
        val success: Boolean,
        val args: List<Any> = emptyList(),
        val reloginTarget: ReloginTarget? = null,
        val detail: String? = null,
        val openDrafts: Boolean = false,
    ) : Notification
}

@Single(binds = [InAppNotification::class])
internal class ComposeInAppNotification :
    InAppNotification,
    ComposeUploadNotification {
    private val _source = MutableStateFlow(Event<Notification>(null, initialHandled = true))
    val source
        get() = _source.asStateFlow()
    private var lastProgress: Notification.Progress? = null

    override fun onProgress(
        message: Message,
        progress: Int,
        total: Int,
    ) {
        val percentage = if (total > 0) (progress.toFloat() / total).coerceIn(0f, 1f) else 0f
        val previous = lastProgress
        showProgress(
            if (previous == null || progress == 0) {
                Notification.Progress(percentage)
            } else {
                previous.copy(percentage = maxOf(previous.percentage, percentage))
            },
        )
    }

    override fun onComposeUpload(progress: ComposeUploadProgress) {
        val previous = lastProgress
        showProgress(
            Notification.Progress(
                percentage = maxOf(previous?.percentage ?: 0f, progress.fraction),
                upload = progress,
            ),
        )
    }

    private fun showProgress(progress: Notification.Progress) {
        lastProgress = progress
        _source.value = Event(progress)
    }

    override fun onSuccess(message: Message) {
        lastProgress = null
        _source.value = Event(Notification.StringNotification(message.successTitle, success = true))
    }

    fun message(
        @StringRes messageId: Int,
    ) {
        lastProgress = null
        _source.value = Event(Notification.StringNotification(messageId, success = true))
    }

    override fun onError(
        message: Message,
        throwable: Throwable,
    ) {
        lastProgress = null
        _source.value =
            Event(
                Notification.StringNotification(
                    message.errorTitle,
                    success = false,
                    args =
                        listOfNotNull(
                            if (throwable is LoginExpiredException) {
                                throwable.accountKey
                            } else {
                                null
                            },
                        ),
                    reloginTarget =
                        if (throwable is LoginExpiredException) {
                            ReloginTarget(
                                accountKey = throwable.accountKey,
                                platformId = throwable.platformId,
                            )
                        } else {
                            null
                        },
                    detail = if (message == Message.Compose) throwable.composeFailureDetail() else null,
                    openDrafts = message == Message.Compose && throwable !is LoginExpiredException,
                ),
            )
    }
}

private val Message.successTitle
    get() =
        when (this) {
            Message.Compose -> R.string.compose_notification_success
            Message.LoginExpired -> R.string.notification_login_expired
            Message.Plugin -> R.string.plugin_operation_failed
        }

private val Message.errorTitle
    get() =
        when (this) {
            Message.Compose -> R.string.compose_notification_error
            Message.LoginExpired -> R.string.notification_login_expired
            Message.Plugin -> R.string.plugin_operation_failed
        }

private fun Throwable.composeFailureDetail(): String? =
    message
        ?.lineSequence()
        ?.firstOrNull { it.isNotBlank() }
        ?.trim()
        ?.take(COMPOSE_FAILURE_DETAIL_LIMIT)

private const val COMPOSE_FAILURE_DETAIL_LIMIT = 200
