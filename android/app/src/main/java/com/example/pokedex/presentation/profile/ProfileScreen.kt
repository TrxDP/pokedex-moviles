package com.example.pokedex.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pokedex.BuildConfig
import com.example.pokedex.R
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.pokedex.presentation.auth.AuthValidators
import com.example.pokedex.presentation.auth.message
import com.example.pokedex.presentation.common.toMessageRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val nicknameEdit by viewModel.nicknameEdit.collectAsStateWithLifecycle()
    val unknown = stringResource(R.string.unknown_value)

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.profile_title)) }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val initial = user?.displayLabel?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(text = user?.displayLabel ?: unknown, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = viewModel::startEditNickname) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.profile_edit_nickname), modifier = Modifier.padding(start = 6.dp))
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow(stringResource(R.string.profile_nickname), user?.nickname?.takeIf { it.isNotBlank() } ?: stringResource(R.string.profile_nickname_missing))
                    HorizontalDivider()
                    InfoRow(stringResource(R.string.profile_email), user?.email ?: unknown)
                    HorizontalDivider()
                    InfoRow(stringResource(R.string.profile_uid), user?.uid ?: unknown)
                    HorizontalDivider()
                    InfoRow(stringResource(R.string.profile_server), BuildConfig.BACKEND_BASE_URL)
                    HorizontalDivider()
                    InfoRow(stringResource(R.string.profile_version), BuildConfig.VERSION_NAME)
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.profile_team), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.team_member_1), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.team_member_2), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(R.string.profile_course),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            OutlinedButton(
                onClick = viewModel::signOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Text(stringResource(R.string.sign_out), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    if (nicknameEdit.isOpen) {
        EditNicknameDialog(
            state = nicknameEdit,
            onValueChange = viewModel::onNicknameInputChange,
            onSave = viewModel::saveNickname,
            onDismiss = viewModel::cancelEditNickname,
        )
    }
}

/** Diálogo para cambiar el nick (se guarda en el perfil de Firebase). */
@Composable
private fun EditNicknameDialog(
    state: NicknameEditState,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit_nickname)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = onValueChange,
                    label = { Text(stringResource(R.string.nickname_field_label)) },
                    isError = state.error != null,
                    supportingText = {
                        Text(
                            state.error?.message()
                                ?: stringResource(R.string.char_counter, state.input.length, AuthValidators.NICKNAME_MAX_LENGTH),
                        )
                    },
                    singleLine = true,
                    enabled = !state.isSaving,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                state.saveError?.let {
                    Text(stringResource(it.toMessageRes()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !state.isSaving) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.save))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !state.isSaving) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
