# Pokédex — App Android (Kotlin + Jetpack Compose + MVVM)

Cliente móvil nativo. Permite registrarse e iniciar sesión con **Firebase Authentication**, explorar la
Pokédex con scroll infinito y búsqueda, ver el detalle de cada Pokémon, gestionar **favoritos**
(guardados en el backend, con copia local para verlos sin conexión), jugar un **combate por turnos** entre dos
Pokémon y consultar su **historial de combates**, que se guarda en el dispositivo.

## 1. Pantallas

| Pantalla | Qué hace | Backend |
|---|---|---|
| Splash | Espera a que Firebase resuelva la sesión guardada | — |
| Login / Registro | Email + contraseña, validación en cliente, errores claros | Solo Firebase |
| Pokédex | Grilla con carga incremental, búsqueda por nombre | `GET /pokemon`, `GET /pokemon/search` |
| Detalle | Imagen, número, tipos, altura/peso, habilidades, estadísticas, ❤ favorito | `GET /pokemon/{id}`, `GET/POST/DELETE /me/favorites/{id}` |
| Combate | *Pokémon Stadium Lite*: carga 2 Pokémon (nombre/número o aleatorio) y combate por turnos con registro | `GET /pokemon/search`, `GET /pokemon/{id}` |
| Historial de combates | Combates jugados guardados en el dispositivo, con total y Pokémon con más victorias; se puede borrar | — (Room local) |
| Favoritos | Lista, editar apodo/notas, eliminar con confirmación; sin conexión muestra la copia local | `GET/PATCH/DELETE /me/favorites` |
| Perfil | Correo, UID, servidor, equipo, cerrar sesión | — |

## 2. Arquitectura

```mermaid
flowchart LR
    UI["Composable (Screen)"] -- eventos --> VM["ViewModel<br/>StateFlow&lt;UiState&gt;"]
    VM -- estado --> UI
    VM --> R["Repository (interfaz)"]
    R --> API["PokedexApiService<br/>Retrofit + OkHttp"]
    R --> FB["FirebaseAuthDataSource"]
    R --> DB["Room (pokedex.db)<br/>+ DataStore"]
    API -- "Authorization: Bearer token" --> BE[("Backend Spring Boot")]
    FB --> FA[("Firebase Auth")]
```

### Almacenamiento local

| Qué se guarda | Dónde | Detalle |
|---|---|---|
| Historial de combates | Room, tabla `battle_history` | Se guarda al terminar cada combate. Separado por usuario (UID de Firebase). La lista se actualiza sola porque el DAO devuelve un `Flow`. |
| Copia de favoritos | Room, tabla `cached_favorite` | Se actualiza con cada respuesta correcta del backend. Si no hay conexión, se muestra con un aviso y la edición queda deshabilitada. |
| Búsquedas recientes | DataStore (`pokedex_prefs`) | Las últimas 5, sin duplicados, por usuario. Se muestran como chips en la Pokédex. |

El esquema de la base de datos se exporta a `app/schemas/` para versionarlo junto al código.

- **MVVM + UDF**: cada pantalla observa un único `UiState` inmutable (`StateFlow`) y envía eventos al ViewModel.
  Los mensajes de un solo uso (Snackbars) viajan por un `Channel` (`UiEvent`).
- **Repositorios con interfaz** (`AuthRepository`, `PokemonRepository`, `FavoritesRepository`) inyectados con
  **Hilt** (`@Binds`): los ViewModels no conocen Retrofit, DTOs ni Firebase.
- **Errores**: `safeApiCall` convierte excepciones HTTP/red en `AppError` (jerarquía sellada) y
  `ErrorMessages.kt` es el único lugar que los traduce a texto.
- **Token**: `AuthInterceptor` añade el ID Token a cada petición; ante un `401`, `TokenAuthenticator`
  lo refresca **una vez** y reintenta; si vuelve a fallar, cierra la sesión y la app vuelve a Login con un aviso.
- **Navegación type-safe** (`@Serializable` routes) con un *guard* que redirige según `AuthState`
  y limpia el back stack al iniciar/cerrar sesión.
- **Combate** (`battle/`): lógica pura (`Battle`, `BattlePokemon`, `TypeEffectiveness`) desacoplada de la UI
  mediante el listener propio `BattleListener` (`onTurn`, `onHpChanged`, `onBattleEnded`).

```
app/src/main/java/com/example/pokedex/
├── PokedexApplication.kt / MainActivity.kt
├── core/            AppError, AppResult, SafeCall
├── model/           Modelos de UI (PokemonSummary, PokemonDetail, Favorite, AuthState)
├── data/
│   ├── remote/      PokedexApiService, DTOs, AuthInterceptor, TokenAuthenticator
│   ├── auth/        FirebaseAuthDataSource (único archivo que usa el SDK de Firebase)
│   ├── mapper/      DTO -> modelo
│   └── repository/  Interfaces + implementaciones
├── di/              NetworkModule, FirebaseModule, RepositoryModule (Hilt)
├── battle/          Battle, BattleListener, BattlePokemon, TypeEffectiveness
├── navigation/      Routes, BottomNavItem, AppNavHost (guard), PokedexApp (Scaffold raíz)
└── presentation/    theme, common (componentes, errores, formatos) y una carpeta por pantalla
```

## 3. Configuración

### 3.1 Firebase (obligatorio)

1. En [Firebase Console](https://console.firebase.google.com) crear (o usar) el proyecto del equipo.
2. *Authentication → Sign-in method* → habilitar **Correo electrónico/contraseña**.
3. *Configuración del proyecto → Tus apps* → **Agregar app Android** con el paquete `com.example.pokedex`.
4. Descargar `google-services.json` y copiarlo en **`android/app/google-services.json`** (no se versiona).
5. Usar **el mismo proyecto** que la cuenta de servicio del backend.

> Si se compila sin `google-services.json`, la app arranca y muestra una pantalla explicando este paso
> (en lugar de cerrarse).

### 3.2 URL del backend

Se lee de `android/local.properties` (no versionado), clave `backend.baseUrl` (debe terminar en `/`):

| Dónde corre la app | Valor |
|---|---|
| Emulador (por defecto) | `backend.baseUrl=http://10.0.2.2:8080/` |
| Teléfono en la misma Wi-Fi que el PC | `backend.baseUrl=http://192.168.X.X:8080/` (IP del PC; permitir el puerto 8080 en el firewall) |
| Teléfono por USB | `adb reverse tcp:8080 tcp:8080` y `backend.baseUrl=http://localhost:8080/` |

El HTTP en claro solo está permitido en *debug* (`src/debug/AndroidManifest.xml`).

## 4. Ejecutar

1. Levantar el backend (ver [`../backend/README.md`](../backend/README.md)).
2. Abrir la carpeta `android/` en Android Studio (Gradle JDK 17 o 21), esperar el *Gradle Sync* y pulsar **Run**.

Desde consola:

```powershell
cd android
.\gradlew.bat assembleDebug        # APK en app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat testDebugUnitTest            # pruebas unitarias (JVM)
.\gradlew.bat connectedDebugAndroidTest    # pruebas instrumentadas (requiere emulador o dispositivo)
```

## 5. Pruebas

| Clase | Qué valida |
|---|---|
| `AuthValidatorsTest` | Email, longitud de contraseña y confirmación |
| `SafeCallTest` | Mapeo HTTP → `AppError`, lectura del `code` del backend, red, cancelación |
| `BattleTest` | Orden por velocidad, sorteo en empate, alternancia de turnos, efectividad, PS nunca negativos, ganador |
| `FormattersTest` | `#025`, `mr-mime → Mr Mime`, texto → slug |
| `FavoritesRepositoryImplTest` | Copia local de favoritos: se guarda con red, se usa sin red, se mantiene al añadir/quitar y se separa por usuario |
| `RecentSearchesTest` | Búsquedas recientes: orden, sin duplicados, máximo 5 |
| `BattleStatsTest` | Total de combates y Pokémon con más victorias |
| `PokedexDatabaseTest` *(instrumentada)* | DAOs de Room sobre SQLite real: filtro por usuario, orden, borrado y reemplazo de la copia local |

## 6. Decisiones y desviaciones respecto al plan

| # | Decisión | Motivo |
|---|---|---|
| 1 | DTOs según el **contrato final del backend** (C.8): `results/count`, `spriteUrl`, `heightMeters`, límites 50/500 | Los puntos **[CONFIRMAR]** del plan quedaron cerrados por el backend. |
| 2 | Pantalla extra **Combate** | Aplica lo visto en clase (*Repaso API — Pokémon Stadium Lite*): POO, listener propio, concurrencia sin bloquear la UI. |
| 3 | Plugin `google-services` aplicado solo si existe el JSON | El proyecto compila en cualquier equipo; sin JSON se muestra una guía. |
| 4 | `logging-interceptor` como `implementation`, activado solo con `BuildConfig.DEBUG` y con el header `Authorization` redactado | Evita duplicar `NetworkModule` por variante. |
| 5 | Icono de candado para mostrar/ocultar contraseña | `material-icons-core` no incluye "Visibility" (no se añade `icons-extended`). |
| 6 | Se añadieron **Room y DataStore**, que el plan original excluía | El enunciado del curso exige que la app guarde datos localmente. El backend sigue siendo la fuente de verdad de los favoritos; Room solo guarda una copia para el modo sin conexión. |
