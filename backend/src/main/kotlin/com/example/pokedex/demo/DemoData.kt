package com.example.pokedex.demo

/**
 * Datos de demostración que se cargan al arrancar (si `app.demo.enabled=true`).
 *
 * Los usuarios se crean en Firebase Authentication con un UID fijo, así sus favoritos
 * en PostgreSQL quedan enlazados sin depender del orden de creación.
 * Son cuentas de PRUEBA para presentar la app: no usar estas contraseñas en producción.
 */
object DemoData {

    data class DemoUser(
        val uid: String,
        val email: String,
        val password: String,
        val displayName: String,
        val favorites: List<DemoFavorite>,
    )

    data class DemoFavorite(
        val pokemonId: Int,
        val pokemonName: String,
        val nickname: String? = null,
        val notes: String? = null,
    )

    val users: List<DemoUser> = listOf(
        DemoUser(
            uid = "demo-ash",
            email = "ash@pokedex.test",
            password = "Pikachu123",
            displayName = "Ash Ketchum",
            favorites = listOf(
                DemoFavorite(25, "pikachu", "Sparky", "Mi primer Pokémon. No le gusta la Pokéball."),
                DemoFavorite(6, "charizard", "Chari", "Evolucionó de Charmander."),
                DemoFavorite(1, "bulbasaur", null, "Muy leal, cuida a los demás."),
                DemoFavorite(7, "squirtle", "Líder", "Antiguo líder del Escuadrón Squirtle."),
                DemoFavorite(143, "snorlax", null, "Duerme todo el día."),
            ),
        ),
        DemoUser(
            uid = "demo-misty",
            email = "misty@pokedex.test",
            password = "Starmie123",
            displayName = "Misty",
            favorites = listOf(
                DemoFavorite(121, "starmie", "Estrella", "Mi Pokémon de batalla principal."),
                DemoFavorite(54, "psyduck", "Pato", "Siempre tiene dolor de cabeza."),
                DemoFavorite(131, "lapras"),
                DemoFavorite(130, "gyarados", null, "Antes me daba miedo."),
            ),
        ),
        DemoUser(
            uid = "demo-brock",
            email = "brock@pokedex.test",
            password = "Onix12345",
            displayName = "Brock",
            favorites = listOf(
                DemoFavorite(95, "onix", "Roco", "Líder del gimnasio de Ciudad Plateada."),
                DemoFavorite(74, "geodude"),
                DemoFavorite(41, "zubat"),
            ),
        ),
    )
}
