package com.example.pokedex.presentation.battle

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pokedex.R
import com.example.pokedex.battle.TypeEffectiveness
import com.example.pokedex.presentation.common.components.PokemonImage
import com.example.pokedex.presentation.common.components.TypeChip
import com.example.pokedex.presentation.common.toMessageRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BattleScreen(
    onOpenHistory: () -> Unit,
    viewModel: BattleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.battle_title)) },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.battle_history_open))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FighterPanel(
                    title = stringResource(R.string.player_1),
                    fighter = state.left,
                    enabled = !state.isFighting,
                    isWinner = state.winnerSide == BattleSide.LEFT,
                    onInputChange = { viewModel.onInputChange(BattleSide.LEFT, it) },
                    onLoad = { viewModel.load(BattleSide.LEFT) },
                    onRandom = { viewModel.loadRandom(BattleSide.LEFT) },
                    modifier = Modifier.weight(1f),
                )
                FighterPanel(
                    title = stringResource(R.string.player_2),
                    fighter = state.right,
                    enabled = !state.isFighting,
                    isWinner = state.winnerSide == BattleSide.RIGHT,
                    onInputChange = { viewModel.onInputChange(BattleSide.RIGHT, it) },
                    onLoad = { viewModel.load(BattleSide.RIGHT) },
                    onRandom = { viewModel.loadRandom(BattleSide.RIGHT) },
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = viewModel::fight,
                enabled = state.canFight,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(if (state.isFighting) R.string.battle_fighting else R.string.battle_fight))
            }

            state.winner?.let {
                Text(
                    text = stringResource(R.string.battle_winner_banner, it),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            BattleLog(log = state.log, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FighterPanel(
    title: String,
    fighter: FighterUiState,
    enabled: Boolean,
    isWinner: Boolean,
    onInputChange: (String) -> Unit,
    onLoad: () -> Unit,
    onRandom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (isWinner) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = fighter.input,
                onValueChange = onInputChange,
                placeholder = { Text(stringResource(R.string.battle_name_hint), maxLines = 1) },
                singleLine = true,
                enabled = enabled,
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    onLoad()
                }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onLoad()
                    },
                    enabled = enabled && !fighter.isLoading,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.battle_load), maxLines = 1) }
                TextButton(
                    onClick = onRandom,
                    enabled = enabled && !fighter.isLoading,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.battle_random), maxLines = 1) }
            }

            Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                val pokemon = fighter.pokemon
                when {
                    fighter.isLoading -> CircularProgressIndicator()
                    pokemon != null -> PokemonImage(
                        url = pokemon.spriteUrl,
                        contentDescription = stringResource(R.string.pokemon_image, pokemon.label),
                        modifier = Modifier
                            .size(96.dp)
                            .alpha(if (fighter.currentHp == 0) 0.35f else 1f),
                    )
                    else -> Image(
                        painter = painterResource(R.drawable.ic_pokeball),
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .alpha(0.3f),
                    )
                }
            }

            val pokemon = fighter.pokemon
            if (pokemon == null) {
                Text(
                    text = fighter.error?.let { stringResource(it.toMessageRes()) } ?: stringResource(R.string.battle_empty_slot),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (fighter.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = pokemon.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    pokemon.types.take(2).forEach { TypeChip(type = it) }
                }
                HpBar(currentHp = fighter.currentHp, maxHp = pokemon.maxHp)
                Text(
                    text = stringResource(R.string.battle_hp, fighter.currentHp, pokemon.maxHp),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = stringResource(R.string.battle_stats, pokemon.attack, pokemon.defense, pokemon.speed),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                fighter.error?.let {
                    Text(
                        text = stringResource(it.toMessageRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Barra de PS animada: verde > 50 %, amarilla > 20 %, roja en otro caso. */
@Composable
private fun HpBar(currentHp: Int, maxHp: Int) {
    val ratio = if (maxHp > 0) currentHp.toFloat() / maxHp else 0f
    val animated by animateFloatAsState(targetValue = ratio, label = "hp")
    val color = when {
        ratio > 0.5f -> Color(0xFF4CAF50)
        ratio > 0.2f -> Color(0xFFFFC107)
        else -> Color(0xFFF44336)
    }
    LinearProgressIndicator(
        progress = { animated },
        color = color,
        strokeCap = StrokeCap.Round,
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
    )
}

/** Registro de batalla desplazable; se desplaza solo al último evento. */
@Composable
private fun BattleLog(log: List<BattleLogEntry>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex)
    }
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(stringResource(R.string.battle_log_title), style = MaterialTheme.typography.titleSmall)
            if (log.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.battle_log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                ) {
                    itemsIndexed(log) { index, entry -> LogLine(index, entry) }
                }
            }
        }
    }
}

@Composable
private fun LogLine(index: Int, entry: BattleLogEntry) {
    when (entry) {
        is BattleLogEntry.Opening -> Text(
            text = if (entry.tie) {
                stringResource(R.string.battle_log_first_tie, entry.attacker, entry.attackerSpeed)
            } else {
                stringResource(R.string.battle_log_first, entry.attacker, entry.attackerSpeed, entry.defenderSpeed)
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        is BattleLogEntry.Turn -> {
            val parts = buildList {
                add(stringResource(R.string.battle_log_turn, entry.attacker, entry.defender, entry.damage))
                if (entry.critical) add(stringResource(R.string.battle_log_critical))
                when {
                    entry.modifier > TypeEffectiveness.NEUTRAL ->
                        add(stringResource(R.string.battle_log_super_effective, entry.modifier))
                    entry.modifier < TypeEffectiveness.NEUTRAL ->
                        add(stringResource(R.string.battle_log_not_very_effective, entry.modifier))
                }
                entry.remainingHp?.let { add(stringResource(R.string.battle_log_hp_left, entry.defender, it)) }
            }
            Text(
                text = "$index. " + parts.joinToString(" "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        is BattleLogEntry.Winner -> Text(
            text = stringResource(R.string.battle_log_winner, entry.name),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
