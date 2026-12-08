package com.example.pokedex.presentation.pokemon.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pokedex.R
import com.example.pokedex.model.PokemonSummary
import com.example.pokedex.presentation.common.components.EmptyState
import com.example.pokedex.presentation.common.components.ErrorState
import com.example.pokedex.presentation.common.components.LoadingIndicator
import com.example.pokedex.presentation.common.components.PokemonCard
import com.example.pokedex.presentation.common.toMessageRes
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonListScreen(
    onPokemonClick: (Int) -> Unit,
    greetingName: String?,
    viewModel: PokemonListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val browseGridState = rememberLazyGridState()
    val searchGridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name))
                        greetingName?.let {
                            Text(
                                text = stringResource(R.string.greeting, it),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = {
                            viewModel.clearSearch()
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
                supportingText = if (state.queryTooShort) {
                    { Text(stringResource(R.string.search_min_chars)) }
                } else {
                    null
                },
                isError = state.queryTooShort,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    viewModel.search()
                    focusManager.clearFocus()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (state.mode == ListMode.BROWSE && state.query.isEmpty() && recentSearches.isNotEmpty()) {
                RecentSearchesRow(
                    searches = recentSearches,
                    onSearch = { query ->
                        viewModel.searchRecent(query)
                        focusManager.clearFocus()
                    },
                    onClear = viewModel::clearRecentSearches,
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (state.mode) {
                    ListMode.BROWSE -> BrowseContent(state, browseGridState, onPokemonClick, viewModel)
                    ListMode.SEARCH -> SearchContent(state, searchGridState, onPokemonClick, viewModel)
                }
            }
        }
    }
}

/** Chips con las últimas búsquedas (guardadas en el dispositivo con DataStore). */
@Composable
private fun RecentSearchesRow(
    searches: List<String>,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
        Text(
            text = stringResource(R.string.recent_searches),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(searches) { query ->
                SuggestionChip(onClick = { onSearch(query) }, label = { Text(query) })
            }
        }
        IconButton(onClick = onClear) {
            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.recent_searches_clear))
        }
    }
}

@Composable
private fun BrowseContent(
    state: PokemonListUiState,
    gridState: LazyGridState,
    onPokemonClick: (Int) -> Unit,
    viewModel: PokemonListViewModel,
) {
    when {
        state.isLoadingInitial && state.items.isEmpty() -> LoadingIndicator()
        state.error != null && state.items.isEmpty() ->
            ErrorState(message = stringResource(state.error.toMessageRes()), onRetry = viewModel::loadInitial)
        else -> {
            // Carga incremental: cuando el último elemento visible está a <= 5 del final.
            LaunchedEffect(gridState) {
                snapshotFlow {
                    val info = gridState.layoutInfo
                    val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    (info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD) to info.totalItemsCount
                }
                    .distinctUntilChanged()
                    .filter { (shouldLoad, _) -> shouldLoad }
                    .collect { viewModel.loadMore() }
            }
            PokemonGrid(items = state.items, gridState = gridState, onPokemonClick = onPokemonClick) {
                when {
                    state.isLoadingMore -> CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                    state.loadMoreError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(state.loadMoreError.toMessageRes()),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = viewModel::retryLoadMore) { Text(stringResource(R.string.retry)) }
                    }
                    state.endReached -> Text(
                        text = stringResource(R.string.list_end),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchContent(
    state: PokemonListUiState,
    gridState: LazyGridState,
    onPokemonClick: (Int) -> Unit,
    viewModel: PokemonListViewModel,
) {
    when {
        state.isSearching -> LoadingIndicator()
        state.searchError != null ->
            ErrorState(message = stringResource(state.searchError.toMessageRes()), onRetry = viewModel::retry)
        state.searchResults.isEmpty() ->
            EmptyState(message = stringResource(R.string.search_no_results, state.submittedQuery))
        else -> PokemonGrid(items = state.searchResults, gridState = gridState, onPokemonClick = onPokemonClick) {
            Text(
                text = stringResource(R.string.search_results_title, state.submittedQuery),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun PokemonGrid(
    items: List<PokemonSummary>,
    gridState: LazyGridState,
    onPokemonClick: (Int) -> Unit,
    footer: @Composable () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        state = gridState,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items, key = { it.id }) { pokemon ->
            PokemonCard(
                id = pokemon.id,
                name = pokemon.name,
                imageUrl = pokemon.imageUrl,
                onClick = { onPokemonClick(pokemon.id) },
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }, key = "footer") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer() }
        }
    }
}

private const val LOAD_MORE_THRESHOLD = 5
