package com.example.pokedex.presentation.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pokedex.presentation.common.Formatters
import com.example.pokedex.presentation.common.typeLabelRes
import com.example.pokedex.presentation.theme.PokedexTheme
import com.example.pokedex.presentation.theme.typeColor

/** Chip con el color y el nombre (en español) de un tipo Pokémon. */
@Composable
fun TypeChip(
    type: String,
    modifier: Modifier = Modifier,
) {
    val label = typeLabelRes(type)?.let { stringResource(it) } ?: Formatters.displayName(type)
    Text(
        text = label,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(typeColor(type))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Preview
@Composable
private fun TypeChipPreview() {
    PokedexTheme { TypeChip(type = "electric") }
}
