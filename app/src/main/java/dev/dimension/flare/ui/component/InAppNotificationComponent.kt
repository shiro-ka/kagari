package dev.dimension.flare.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.CircleCheck
import compose.icons.fontawesomeicons.solid.CircleExclamation
import dev.dimension.flare.R
import dev.dimension.flare.common.ComposeInAppNotification
import dev.dimension.flare.common.Notification
import dev.dimension.flare.ui.presenter.login.ReloginTarget
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun InAppNotificationComponent(
    modifier: Modifier = Modifier,
    notification: ComposeInAppNotification = koinInject(),
    onRelogin: (ReloginTarget) -> Unit = {},
    onOpenDrafts: () -> Unit = {},
) {
    val source by notification.source.collectAsState()
    val content = remember(source) { source.getContentIfNotHandled() }

    content?.let {
        when (it) {
            is Notification.Progress -> {
                ComposeProgressNotification(
                    progress = it,
                    modifier = modifier,
                )
            }

            is Notification.StringNotification -> {
                var showNotification by remember { mutableStateOf(false) }
                var showText by remember { mutableStateOf(false) }
                LaunchedEffect(source) {
                    showNotification = true
                    delay(500.milliseconds)
                    showText = true
                    delay(if (it.detail != null || it.openDrafts) 6.seconds else 3.seconds)
                    showText = false
                    delay(1.seconds)
                    showNotification = false
                }
                AnimatedVisibility(
                    showNotification,
                    modifier =
                        modifier
                            .systemBarsPadding()
                            .padding(horizontal = screenHorizontalPadding),
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    Glassify(
                        shape = RoundedCornerShape(50),
                        shadowElevation = 8.dp,
                        tonalElevation = 8.dp,
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .clickable {
                                        showText = false
                                        showNotification = false
                                    }.padding(12.dp)
                                    .animateContentSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (it.success) {
                                FAIcon(
                                    FontAwesomeIcons.Solid.CircleCheck,
                                    contentDescription = stringResource(R.string.notification_success),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                FAIcon(
                                    FontAwesomeIcons.Solid.CircleExclamation,
                                    contentDescription = stringResource(R.string.notification_error),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                            AnimatedVisibility(showText) {
                                Row {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(stringResource(it.messageId, *it.args.toTypedArray()))
                                        it.detail?.let { detail ->
                                            Text(
                                                detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (it.openDrafts) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextButton(
                                            onClick = {
                                                showText = false
                                                showNotification = false
                                                onOpenDrafts()
                                            },
                                        ) {
                                            Text(stringResource(R.string.compose_notification_open_drafts))
                                        }
                                    }
                                    it.reloginTarget?.let { target ->
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextButton(
                                            onClick = {
                                                showText = false
                                                showNotification = false
                                                onRelogin(target)
                                            },
                                        ) {
                                            Text(stringResource(R.string.login_expired_relogin))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeProgressNotification(
    progress: Notification.Progress,
    modifier: Modifier = Modifier,
) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val percentage by animateFloatAsState(progress.percentage)
    val upload = progress.upload
    val label =
        when {
            upload == null -> {
                stringResource(R.string.compose_notification_progress)
            }

            upload.processing -> {
                stringResource(R.string.compose_notification_processing_video)
            }

            upload.video -> {
                stringResource(R.string.compose_notification_uploading_video)
            }

            else -> {
                stringResource(
                    R.string.compose_notification_uploading_image,
                    (upload.mediaIndex + 1).coerceIn(1, upload.mediaCount.coerceAtLeast(1)),
                    upload.mediaCount,
                )
            }
        }
    AnimatedVisibility(
        visibleState = visible,
        modifier =
            modifier
                .systemBarsPadding()
                .padding(horizontal = screenHorizontalPadding),
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
    ) {
        Glassify(
            shape = RoundedCornerShape(50),
            shadowElevation = 8.dp,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .width(ComposeProgressWidth)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "${(percentage * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { percentage },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private val ComposeProgressWidth = 260.dp
