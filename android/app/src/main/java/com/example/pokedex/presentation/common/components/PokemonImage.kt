package com.example.pokedex.presentation.common.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.pokedex.R

/**
 * Imagen remota de un Pokémon con Coil (carga asíncrona, fuera del hilo principal).
 * Las imágenes vienen del CDN público de sprites, no del backend: no se envía el token.
 */
@Composable
fun PokemonImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(url)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        placeholder = painterResource(R.drawable.ic_pokeball),
        error = painterResource(R.drawable.ic_pokeball),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}
