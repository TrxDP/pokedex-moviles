package com.example.pokedex.presentation.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pokedex.R
import com.example.pokedex.model.Favorite
import com.example.pokedex.presentation.common.Formatters
import com.example.pokedex.presentation.common.UiEvent
import com.example.pokedex.presentation.common.components.EmptyState
import com.example.pokedex.presentation.common.components.ErrorState
import com.example.pokedex.presentation.common.components.LoadingIndicator
import com.example.pokedex.presentation.common.components.PokemonImage
import com.example.pokedex.presentation.common.toMessageRes
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onPokemonClick: (Int) -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Se recarga cada vez que la pantalla entra en composición (al volver del detalle, al cambiar de pestaña).
    LaunchedEffect(Unit) { viewModel.refresh() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is UiEvent.ShowMessage) {
                snackbarHostState.showSnackbar(context.getString(event.messageRes, *event.args.toTypedArray()))
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.favorites_title)) }) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                !state.hasLoaded && state.isLoading -> LoadingIndicator()
                !state.hasLoaded && state.error != null ->
                    ErrorState(message = stringResource(state.error!!.toMessageRes()), onRetry = viewModel::refresh)
                state.hasLoaded && state.favorites.isEmpty() ->
                    EmptyState(message = stringResource(R.string.favorites_empty))
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    if (state.isOffline) OfflineBanner(onRetry = viewModel::refresh)
                    FavoritesList(
                        favorites = state.favorites,
                        actionsEnabled = !state.isOffline,
                        onPokemonClick = onPokemonClick,
                        onEdit = viewModel::startEdit,
                        onDelete = viewModel::requestDelete,
                    )
                }
            }
            if (state.hasLoaded && state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }

    state.editing?.let { favorite ->
        EditFavoriteDialog(
            favorite = favorite,
            isSaving = state.isSaving,
            onDismiss = viewModel::cancelEdit,
            onSave = viewModel::saveEdit,
        )
    }

    state.pendingDelete?.let { favorite ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_message, Formatters.displayName(favorite.name))) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelDelete) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Aviso de que se muestran los favoritos guardados en el dispositivo (Room) por falta de conexión. */
@Composable
private fun OfflineBanner(onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.favorites_offline_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@Composable
private fun FavoritesList(
    favorites: List<Favorite>,
    actionsEnabled: Boolean,
    onPokemonClick: (Int) -> Unit,
    onEdit: (Favorite) -> Unit,
    onDelete: (Favorite) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(favorites, key = { it.pokemonId }) { favorite ->
            FavoriteItem(
                favorite = favorite,
                actionsEnabled = actionsEnabled,
                onClick = { onPokemonClick(favorite.pokemonId) },
                onEdit = { onEdit(favorite) },
                onDelete = { onDelete(favorite) },
            )
        }
    }
}

@Composable
private fun FavoriteItem(
    favorite: Favorite,
    actionsEnabled: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val displayName = Formatters.displayName(favorite.name)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PokemonImage(
                url = favorite.imageUrl,
                contentDescription = stringResource(R.string.pokemon_image, displayName),
                modifier = Modifier.size(72.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${Formatters.pokemonNumber(favorite.pokemonId)}  $displayName",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                favorite.nickname?.let {
                    Text(
                        text = stringResource(R.string.nickname_value, it),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                favorite.notes?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                favorite.createdAt?.let {
                    Text(
                        text = stringResource(R.string.added_on, DATE_FORMATTER.format(it)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column {
                IconButton(onClick = onEdit, enabled = actionsEnabled) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.favorite_edit))
                }
                IconButton(onClick = onDelete, enabled = actionsEnabled) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.favorite_delete),
                        tint = if (actionsEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

private val DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())
