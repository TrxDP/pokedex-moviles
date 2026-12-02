package com.example.pokedex.auth

import com.example.pokedex.auth.dto.MeResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Identidad del usuario autenticado: permite a la app verificar que el backend acepta su token. */
@RestController
@RequestMapping("/api/v1")
class AuthController {

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal user: AuthenticatedUser): MeResponse =
        MeResponse(uid = user.uid, email = user.email, name = user.name)
}
