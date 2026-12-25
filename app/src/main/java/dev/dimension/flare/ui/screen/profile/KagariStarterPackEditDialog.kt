package dev.dimension.flare.ui.screen.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.common.graphemeCount

@Composable
internal fun KagariStarterPackEditDialog(
    title: String,
    confirmText: String,
    saving: Boolean,
    onConfirm: (name: String, description: String?) -> Unit,
    onDismissRequest: () -> Unit,
    initialName: String = "",
    initialDescription: String = "",
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.graphemeCount() <= KAGARI_STARTER_PACK_NAME_LIMIT) name = it },
                    label = { Text(stringResource(R.string.kagari_starter_pack_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.graphemeCount() <= KAGARI_STARTER_PACK_DESCRIPTION_LIMIT) description = it },
                    label = { Text(stringResource(R.string.kagari_starter_pack_description)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !saving,
                onClick = { onConfirm(name.trim(), description.trim().takeIf { it.isNotEmpty() }) },
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

private const val KAGARI_STARTER_PACK_NAME_LIMIT = 50
private const val KAGARI_STARTER_PACK_DESCRIPTION_LIMIT = 300
