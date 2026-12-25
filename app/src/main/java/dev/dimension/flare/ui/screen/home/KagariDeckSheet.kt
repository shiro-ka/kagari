package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Check
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.Trash
import dev.dimension.flare.R
import dev.dimension.flare.data.model.KagariDeckButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.presenter.home.UiKagariDeck
import kotlinx.collections.immutable.ImmutableList

internal fun KagariDeckButton.kagariShows(deckCount: Int): Boolean =
    when (this) {
        KagariDeckButton.Auto -> deckCount >= 2
        KagariDeckButton.Always -> deckCount >= 1
        KagariDeckButton.Never -> false
    }

internal fun ImmutableList<UiKagariDeck>.kagariNextDeckId(): String? {
    if (size < 2) return null
    val index = indexOfFirst { it.active }
    return get((index + 1).mod(size)).id
}

private sealed interface DeckEditing {
    data object None : DeckEditing

    data object Adding : DeckEditing

    data class Renaming(
        val id: String,
    ) : DeckEditing

    data class Deleting(
        val id: String,
    ) : DeckEditing
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KagariDeckSheet(
    decks: ImmutableList<UiKagariDeck>,
    onDismiss: () -> Unit,
    onSwitch: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onRemove: (String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        KagariDeckList(
            decks = decks,
            onSwitch = {
                onSwitch(it)
                onDismiss()
            },
            onAdd = onAdd,
            onRename = onRename,
            onRemove = onRemove,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

@Composable
internal fun KagariDeckList(
    decks: ImmutableList<UiKagariDeck>,
    onSwitch: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    var editing by remember { mutableStateOf<DeckEditing>(DeckEditing.None) }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
    ) {
        if (showTitle) {
            Text(
                text = stringResource(R.string.kagari_deck_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        decks.forEachIndexed { index, deck ->
            val current = editing
            if (current is DeckEditing.Renaming && current.id == deck.id) {
                DeckNameField(
                    initial = deck.name,
                    onCancel = { editing = DeckEditing.None },
                    onSave = {
                        onRename(deck.id, it)
                        editing = DeckEditing.None
                    },
                )
            } else {
                DeckRow(
                    deck = deck,
                    name = deck.name.ifBlank { stringResource(R.string.kagari_deck_default_name, index + 1) },
                    canDelete = decks.size > 1,
                    deleting = current is DeckEditing.Deleting && current.id == deck.id,
                    onClick = {
                        editing = DeckEditing.None
                        if (!deck.active) onSwitch(deck.id)
                    },
                    onRename = { editing = DeckEditing.Renaming(deck.id) },
                    onDelete = {
                        if (current is DeckEditing.Deleting && current.id == deck.id) {
                            onRemove(deck.id)
                            editing = DeckEditing.None
                        } else {
                            editing = DeckEditing.Deleting(deck.id)
                        }
                    },
                )
            }
        }
        if (editing == DeckEditing.Adding) {
            val defaultName = stringResource(R.string.kagari_deck_default_name, decks.size + 1)
            DeckNameField(
                initial = defaultName,
                onCancel = { editing = DeckEditing.None },
                onSave = {
                    onAdd(if (it == defaultName) "" else it)
                    editing = DeckEditing.None
                },
            )
        } else {
            OutlinedButton(
                onClick = { editing = DeckEditing.Adding },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                FAIcon(
                    imageVector = FontAwesomeIcons.Solid.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.kagari_deck_add))
            }
        }
    }
}

@Composable
private fun DeckRow(
    deck: UiKagariDeck,
    name: String,
    canDelete: Boolean,
    deleting: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp)
                .clip(MaterialTheme.shapes.large)
                .background(if (deck.active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(4.dp))
        if (deck.active) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.Check,
                contentDescription = stringResource(R.string.kagari_deck_active),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Spacer(Modifier.width(16.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.kagari_deck_columns, deck.columnCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRename) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.Pen,
                contentDescription = stringResource(R.string.kagari_deck_rename),
                modifier = Modifier.size(16.dp),
            )
        }
        if (canDelete) {
            if (deleting) {
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(R.string.kagari_deck_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                IconButton(onClick = onDelete) {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.Trash,
                        contentDescription = stringResource(R.string.kagari_deck_delete),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckNameField(
    initial: String,
    onCancel: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    val focusRequester = remember { FocusRequester() }
    val save = {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) onSave(trimmed)
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text(stringResource(R.string.kagari_deck_name_placeholder)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(android.R.string.cancel))
            }
            Button(onClick = save, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.kagari_deck_save))
            }
        }
    }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
