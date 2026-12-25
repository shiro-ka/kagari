package dev.dimension.flare.ui.screen.profile

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.dimension.flare.R
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.screen.status.action.KagariReportDialog

@Composable
internal fun KagariReportUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    if (accountType == null) {
        KagariReportUserUnsupportedDialog(onBack = onBack)
        return
    }
    KagariReportDialog(
        accountType = accountType,
        userKey = userKey,
        onBack = onBack,
        fallback = { KagariReportUserUnsupportedDialog(onBack = onBack) },
    )
}

@Composable
private fun KagariReportUserUnsupportedDialog(onBack: () -> Unit) {
    AlertDialog(
        onDismissRequest = onBack,
        title = { Text(text = stringResource(id = R.string.report_user_title)) },
        text = { Text(text = stringResource(id = R.string.kagari_report_user_unsupported)) },
        confirmButton = {
            TextButton(onClick = onBack) {
                Text(text = stringResource(id = android.R.string.ok))
            }
        },
    )
}
