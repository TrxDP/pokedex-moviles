package com.example.pokedex.auth.dto

data class MeResponse(
    val uid: String,
    val email: String?,
    val name: String?,
)
