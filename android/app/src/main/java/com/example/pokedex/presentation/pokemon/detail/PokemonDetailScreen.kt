package com.example.pokedex.presentation.pokemon.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pokedex.R
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.model.PokemonStat
import com.example.pokedex.presentation.common.Formatters
import com.example.pokedex.presentation.common.UiEvent
import com.example.pokedex.presentation.common.components.ErrorState
import com.example.pokedex.presentation.common.components.LoadingIndicator
import com.example.pokedex.presentation.common.components.PokemonImage
import com.example.pokedex.presentation.common.components.TypeChip
import com.example.pokedex.presentation.common.statLabelRes
import com.example.pokedex.presentation.common.toMessageRes
import com.example.pokedex.presentation.theme.typeColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonDetailScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: PokemonDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is UiEvent.ShowMessage) {
                snackbarHostState.showSnackbar(context.getString(event.messageRes, *event.args.toTypedArray()))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Formatters.pokemonNumber(state.pokemonId)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = { FavoriteAction(state, onClick = viewModel::onFavoriteClick) },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val content = state.content) {
                DetailContent.Loading -> LoadingIndicator()
                is DetailContent.Error ->
                    ErrorState(message = stringResource(content.error.toMessageRes()), onRetry = viewModel::loadDetail)
                is DetailContent.Success -> PokemonDetailContent(content.pokemon)
            }
        }
    }
}

@Composable
private fun FavoriteAction(state: PokemonDetailUiState, onClick: () -> Unit) {
    when {
        state.isTogglingFavorite || state.favoriteStatus == FavoriteStatus.LOADING ->
            CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
        state.favoriteStatus == FavoriteStatus.ERROR -> IconButton(onClick = onClick) {
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.favorite_status_error))
        }
        else -> {
            val isFavorite = state.favoriteStatus == FavoriteStatus.FAVORITE
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PokemonDetailContent(pokemon: PokemonDetail) {
    val displayName = Formatters.displayName(pokemon.name)
    val mainColor = typeColor(pokemon.types.firstOrNull() ?: "")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Brush.verticalGradient(listOf(mainColor.copy(alpha = 0.55f), mainColor.copy(alpha = 0.05f)))),
            contentAlignment = Alignment.Center,
        ) {
            PokemonImage(
                url = pokemon.imageUrl,
                contentDescription = stringResource(R.string.pokemon_image, displayName),
                modifier = Modifier.size(220.dp),
            )
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = Formatters.pokemonNumber(pokemon.id),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = displayName, style = MaterialTheme.typography.headlineLarge)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pokemon.types.forEach { TypeChip(type = it) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                InfoCard(stringResource(R.string.height), stringResource(R.string.height_value, pokemon.heightMeters), Modifier.weight(1f))
                InfoCard(stringResource(R.string.weight), stringResource(R.string.weight_value, pokemon.weightKilograms), Modifier.weight(1f))
                InfoCard(
                    stringResource(R.string.base_experience),
                    pokemon.baseExperience?.toString() ?: stringResource(R.string.unknown_value),
                    Modifier.weight(1f),
                )
            }

            if (pokemon.abilities.isNotEmpty()) {
                // `map` es inline, por eso se puede llamar a stringResource dentro.
                val abilityNames = pokemon.abilities.map { ability ->
                    val name = Formatters.displayName(ability.name)
                    if (ability.hidden) stringResource(R.string.ability_hidden, name) else name
                }
                Text(stringResource(R.string.abilities), style = MaterialTheme.typography.titleMedium)
                Text(text = abilityNames.joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
            }

            Text(stringResource(R.string.base_stats), style = MaterialTheme.typography.titleMedium)
            pokemon.stats.forEach { StatRow(it, barColor = mainColor) }
        }
    }
}

@Composable
private fun InfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatRow(stat: PokemonStat, barColor: Color) {
    val label = statLabelRes(stat.name)?.let { stringResource(it) } ?: Formatters.displayName(stat.name)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(88.dp))
        Text(
            text = stat.baseStat.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(40.dp),
        )
        LinearProgressIndicator(
            progress = { (stat.baseStat / MAX_BASE_STAT).coerceIn(0f, 1f) },
            color = barColor,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
    }
}

/** Referencia máxima para las barras de estadísticas. */
private const val MAX_BASE_STAT = 255f
