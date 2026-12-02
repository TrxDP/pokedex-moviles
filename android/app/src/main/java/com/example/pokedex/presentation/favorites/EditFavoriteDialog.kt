package com.example.pokedex.presentation.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.pokedex.R
import com.example.pokedex.model.Favorite
import com.example.pokedex.presentation.common.Formatters

/** Límites del backend (contrato C.6). */
const val NICKNAME_MAX_LENGTH = 50
const val NOTES_MAX_LENGTH = 500

/** Diálogo para editar apodo y notas de un favorito. */
@Composable
fun EditFavoriteDialog(
    favorite: Favorite,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (nickname: String, notes: String) -> Unit,
) {
    var nickname by rememberSaveable(favorite.pokemonId) { mutableStateOf(favorite.nickname.orEmpty()) }
    var notes by rememberSaveable(favorite.pokemonId) { mutableStateOf(favorite.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.edit_favorite_title, Formatters.displayName(favorite.name))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= NICKNAME_MAX_LENGTH) nickname = it },
                    label = { Text(stringResource(R.string.nickname_label)) },
                    supportingText = { Text(stringResource(R.string.char_counter, nickname.length, NICKNAME_MAX_LENGTH)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= NOTES_MAX_LENGTH) notes = it },
                    label = { Text(stringResource(R.string.notes_label)) },
                    supportingText = { Text(stringResource(R.string.char_counter, notes.length, NOTES_MAX_LENGTH)) },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(nickname, notes) }, enabled = !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text(stringResource(R.string.cancel)) }
        },
    )
}
