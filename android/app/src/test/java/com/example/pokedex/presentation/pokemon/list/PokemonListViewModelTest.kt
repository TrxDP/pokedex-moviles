package com.example.pokedex.presentation.pokemon.list

import com.example.pokedex.core.AppError
import com.example.pokedex.core.AppResult
import com.example.pokedex.data.repository.PokemonRepository
import com.example.pokedex.data.repository.RecentSearchesRepository
import com.example.pokedex.model.PokemonCatalog
import com.example.pokedex.model.PokemonDetail
import com.example.pokedex.model.PokemonFilter
import com.example.pokedex.model.PokemonPage
import com.example.pokedex.model.PokemonSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PokemonListViewModelTest {

    /** Repositorio falso: registra los filtros pedidos y responde según el tipo. */
    private class FakePokemonRepository : PokemonRepository {
        val requestedFilters = mutableListOf<PokemonFilter>()
        var typesResult: AppResult<List<String>> = AppResult.Success(listOf("fire", "water"))

        override suspend fun getPokemonPage(offset: Int, limit: Int, filter: PokemonFilter): AppResult<PokemonPage> {
            requestedFilters += filter
            val items = when (filter.type) {
                "fire" -> listOf(PokemonSummary(4, "charmander", ""), PokemonSummary(6, "charizard", ""))
                "dragon" -> emptyList()
                else -> listOf(PokemonSummary(1, "bulbasaur", ""))
            }
            return AppResult.Success(PokemonPage(items = items, total = items.size, hasMore = false))
        }

        override suspend fun getTypes(): AppResult<List<String>> = typesResult
        override suspend fun getPokemon(id: Int): AppResult<PokemonDetail> = AppResult.Failure(AppError.Unknown)
        override suspend fun search(name: String): AppResult<List<PokemonSummary>> = AppResult.Success(emptyList())
    }

    private class FakeRecentSearches : RecentSearchesRepository {
        override val recent: Flow<List<String>> = flowOf(emptyList())
        override suspend fun add(query: String) = Unit
        override suspend fun clear() = Unit
    }

    private val repository = FakePokemonRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = PokemonListViewModel(repository, FakeRecentSearches())

    @Test
    fun `types come from the backend`() {
        assertEquals(listOf("fire", "water"), viewModel().uiState.value.availableTypes)
    }

    @Test
    fun `types fall back to the known list when the backend fails`() {
        repository.typesResult = AppResult.Failure(AppError.Network)

        assertEquals(PokemonCatalog.TYPES, viewModel().uiState.value.availableTypes)
    }

    @Test
    fun `type filter reloads the list from the first page`() {
        val vm = viewModel()

        vm.setTypeFilter("fire")

        val state = vm.uiState.value
        assertEquals(PokemonFilter(type = "fire"), repository.requestedFilters.last())
        assertEquals(listOf("charmander", "charizard"), state.items.map { it.name })
        assertEquals(2, state.filteredCount)
    }

    @Test
    fun `filters can be combined and cleared`() {
        val vm = viewModel()

        vm.setTypeFilter("fire")
        vm.setGenerationFilter(1)
        assertEquals(PokemonFilter(type = "fire", generation = 1), repository.requestedFilters.last())

        vm.clearFilters()
        assertEquals(PokemonFilter(), repository.requestedFilters.last())
        assertEquals(listOf("bulbasaur"), vm.uiState.value.items.map { it.name })
        assertNull(vm.uiState.value.filteredCount)
    }

    @Test
    fun `selecting the same filter again does not reload`() {
        val vm = viewModel()
        vm.setTypeFilter("fire")
        val requests = repository.requestedFilters.size

        vm.setTypeFilter("fire")

        assertEquals(requests, repository.requestedFilters.size)
    }

    @Test
    fun `filter without results ends the list empty`() {
        val vm = viewModel()

        vm.setTypeFilter("dragon")

        assertEquals(emptyList<PokemonSummary>(), vm.uiState.value.items)
        assertEquals(true, vm.uiState.value.endReached)
    }
}
