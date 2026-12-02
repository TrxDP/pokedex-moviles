# Plan de desarrollo del FRONTEND — Pokédex Android (Kotlin + Jetpack Compose + MVVM)

> Documento autocontenido para ser ejecutado por un agente de programación.
> Este plan **no contiene código de implementación**; define arquitectura, archivos, contratos, fases y estrategia de commits.
> El backend es diseñado por otro agente. Todo lo marcado como **[CONFIRMAR]** es un supuesto de integración que debe validarse con el agente del backend (ver sección C.9).

---

## Índice

- [A. Decisiones arquitectónicas](#a-decisiones-arquitectónicas)
- [B. Árbol de carpetas completo](#b-árbol-de-carpetas-completo)
- [C. Contrato de integración con backend](#c-contrato-de-integración-con-backend)
- [D. Desarrollo por fases (con commits Git)](#d-desarrollo-por-fases)
- [E. Estrategia de commits Git](#e-estrategia-de-commits-git)
- [F. Validación final](#f-validación-final)

---

# A. Decisiones arquitectónicas

## A.1 Por qué MVVM es apropiado

| Motivo | Aplicación en este proyecto |
|---|---|
| Jetpack Compose es declarativo y está pensado para UI = f(estado) | Cada pantalla observa un único `UiState` inmutable expuesto por su ViewModel mediante `StateFlow`. |
| El ViewModel sobrevive a cambios de configuración (rotación) | El listado, el scroll lógico y los formularios no se pierden al rotar. |
| Separa lógica de presentación de la UI | Los composables no llaman a Retrofit ni a Firebase; solo emiten eventos (`onLoginClick`, `onFavoriteClick`) y pintan estado. |
| Es el patrón recomendado por Google para Android | Facilita justificar el diseño en un contexto académico. |

## A.2 Relación ViewModel → Repository → Data Sources

```
Composable (UI)
   │  eventos del usuario / observa StateFlow<UiState>
   ▼
ViewModel (viewModelScope, StateFlow, Channel de eventos one-shot)
   │  llama funciones suspend / colecciona Flow
   ▼
Repository (interfaz + implementación): mapea DTO → modelo, traduce errores a AppError
   │
   ├── PokedexApiService (Retrofit)  → Backend REST
   └── FirebaseAuthDataSource        → Firebase Authentication
```

Reglas de dependencia (unidireccionales, nunca hacia arriba):

| Capa | Puede depender de | NO puede depender de |
|---|---|---|
| UI (Composables) | ViewModel, `model`, componentes comunes | Repository, Retrofit, Firebase |
| ViewModel | Interfaces de Repository, `model`, `core` | Retrofit, DTOs, Firebase SDK, Context/Activity |
| Repository | DataSources, DTOs, mappers, `core` | ViewModel, UI |
| DataSources | SDKs externos (Retrofit/Firebase), DTOs | Repository, ViewModel |

**Decisión:** no se crea capa `domain` (use cases). Con 3 funcionalidades CRUD simples, los casos de uso serían clases de una línea que solo delegan al repositorio. Los modelos de dominio sí existen (`model/`) para que la UI nunca vea DTOs.

## A.3 SOLID aplicado pragmáticamente

| Principio | Aplicación concreta (sin sobreingeniería) |
|---|---|
| **S** — Responsabilidad única | Un ViewModel por pantalla; un repositorio por dominio (Auth, Pokémon, Favoritos); el interceptor solo añade el token; el authenticator solo reintenta ante 401. |
| **O** — Abierto/cerrado | `AppError` es una `sealed interface`: añadir un error nuevo no obliga a modificar los repositorios; la UI lo traduce en un único `when` centralizado (`ErrorMessages.kt`). |
| **L** — Sustitución de Liskov | Las implementaciones de repositorio son intercambiables por fakes de la misma interfaz (útil para tests y previews). |
| **I** — Segregación de interfaces | Tres interfaces pequeñas (`AuthRepository`, `PokemonRepository`, `FavoritesRepository`) en lugar de un `AppRepository` gigante. |
| **D** — Inversión de dependencias | Los ViewModels dependen de **interfaces** de repositorio, inyectadas con Hilt (`@Binds`). |

## A.4 Inyección de dependencias: Hilt (justificado)

- **Se usa Hilt** porque: (1) `hiltViewModel()` evita escribir `ViewModelProvider.Factory` manuales por cada pantalla; (2) el grafo es pequeño (≈ 3 módulos); (3) es el estándar de la documentación oficial.
- **Configuración mínima:** `@HiltAndroidApp`, `@AndroidEntryPoint` en `MainActivity`, 3 módulos (`NetworkModule`, `FirebaseModule`, `RepositoryModule`). Sin qualifiers complejos ni componentes personalizados.
- KSP como procesador de anotaciones (no kapt).

## A.5 Integración de Firebase Authentication

- El frontend usa **Firebase SDK para Android** (`FirebaseAuth`) para: registro (`createUserWithEmailAndPassword`), login (`signInWithEmailAndPassword`), logout (`signOut`) y persistencia (el SDK persiste la sesión automáticamente entre reinicios).
- El estado de sesión se expone como `Flow<AuthState>` a partir de `FirebaseAuth.AuthStateListener` (envuelto en `callbackFlow`). Estados: `Loading`, `Authenticated(user)`, `Unauthenticated`.
- El **Firebase ID Token** se obtiene con `currentUser.getIdToken(false)` (el SDK lo renueva solo cuando está por expirar) y se adjunta a cada petición con `Authorization: Bearer <FIREBASE_ID_TOKEN>` desde un `AuthInterceptor` de OkHttp.
- Ante un `401`, un `TokenAuthenticator` fuerza **un** refresco (`getIdToken(true)`) y reintenta **una vez**. Si vuelve a fallar, se considera **sesión expirada**: se hace `signOut()`, se emite un evento `sessionExpired` y la navegación vuelve a Login.
- **No** se almacenan contraseñas, **no** se crea autenticación propia, **no** se guarda el token en disco (lo gestiona el SDK).

## A.6 Comunicación frontend ↔ backend

- HTTP + JSON, cliente **Retrofit + OkHttp**, serialización con **kotlinx.serialization** (`ignoreUnknownKeys = true` para tolerar campos nuevos del backend).
- Una sola `baseUrl` configurable por `BuildConfig` (ver C.8).
- El frontend **nunca** envía el UID del usuario; la identidad la deriva el backend del token.
- El frontend **no consume PokéAPI directamente**. Única excepción tolerada: la **carga de imágenes** vía URL `imageUrl` que entrega el backend (puede apuntar a un CDN público de sprites). Esto es descarga de recurso estático, no consumo de API. **[CONFIRMAR]** C.9-Q10.

## A.7 Responsabilidades que NO corresponden al frontend

| No lo hace el frontend | Lo hace |
|---|---|
| Validar el ID Token | Backend (Firebase Admin SDK) |
| Persistir favoritos (fuente de verdad) | Backend (PostgreSQL) |
| Consumir y normalizar PokéAPI | Backend |
| Decidir a qué usuario pertenece un favorito | Backend (por token) |
| Almacenar contraseñas o emitir tokens propios | Firebase |
| Caché persistente / modo offline | Fuera de alcance |

---

# B. Árbol de carpetas completo

Paquete base: `com.example.pokedex` · `applicationId`: `com.example.pokedex` · `minSdk 26` · `compileSdk/targetSdk`: última estable disponible en el Android Studio del ejecutor (verificar versiones en `libs.versions.toml`).

```
PokedexApp/                                         (raíz del repositorio Git)
├── .gitignore                                      # Ignora build/, .gradle/, local.properties, app/google-services.json, *.iml, .idea/
├── README.md                                       # Setup, Firebase, base URL, cómo ejecutar (se completa en Fase 8)
├── settings.gradle.kts                             # Repos (google, mavenCentral), nombre del proyecto, include(":app")
├── build.gradle.kts                                # Plugins raíz (apply false): android-application, kotlin-android, compose compiler, serialization, ksp, hilt, google-services
├── gradle.properties                               # jvmargs, android.useAndroidX=true, kotlin.code.style
├── gradle/
│   └── libs.versions.toml                          # Version catalog: versiones, librerías y plugins
└── app/
    ├── build.gradle.kts                            # Plugins, android{}, buildConfigField BACKEND_BASE_URL, dependencias
    ├── proguard-rules.pro                          # Reglas vacías por defecto (minify desactivado en MVP)
    ├── google-services.json                        # NO se commitea. Lo descarga el estudiante desde Firebase Console
    └── src/
        ├── debug/
        │   └── AndroidManifest.xml                 # Solo añade android:usesCleartextTraffic="true" (HTTP al backend local)
        ├── main/
        │   ├── AndroidManifest.xml                 # Permiso INTERNET, application=PokedexApplication, MainActivity (launcher)
        │   ├── java/com/example/pokedex/
        │   │   ├── PokedexApplication.kt           # @HiltAndroidApp. Sin lógica
        │   │   ├── MainActivity.kt                 # @AndroidEntryPoint; enableEdgeToEdge; setContent { PokedexTheme { PokedexApp() } }
        │   │   │
        │   │   ├── core/
        │   │   │   ├── AppError.kt                 # sealed interface: Network, Unauthorized, SessionExpired, NotFound, Conflict, Validation, Server, Unknown + AuthError(InvalidCredentials, EmailInUse, WeakPassword, UserDisabled)
        │   │   │   ├── AppResult.kt                # sealed: Success<T>(data) | Failure(error: AppError) + helpers map/onSuccess/onFailure
        │   │   │   └── SafeCall.kt                 # safeApiCall{}: ejecuta llamada Retrofit → AppResult, mapea HttpException/IOException/SerializationException a AppError
        │   │   │
        │   │   ├── model/                          # Modelos que ve la UI (sin anotaciones de serialización)
        │   │   │   ├── Pokemon.kt                  # PokemonSummary(id,name,imageUrl), PokemonDetail(id,name,imageUrl,height,weight,types,stats), PokemonStat(name,baseStat), PokemonPage(items, hasMore)
        │   │   │   ├── Favorite.kt                 # Favorite(pokemonId,name,imageUrl,nickname?,notes?,createdAt?)
        │   │   │   └── AuthState.kt                # AuthUser(uid,email) + sealed AuthState: Loading | Authenticated(user) | Unauthenticated
        │   │   │
        │   │   ├── data/
        │   │   │   ├── remote/
        │   │   │   │   ├── PokedexApiService.kt    # Interfaz Retrofit con los 8 endpoints del contrato (suspend)
        │   │   │   │   ├── dto/
        │   │   │   │   │   ├── PokemonDtos.kt      # PokemonSummaryDto, PokemonPageDto, PokemonDetailDto, PokemonStatDto (@Serializable)
        │   │   │   │   │   ├── FavoriteDtos.kt     # FavoriteDto, AddFavoriteRequest, UpdateFavoriteRequest
        │   │   │   │   │   └── ErrorResponseDto.kt # Cuerpo de error del backend (code, message)
        │   │   │   │   └── interceptor/
        │   │   │   │       ├── AuthInterceptor.kt  # Añade Authorization: Bearer <token> si hay sesión
        │   │   │   │       └── TokenAuthenticator.kt # Ante 401: refresca token 1 vez y reintenta; si falla → expira sesión
        │   │   │   ├── auth/
        │   │   │   │   └── FirebaseAuthDataSource.kt # Único archivo que toca FirebaseAuth: authState Flow, signIn, signUp, signOut, getIdToken(force), sessionExpired SharedFlow, expireSession()
        │   │   │   ├── mapper/
        │   │   │   │   ├── PokemonMappers.kt       # DTO → model (Pokemon)
        │   │   │   │   └── FavoriteMappers.kt      # DTO → model (Favorite)
        │   │   │   └── repository/
        │   │   │       ├── AuthRepository.kt       # Interfaz: authState, sessionExpired, signIn, signUp, signOut
        │   │   │       ├── AuthRepositoryImpl.kt   # Usa FirebaseAuthDataSource; mapea excepciones Firebase → AppError.AuthError
        │   │   │       ├── PokemonRepository.kt    # Interfaz: getPokemonPage(offset,limit), getPokemon(id), search(name)
        │   │   │       ├── PokemonRepositoryImpl.kt# Usa PokedexApiService + safeApiCall + mappers
        │   │   │       ├── FavoritesRepository.kt  # Interfaz: getFavorites, getFavorite(id): Favorite?, add, update, remove
        │   │   │       └── FavoritesRepositoryImpl.kt # Usa PokedexApiService; 404 en getFavorite → Success(null)
        │   │   │
        │   │   ├── di/
        │   │   │   ├── NetworkModule.kt            # Provee Json, OkHttpClient (interceptor + authenticator + logging solo debug), Retrofit, PokedexApiService
        │   │   │   ├── FirebaseModule.kt           # Provee FirebaseAuth y FirebaseAuthDataSource (@Singleton)
        │   │   │   └── RepositoryModule.kt         # @Binds Impl → Interfaz para los 3 repositorios
        │   │   │
        │   │   ├── navigation/
        │   │   │   ├── Routes.kt                   # Rutas type-safe @Serializable: Splash, Login, Register, PokemonList, PokemonDetail(id), Favorites, Profile
        │   │   │   ├── BottomNavItem.kt            # Definición de las 3 pestañas (Pokédex, Favoritos, Perfil): ruta, icono, label
        │   │   │   ├── AppNavHost.kt               # NavHost + guard de autenticación (reacciona a AuthState y sessionExpired)
        │   │   │   └── PokedexApp.kt               # Scaffold raíz: SnackbarHost + BottomBar condicional + AppNavHost
        │   │   │
        │   │   └── presentation/
        │   │       ├── theme/
        │   │       │   ├── Color.kt                # Paleta + mapa de colores por tipo Pokémon
        │   │       │   ├── Type.kt                 # Typography Material 3
        │   │       │   └── Theme.kt                # PokedexTheme (light/dark)
        │   │       ├── common/
        │   │       │   ├── UiEvent.kt              # sealed UiEvent: ShowMessage(@StringRes) | NavigateBack, etc. (eventos one-shot)
        │   │       │   ├── ErrorMessages.kt        # AppError.toMessageRes(): @StringRes (único lugar de traducción error → texto)
        │   │       │   └── components/
        │   │       │       ├── LoadingIndicator.kt # Spinner centrado
        │   │       │       ├── ErrorState.kt       # Mensaje + botón "Reintentar"
        │   │       │       ├── EmptyState.kt       # Mensaje + icono/ilustración simple
        │   │       │       ├── PokemonImage.kt     # AsyncImage (Coil) con placeholder/error
        │   │       │       ├── PokemonCard.kt      # Tarjeta reutilizable (número, nombre, imagen) para lista y favoritos
        │   │       │       └── TypeChip.kt         # Chip de tipo con color
        │   │       ├── session/
        │   │       │   └── SessionViewModel.kt     # Expone AuthState y sessionExpired a nivel de Activity (scope Activity)
        │   │       ├── splash/
        │   │       │   └── SplashScreen.kt         # Logo + progreso; decide destino según AuthState (vía navegación)
        │   │       ├── auth/
        │   │       │   ├── AuthValidators.kt       # Funciones puras: validar email, password (≥6), confirmación
        │   │       │   ├── LoginViewModel.kt       # LoginUiState + acciones + llamada a AuthRepository.signIn
        │   │       │   ├── LoginScreen.kt          # Formulario email/password, error, loading, enlace a Registro
        │   │       │   ├── RegisterViewModel.kt    # RegisterUiState + validación + AuthRepository.signUp
        │   │       │   └── RegisterScreen.kt       # Formulario email/password/confirmación
        │   │       ├── pokemon/
        │   │       │   ├── list/
        │   │       │   │   ├── PokemonListViewModel.kt # Estado: items, loadingInicial, loadingMore, endReached, error, query; paginación por offset; búsqueda
        │   │       │   │   └── PokemonListScreen.kt    # Barra de búsqueda + LazyVerticalGrid + carga incremental
        │   │       │   └── detail/
        │   │       │       ├── PokemonDetailViewModel.kt # Carga detalle (+ estado de favorito en paralelo); alternar favorito
        │   │       │       └── PokemonDetailScreen.kt    # Imagen, #número, nombre, tipos, stats, botón favorito
        │   │       ├── favorites/
        │   │       │   ├── FavoritesViewModel.kt   # Carga lista, eliminar, editar metadatos
        │   │       │   ├── FavoritesScreen.kt      # Lista, estado vacío, swipe/botón eliminar, abrir detalle
        │   │       │   └── EditFavoriteDialog.kt   # Diálogo para apodo y notas
        │   │       └── profile/
        │   │           ├── ProfileViewModel.kt     # Usuario actual + signOut
        │   │           └── ProfileScreen.kt        # Email del usuario + botón "Cerrar sesión"
        │   └── res/
        │       ├── values/
        │       │   ├── strings.xml                 # TODOS los textos visibles (es) incl. mensajes de error
        │       │   └── themes.xml                  # Theme.Pokedex (parent Material "NoActionBar") para la ventana
        │       ├── xml/
        │       │   ├── backup_rules.xml            # Generado por plantilla; excluir nada sensible
        │       │   └── data_extraction_rules.xml   # Generado por plantilla
        │       ├── drawable/
        │       │   └── ic_launcher_foreground.xml  # (de plantilla; opcional personalizar)
        │       └── mipmap-*/                       # Iconos de launcher de plantilla
        └── test/java/com/example/pokedex/          # OPCIONAL y mínimo (Fase 7)
            ├── presentation/auth/AuthValidatorsTest.kt   # Casos de email/password
            └── core/SafeCallTest.kt                      # Mapeo HTTP → AppError
```

**Notas de diseño del árbol**

- No existe `domain/`, `usecase/`, `utils/` genérico ni módulos Gradle adicionales (restricciones del proyecto).
- Los `UiState` se declaran **dentro** del archivo de su ViewModel (son pequeños y no se reutilizan).
- Se usan solo iconos de `material-icons-core` (Home, Favorite, FavoriteBorder, Person, Search, Edit, Delete, ArrowBack, Close) para no añadir `material-icons-extended`.
- Toda cadena visible va en `strings.xml` (facilita revisión y evita texto hardcodeado en composables).

## B.1 Dependencias (libs.versions.toml → app/build.gradle.kts)

| Bloque | Librería | Justificación |
|---|---|---|
| UI | Compose BOM, `material3`, `ui-tooling-preview` (+`ui-tooling` debug), `activity-compose` | Base obligatoria. |
| Lifecycle | `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` | `collectAsStateWithLifecycle`, `viewModel`. |
| Navegación | `navigation-compose` (≥ 2.8, rutas type-safe) | Obligatorio; rutas tipadas reducen errores de strings. |
| DI | `hilt-android`, `hilt-compiler` (KSP), `hilt-navigation-compose` | Ver A.4. |
| Red | `retrofit`, `okhttp`, `logging-interceptor` (solo `debugImplementation`), `converter-kotlinx-serialization` | Cliente HTTP justificado; logging solo en debug. |
| Serialización | `kotlinx-serialization-json` + plugin | Nativo Kotlin, sin reflexión. |
| Coroutines | `kotlinx-coroutines-android`, `kotlinx-coroutines-play-services` | `await()` sobre Tasks de Firebase. |
| Firebase | `firebase-bom`, `firebase-auth` + plugin `google-services` | Obligatorio. |
| Imágenes | `coil-compose` + `coil-network-okhttp` | Carga asíncrona de imágenes de Pokémon; evita implementarlo a mano. |
| Test (opcional) | `junit`, `kotlinx-coroutines-test` | Solo Fase 7. |

**No** se añaden: Paging 3 (paginación manual por offset basta), Room/DataStore (sin persistencia local), Accompanist, Lottie.

---

# C. Contrato de integración con backend

> Los endpoints y verbos son los del contrato preliminar entregado. Los **cuerpos JSON, códigos HTTP y formato de error** son **propuestas del frontend** y deben ser confirmados por el agente del backend (**[CONFIRMAR]**). Convenciones: JSON en `camelCase`, fechas ISO-8601 UTC, `pokemonId` entero = número de la Pokédex.

## C.1 Headers

| Header | Valor | Cuándo |
|---|---|---|
| `Authorization` | `Bearer <FIREBASE_ID_TOKEN>` | En **todas** las peticiones cuando hay sesión (obligatorio en `/me/**`). **[CONFIRMAR]** si `/pokemon/**` también exige token (el frontend lo enviará igualmente). |
| `Accept` | `application/json` | Siempre |
| `Content-Type` | `application/json` | POST y PATCH |

## C.2 Endpoints de Pokémon

### `GET /api/v1/pokemon` — listado paginado

| Elemento | Propuesta |
|---|---|
| Query | `limit` (int, default 20, máx. 50) y `offset` (int, default 0) **[CONFIRMAR]** |
| 200 | `PokemonPage` |

```json
{
  "items": [
    { "id": 1, "name": "bulbasaur", "imageUrl": "https://…/1.png" }
  ],
  "total": 1302,
  "hasMore": true
}
```

El frontend calcula el siguiente `offset = offset + items.size` y se detiene cuando `hasMore == false` (o `items` vacío).

### `GET /api/v1/pokemon/{id}` — detalle

| Elemento | Propuesta |
|---|---|
| Path | `id` entero (número de Pokédex) |
| 200 | `PokemonDetail` |
| 404 | `POKEMON_NOT_FOUND` |

```json
{
  "id": 25,
  "name": "pikachu",
  "imageUrl": "https://…/25.png",
  "height": 4,
  "weight": 60,
  "types": ["electric"],
  "stats": [
    { "name": "hp", "baseStat": 35 },
    { "name": "attack", "baseStat": 55 },
    { "name": "defense", "baseStat": 40 },
    { "name": "special-attack", "baseStat": 50 },
    { "name": "special-defense", "baseStat": 50 },
    { "name": "speed", "baseStat": 90 }
  ]
}
```

Supuestos: `height` en decímetros y `weight` en hectogramos (unidades crudas de PokéAPI); el frontend los convierte a m y kg para mostrarlos. `types` y `stats[].name` en inglés minúscula tal como PokéAPI. **[CONFIRMAR]**

### `GET /api/v1/pokemon/search?name={name}` — búsqueda

| Elemento | Propuesta |
|---|---|
| Query | `name` (string, coincidencia parcial, insensible a mayúsculas) |
| 200 | Arreglo de `PokemonSummary` (`[]` si no hay coincidencias; **no** 404) |
| 400 | `VALIDATION_ERROR` si `name` está vacío |

**[CONFIRMAR]** si la búsqueda es parcial o exacta y si devuelve arreglo o un único objeto. El frontend asume arreglo sin paginación.

## C.3 Endpoints de favoritos (todos requieren `Authorization`)

Modelo `Favorite` (propuesta; incluye *snapshot* de nombre e imagen para renderizar la lista sin N llamadas adicionales — **[CONFIRMAR]** C.9-Q5):

```json
{
  "pokemonId": 25,
  "name": "pikachu",
  "imageUrl": "https://…/25.png",
  "nickname": "Rayo",
  "notes": "Mi favorito",
  "createdAt": "2026-11-26T15:04:05Z"
}
```

| Método y ruta | Request | Respuestas |
|---|---|---|
| `GET /api/v1/me/favorites` | — | `200` → `Favorite[]` (`[]` si no hay). Orden: `createdAt` descendente **[CONFIRMAR]** |
| `GET /api/v1/me/favorites/{pokemonId}` | — | `200` → `Favorite` · `404` `FAVORITE_NOT_FOUND` (el frontend lo interpreta como "no es favorito", no como error) |
| `POST /api/v1/me/favorites` | `{ "pokemonId": 25, "nickname": "Rayo"?, "notes": "…"? }` | `201` → `Favorite` · `409` `FAVORITE_ALREADY_EXISTS` · `404` `POKEMON_NOT_FOUND` · `400` `VALIDATION_ERROR` |
| `PATCH /api/v1/me/favorites/{pokemonId}` | `{ "nickname": "…"?, "notes": "…"? }` (solo campos presentes se modifican; `null` explícito o `""` = borrar valor **[CONFIRMAR]**) | `200` → `Favorite` actualizado · `404` `FAVORITE_NOT_FOUND` · `400` |
| `DELETE /api/v1/me/favorites/{pokemonId}` | — | `204` sin cuerpo · `404` `FAVORITE_NOT_FOUND` (el frontend lo trata como éxito idempotente) |

Límites propuestos para validación en cliente: `nickname` ≤ 30 caracteres, `notes` ≤ 200 caracteres **[CONFIRMAR]**.

## C.4 Formato de error

Propuesta para **todos** los errores (4xx/5xx):

```json
{
  "status": 404,
  "code": "FAVORITE_NOT_FOUND",
  "message": "Favorite not found",
  "timestamp": "2026-11-26T15:04:05Z"
}
```

| HTTP | Qué hace el frontend | `AppError` |
|---|---|---|
| 400 | Muestra mensaje de validación | `Validation` |
| 401 | Refresca token 1 vez; si persiste → cierra sesión | `Unauthorized` → `SessionExpired` |
| 403 | Mensaje genérico de acceso denegado | `Unknown` |
| 404 | Según contexto (detalle → "no encontrado"; favorito → "no es favorito") | `NotFound` |
| 409 | "Ya está en favoritos" (se sincroniza estado a *favorito*) | `Conflict` |
| 5xx | "Error del servidor, intenta más tarde" + Reintentar | `Server` |
| Sin red / timeout | "Sin conexión" + Reintentar | `Network` |
| JSON inválido | Mensaje genérico | `Unknown` |

El frontend decide principalmente por **código HTTP**; el campo `code` se usa solo para distinguir casos del mismo status (p. ej. dos 404 distintos). Si el cuerpo no es parseable, se usa solo el status.

## C.5 Flujo de autenticación (extremo a extremo)

```
1. Registro/Login  → Firebase Auth (email+password)            [frontend ↔ Firebase]
2. Firebase devuelve sesión persistente (SDK)                    [automático]
3. Cada request    → AuthInterceptor: getIdToken(false) → Authorization: Bearer <token>
4. Backend         → valida token con Firebase Admin SDK, extrae uid, ejecuta la operación
5. Si 401          → TokenAuthenticator: getIdToken(true) y reintenta UNA vez
6. Si sigue 401    → signOut() + evento sessionExpired → navegación a Login con mensaje
7. Logout manual   → FirebaseAuth.signOut() → AuthState = Unauthenticated → Login
```

**[CONFIRMAR]** Q6: el backend debe crear el registro de usuario **de forma perezosa** en la primera petición autenticada (no hay endpoint `/register` en el backend; el registro es 100 % Firebase).

## C.5.1 Responsabilidad de cada repositorio

| Repositorio | Fuente | Responsabilidad | NO hace |
|---|---|---|---|
| `AuthRepository` | `FirebaseAuthDataSource` | Registro, login, logout, `authState`, `sessionExpired`, mapeo de errores Firebase | Llamar al backend |
| `PokemonRepository` | `PokedexApiService` | Listado paginado, detalle, búsqueda; DTO → modelo | Guardar caché persistente |
| `FavoritesRepository` | `PokedexApiService` | CRUD de favoritos contra backend; 404 de `getFavorite` → `null` | Persistir localmente; enviar UID |

## C.6 Modelo de errores de autenticación (Firebase, solo frontend)

| Excepción Firebase | `AppError` | Mensaje al usuario |
|---|---|---|
| `FirebaseAuthInvalidCredentialsException` / `FirebaseAuthInvalidUserException` (credenciales) | `AuthError.InvalidCredentials` | "Correo o contraseña incorrectos" |
| `FirebaseAuthUserCollisionException` | `AuthError.EmailInUse` | "Ese correo ya está registrado" |
| `FirebaseAuthWeakPasswordException` | `AuthError.WeakPassword` | "La contraseña es demasiado débil" |
| Usuario deshabilitado | `AuthError.UserDisabled` | "La cuenta está deshabilitada" |
| `FirebaseNetworkException` | `Network` | "Sin conexión" |
| Otras | `Unknown` | "Ocurrió un error inesperado" |

## C.7 Pantallas ↔ endpoints

| Pantalla | Endpoints |
|---|---|
| Listado | `GET /pokemon`, `GET /pokemon/search` |
| Detalle | `GET /pokemon/{id}`, `GET /me/favorites/{id}`, `POST /me/favorites`, `DELETE /me/favorites/{id}` |
| Favoritos | `GET /me/favorites`, `PATCH /me/favorites/{id}`, `DELETE /me/favorites/{id}` |
| Login/Registro/Perfil | Solo Firebase (sin backend) |

## C.8 URL base del backend por entorno

Se define `BACKEND_BASE_URL` como `buildConfigField` en `app/build.gradle.kts`, leída de `local.properties` (clave `backend.baseUrl`) con valor por defecto para emulador. **Debe terminar en `/`** (requisito de Retrofit). Se asume puerto `8080` y prefijo `/api/v1/` **[CONFIRMAR]** (el prefijo vive en las rutas de `PokedexApiService`, la base solo contiene host:puerto).

| Entorno | Valor de `backend.baseUrl` |
|---|---|
| Emulador Android estándar (por defecto) | `http://10.0.2.2:8080/` |
| Dispositivo físico, misma red Wi-Fi que el PC | `http://<IP_LAN_DEL_PC>:8080/` (p. ej. `http://192.168.1.50:8080/`). Verificar firewall del PC. |
| Dispositivo físico por USB (alternativa sin LAN) | Ejecutar `adb reverse tcp:8080 tcp:8080` y usar `http://localhost:8080/` |
| Desarrollo local sin cambiar código | Cambiar solo `local.properties` (no versionado) y sincronizar Gradle |

HTTP en claro (cleartext) está permitido **solo en `debug`** mediante `src/debug/AndroidManifest.xml`. Una build `release` exigiría HTTPS (fuera de alcance).

## C.9 Puntos que requieren confirmación del agente backend

| ID | Tema | Supuesto del frontend si no hay respuesta |
|---|---|---|
| Q1 | Paginación de `GET /pokemon`: `limit`/`offset` y envoltorio `{items,total,hasMore}` | Tal como se documenta en C.2 |
| Q2 | Unidades de `height`/`weight` y nombres de `types`/`stats` | dm/hg; inglés minúscula |
| Q3 | `/pokemon/search`: parcial vs exacta; arreglo de `PokemonSummary` | Parcial, arreglo, `[]` si no hay resultados |
| Q4 | `/pokemon/**` ¿requiere token? | Se envía token siempre; funciona en ambos casos |
| Q5 | `Favorite` incluye `name` e `imageUrl` (snapshot) | Sí. **Crítico:** sin esto, la lista de favoritos requeriría N llamadas al detalle |
| Q6 | Alta perezosa del usuario en primera petición autenticada | Sí |
| Q7 | Códigos HTTP: POST 201, PATCH 200 con cuerpo, DELETE 204, 404 en DELETE/GET inexistente | Tal como C.3 |
| Q8 | Formato de error `{status, code, message, timestamp}` y catálogo de `code` | Tal como C.4; el frontend tolera ausencia del cuerpo |
| Q9 | Semántica de PATCH (campos ausentes vs `null` vs `""`) y límites de longitud | Ausente = no cambia; `""` = borrar; ≤30 / ≤200 |
| Q10 | `imageUrl` apunta a CDN público (p. ej. sprites en GitHub raw) accesible directamente desde el dispositivo | Sí; Coil lo descarga directamente |
| Q11 | Puerto y prefijo (`8080`, `/api/v1/`) | Tal como C.8 |
| Q12 | CORS no aplica a Android; confirmar que no se exige header adicional | Ninguno |

---

# D. Desarrollo por fases

**Convenciones para el agente ejecutor (aplican a todas las fases):**

1. Trabajar en la rama `main` (proyecto académico individual). Ejecutar `./gradlew assembleDebug` antes de **cada** commit; no commitear si no compila.
2. Añadir archivos con `git add <rutas explícitas>` (nunca `git add .` a ciegas) para no incluir `local.properties` ni `google-services.json`.
3. Un commit = una unidad funcional coherente (ver sección E).
4. No introducir archivos ni dependencias fuera del árbol de la sección B sin justificarlo en el mensaje del commit.
5. Todo texto visible va a `strings.xml`.

## Resumen de fases

| Fase | Nombre | Commits | Depende de |
|---|---|---|---|
| 0 | Repositorio y proyecto base | 2 | — |
| 1 | Núcleo: tema, errores y componentes comunes | 2 | 0 |
| 2 | Capa de autenticación Firebase (datos + ViewModels) | 2 | 1 |
| 3 | UI de autenticación, navegación y perfil | 3 | 2 |
| 4 | Capa de red con token | 2 | 2 |
| 5 | Consulta de Pokémon (lista, búsqueda, detalle) | 3 | 3, 4 |
| 6 | Favoritos | 3 | 5 |
| 7 | Robustez: sesión expirada, errores y pruebas mínimas | 3 | 6 |
| 8 | Documentación y cierre | 2 | 7 |

---

## FASE 0 — Repositorio y proyecto base

**1. Objetivo:** Proyecto Android compilable con Compose, repositorio Git inicializado y dependencias declaradas.

**2–3. Archivos y responsabilidades**

| Archivo | Acción | Responsabilidad |
|---|---|---|
| `.gitignore` | Crear | Excluir `local.properties`, `app/google-services.json`, `build/`, `.gradle/`, `.idea/` |
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` | Crear/ajustar | Configuración raíz |
| `gradle/libs.versions.toml` | Crear | Catálogo de versiones (sección B.1) |
| `app/build.gradle.kts` | Crear | Plugins (android, kotlin, compose, serialization, ksp, hilt, google-services), `buildConfig = true`, `buildConfigField("String","BACKEND_BASE_URL", …)` leyendo `local.properties`, dependencias |
| `app/src/main/AndroidManifest.xml` | Crear | `INTERNET`, application, activity |
| `app/src/debug/AndroidManifest.xml` | Crear | `usesCleartextTraffic=true` |
| `PokedexApplication.kt`, `MainActivity.kt` | Crear | Punto de entrada con `@HiltAndroidApp` / `@AndroidEntryPoint`; `setContent` con un `Text` temporal |
| `res/values/strings.xml`, `themes.xml`, `res/xml/*` | Crear | Recursos mínimos |
| `README.md` | Crear (esqueleto) | Título y objetivo (se completa en Fase 8) |

**4. Dependencias:** todas las de B.1 (declaradas desde el inicio para no tocar Gradle en cada fase). `google-services.json` colocado localmente por el estudiante (proyecto Firebase con Authentication → Email/Password habilitado y app Android registrada con el `applicationId`).

**5. Tareas**
1. `git init`, rama `main`, crear `.gitignore` **antes** del primer commit.
2. Crear proyecto Compose (Empty Activity) con paquete `com.example.pokedex`.
3. Configurar version catalog y plugins.
4. Implementar lectura de `backend.baseUrl` desde `local.properties` con default `http://10.0.2.2:8080/`.
5. Verificar que la app arranca en emulador mostrando el texto temporal.

**6. Resultado:** App vacía que compila y ejecuta; Hilt y Firebase (plugin) configurados.

**7. Criterios de aceptación**
- `./gradlew assembleDebug` termina sin errores.
- `git status` no lista `local.properties` ni `google-services.json`.
- `BuildConfig.BACKEND_BASE_URL` existe y termina en `/`.

**8. Dependencias de fases:** ninguna. **9. Integración backend:** ninguna.

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 0.1 | `chore(project): initialize android project and git repository` | `.gitignore`, README esqueleto, proyecto base (Application, MainActivity, manifests, recursos) | Cuando el proyecto compila y arranca |
| 0.2 | `build(deps): configure version catalog, hilt, retrofit, firebase and coil` | `libs.versions.toml`, `build.gradle.kts` (raíz y app), `buildConfigField` | Cuando compila con todas las dependencias y el plugin Firebase |

---

## FASE 1 — Núcleo: tema, errores y componentes comunes

**1. Objetivo:** Base transversal reutilizada por todas las pantallas: manejo uniforme de errores y estados de UI.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `core/AppError.kt` | Jerarquía de errores (ver B) |
| `core/AppResult.kt` | Resultado tipado Success/Failure |
| `core/SafeCall.kt` | `safeApiCall` (se usa a partir de Fase 4; se crea aquí junto a los errores) |
| `model/Pokemon.kt`, `model/Favorite.kt`, `model/AuthState.kt` | Modelos de dominio |
| `presentation/theme/Color.kt`, `Type.kt`, `Theme.kt` | Tema Material 3 y colores por tipo |
| `presentation/common/UiEvent.kt` | Eventos one-shot |
| `presentation/common/ErrorMessages.kt` | `AppError → @StringRes` |
| `presentation/common/components/LoadingIndicator.kt`, `ErrorState.kt`, `EmptyState.kt`, `PokemonImage.kt`, `PokemonCard.kt`, `TypeChip.kt` | Componentes reutilizables |
| `res/values/strings.xml` | Textos de errores y estados |

**4. Dependencias:** Material 3, Coil (para `PokemonImage`).

**5. Tareas**
1. Definir `AppError` incluyendo variantes de autenticación y `SessionExpired`.
2. Implementar `safeApiCall` según tabla C.4 (HTTP → `AppError`; parseo del `ErrorResponseDto` se añade en Fase 4 al existir el DTO — dejar el mapeo por status ya funcional).
3. Crear `PokedexTheme` y aplicarlo en `MainActivity`.
4. Crear componentes con `@Preview` simple.
5. Definir el mapa de color por tipo (`normal, fire, water, grass, electric, ice, fighting, poison, ground, flying, psychic, bug, rock, ghost, dragon, dark, steel, fairy`) con fallback gris.

**6. Resultado:** Biblioteca de componentes y errores lista para consumirse.

**7. Criterios de aceptación**
- Cada componente tiene `@Preview` y compila.
- `ErrorMessages.kt` cubre **todas** las variantes de `AppError` (el `when` es exhaustivo).
- Ningún texto hardcodeado en composables.

**8. Depende de:** Fase 0. **9. Integración backend:** ninguna (el mapeo de `safeApiCall` sigue C.4).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 1.1 | `feat(core): add theme, domain models and app error handling` | `core/*`, `model/*`, `theme/*`, `ErrorMessages.kt`, `UiEvent.kt`, strings | Compila y el tema se aplica |
| 1.2 | `feat(ui): add shared loading, error, empty and pokemon components` | `common/components/*` | Todos los previews renderizan |

---

## FASE 2 — Capa de autenticación Firebase (datos + ViewModels)

**1. Objetivo:** Lógica completa de autenticación sin UI final.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `data/auth/FirebaseAuthDataSource.kt` | `authState: Flow<AuthState>` (callbackFlow + AuthStateListener), `signIn`, `signUp`, `signOut`, `getIdToken(forceRefresh)`, `sessionExpired: SharedFlow<Unit>`, `expireSession()` |
| `data/repository/AuthRepository.kt` / `AuthRepositoryImpl.kt` | Interfaz e implementación; mapeo C.6 |
| `di/FirebaseModule.kt` | Provee `FirebaseAuth` y data source singleton |
| `di/RepositoryModule.kt` | `@Binds` de `AuthRepository` (se ampliará en fases 5 y 6) |
| `presentation/auth/AuthValidators.kt` | Validación pura |
| `presentation/auth/LoginViewModel.kt`, `RegisterViewModel.kt` | `UiState` (email, password, confirmación, `isLoading`, `fieldErrors`, `error: AppError?`), acciones y resultado de éxito |
| `presentation/session/SessionViewModel.kt` | `authState` y `sessionExpired` a nivel Activity |

**4. Dependencias:** Firebase Auth, `coroutines-play-services`, Hilt.

**5. Tareas**
1. `authState` emite `Loading` hasta recibir el primer callback del listener, luego `Authenticated/Unauthenticated`.
2. `signIn/signUp` usan `await()` y devuelven `AppResult<Unit>`; mapear excepciones según C.6 (capturar **excepciones concretas**, no `Exception` genérica sin relanzar `CancellationException`).
3. `getIdToken(force)` devuelve `String?` (null si no hay usuario).
4. Validación en cliente: email con `Patterns.EMAIL_ADDRESS`, contraseña ≥ 6, confirmación igual.
5. ViewModels sin referencias a `Context` ni a Firebase.

**6. Resultado:** Autenticación funcional a nivel lógico, verificable con logs o previews.

**7. Criterios de aceptación**
- Compila y Hilt resuelve el grafo (la app arranca).
- `LoginViewModel` expone estados `idle/loading/error/success` distinguibles.
- Ningún ViewModel importa `com.google.firebase.*`.

**8. Depende de:** Fase 1. **9. Integración backend:** ninguna (Firebase directo).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 2.1 | `feat(auth): add firebase auth data source and repository` | data source, repo, módulos DI | Compila y el grafo Hilt arranca |
| 2.2 | `feat(auth): add login, register and session viewmodels with validation` | ViewModels, `AuthValidators`, `SessionViewModel` | Compila; estados definidos |

---

## FASE 3 — UI de autenticación, navegación y perfil

**1. Objetivo:** Flujo visible Splash → Login/Registro → pantalla principal con cierre de sesión y protección de rutas.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `presentation/auth/LoginScreen.kt`, `RegisterScreen.kt` | Formularios, errores por campo, error general, botón con loading, navegación entre ambos |
| `presentation/splash/SplashScreen.kt` | Pantalla de arranque mientras `AuthState == Loading` |
| `presentation/profile/ProfileViewModel.kt`, `ProfileScreen.kt` | Muestra email y cierra sesión |
| `navigation/Routes.kt` | Rutas `@Serializable` |
| `navigation/BottomNavItem.kt` | Pestañas (en esta fase solo Perfil funcional; Pokédex y Favoritos se añaden con sus fases) |
| `navigation/AppNavHost.kt` | Grafo + guard |
| `navigation/PokedexApp.kt` | Scaffold, SnackbarHost, BottomBar condicional |
| `MainActivity.kt` | Sustituye texto temporal por `PokedexApp()` |

**4. Dependencias:** Navigation Compose, Hilt Navigation Compose.

**5. Tareas**
1. **Guard de autenticación:** en `AppNavHost`, observar `SessionViewModel.authState`:
   - `Loading` → permanecer en Splash.
   - `Authenticated` y destino actual de auth/splash → navegar a la pantalla principal con `popUpTo(0) { inclusive = true }`.
   - `Unauthenticated` y destino actual protegido → navegar a Login con `popUpTo(0) { inclusive = true }` (limpia back stack y ViewModels).
2. La pantalla principal provisional es `Profile` (se añade `PokemonList` como inicio en Fase 5).
3. Mostrar la barra inferior solo en destinos de nivel superior.
4. Snackbar global para mensajes (`sessionExpired` se conectará en Fase 7).
5. Teclado: `ImeAction.Next/Done`, ocultar contraseña con alternancia de visibilidad.

**6. Resultado:** Registro, login, persistencia de sesión y logout operativos de extremo a extremo contra Firebase.

**7. Criterios de aceptación**
- Registrar un usuario nuevo → entra a la app.
- Cerrar y reabrir la app → sigue autenticado (sin pasar por Login).
- Cerrar sesión → vuelve a Login; botón "atrás" **no** regresa a pantallas protegidas.
- Credenciales incorrectas → mensaje claro sin crash.
- Rotar pantalla no borra lo escrito en el formulario.

**8. Depende de:** Fase 2. **9. Integración backend:** ninguna aún.

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 3.1 | `feat(auth): implement login and register screens` | `LoginScreen`, `RegisterScreen`, strings | Formularios operativos con navegación provisional |
| 3.2 | `feat(navigation): add navigation graph with auth guard and splash` | `Routes`, `AppNavHost`, `PokedexApp`, `BottomNavItem`, `SplashScreen`, `MainActivity` | Redirecciones por `AuthState` verificadas |
| 3.3 | `feat(profile): add profile screen with sign out` | `ProfileViewModel`, `ProfileScreen` | Logout limpia el back stack |

---

## FASE 4 — Capa de red con token

**1. Objetivo:** Cliente HTTP configurado, autenticado y con manejo uniforme de errores, listo para consumir los endpoints.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `data/remote/dto/PokemonDtos.kt`, `FavoriteDtos.kt`, `ErrorResponseDto.kt` | DTOs `@Serializable` según C.2–C.4 (campos opcionales con valor por defecto) |
| `data/remote/PokedexApiService.kt` | Los 8 endpoints del contrato; rutas relativas con prefijo `api/v1/` |
| `data/remote/interceptor/AuthInterceptor.kt` | Añade `Authorization` si `getIdToken(false)` devuelve token |
| `data/remote/interceptor/TokenAuthenticator.kt` | Ver C.5 pasos 5–6 |
| `di/NetworkModule.kt` | `Json { ignoreUnknownKeys = true; explicitNulls = false }`, `OkHttpClient` (timeouts 15 s, interceptor, authenticator, logging **solo debug** y con header `Authorization` redactado), `Retrofit` con `BuildConfig.BACKEND_BASE_URL` |
| `core/SafeCall.kt` | Completar parseo de `ErrorResponseDto` si existe cuerpo |

**4. Dependencias:** Retrofit, OkHttp, serialization.

**5. Tareas**
1. Interceptor y authenticator operan en hilos de OkHttp (permitido bloquear con `runBlocking` ahí; **nunca** desde el hilo principal).
2. Authenticator: si la petición ya fue reintentada (contar `priorResponse`) → `expireSession()` y devolver `null`.
3. Redactar `Authorization` en el logging (`redactHeader`).
4. Verificar con una llamada temporal (log) a `GET /api/v1/pokemon` desde un ViewModel o test manual, y retirarla antes del commit.

**6. Resultado:** `PokedexApiService` inyectable y funcional.

**7. Criterios de aceptación**
- Con backend levantado, una petición autenticada devuelve 200 (verificable en logs).
- Con token inválido: el log muestra un reintento y luego sesión expirada.
- Cambiar `backend.baseUrl` en `local.properties` cambia el destino sin tocar código.

**8. Depende de:** Fases 1 y 2. **9. Integración backend:** **primer punto real**: `Authorization`, base URL, formato de error (Q4, Q8, Q11).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 4.1 | `feat(network): configure retrofit, dtos and base url per environment` | DTOs, `PokedexApiService`, `NetworkModule` (sin auth) | Compila y Retrofit se construye |
| 4.2 | `feat(network): add firebase token interceptor and 401 authenticator` | Interceptor, authenticator, ajustes en `NetworkModule` y `SafeCall` | Petición autenticada verificada contra backend (o con mock si el backend aún no existe) |

---

## FASE 5 — Consulta de Pokémon (lista, búsqueda, detalle)

**1. Objetivo:** Pantalla principal con listado incremental, búsqueda por nombre y detalle navegable.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `data/mapper/PokemonMappers.kt` | DTO → modelo (aplica conversión de unidades si se decide en el mapper) |
| `data/repository/PokemonRepository.kt` / `PokemonRepositoryImpl.kt` | `getPokemonPage(offset, limit)`, `getPokemon(id)`, `search(name)` con `safeApiCall` |
| `di/RepositoryModule.kt` | Añadir binding |
| `presentation/pokemon/list/PokemonListViewModel.kt` | Estado: `items`, `isLoadingInitial`, `isLoadingMore`, `endReached`, `error`, `query`, `mode(Browse/Search)`. Guarda el `offset`. Evita cargas concurrentes. |
| `presentation/pokemon/list/PokemonListScreen.kt` | Campo de búsqueda (acción *Search* del teclado + botón limpiar), `LazyVerticalGrid` con `PokemonCard`, `snapshotFlow` sobre el último índice visible para disparar `loadMore` (umbral ≈ 5 ítems), pie con spinner o botón "Reintentar" si falla `loadMore` |
| `presentation/pokemon/detail/PokemonDetailViewModel.kt` | Obtiene `id` con `SavedStateHandle.toRoute<PokemonDetail>()`; estado `Loading/Success/Error` |
| `presentation/pokemon/detail/PokemonDetailScreen.kt` | Imagen grande, `#025` (formato 3 dígitos), nombre capitalizado, `TypeChip`s, altura (m) y peso (kg), estadísticas con `LinearProgressIndicator` (referencia máxima 255; etiquetas legibles con fallback al nombre crudo), botón atrás |
| `navigation/Routes.kt`, `AppNavHost.kt`, `BottomNavItem.kt` | Añadir rutas `PokemonList` (nueva pantalla de inicio post-login) y `PokemonDetail(id)`; pestaña Pokédex |

**4. Dependencias:** Coil, Navigation.

**5. Tareas**
1. Carga inicial `offset=0, limit=20`; cada `loadMore` suma `items.size`.
2. Búsqueda: al enviar consulta no vacía → `mode=Search`, sin paginación; consulta vacía/limpiar → vuelve a `Browse` conservando la lista paginada previa.
3. Estados: carga inicial (spinner central), vacío (búsqueda sin resultados → `EmptyState`), error inicial (`ErrorState` con reintentar), error en `loadMore` (no borra la lista).
4. Tarjeta navega a detalle con `id`.
5. En esta fase el detalle **no** muestra aún el botón de favorito.

**6. Resultado:** Pokédex consultable con scroll infinito, búsqueda y detalle.

**7. Criterios de aceptación**
- Al iniciar sesión se ve el listado con imágenes.
- Al hacer scroll se cargan más Pokémon sin duplicados.
- Buscar "pika" muestra resultados; limpiar restaura el listado.
- Sin conexión: se muestra error con "Reintentar" y no hay crash.
- Detalle muestra número, nombre, imagen, tipos y ≥ 6 estadísticas.
- Rotación no reinicia el listado ni vuelve a la primera página.

**8. Depende de:** Fases 3 y 4. **9. Integración backend:** `GET /pokemon`, `/pokemon/{id}`, `/pokemon/search` (Q1, Q2, Q3, Q10).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 5.1 | `feat(pokemon): add pokemon mappers and repository` | mappers, repositorio, binding DI | Compila y el repo devuelve datos reales (verificado) |
| 5.2 | `feat(pokemon): implement pokemon listing with incremental loading and search` | ViewModel + Screen de lista, ruta/pestaña | Scroll infinito y búsqueda funcionan |
| 5.3 | `feat(pokemon): implement pokemon detail screen` | ViewModel + Screen de detalle, ruta con `id` | Navegación lista → detalle → atrás funciona |

---

## FASE 6 — Favoritos

**1. Objetivo:** Gestión completa de favoritos contra el backend (listar, consultar, añadir, editar metadatos, eliminar).

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `data/mapper/FavoriteMappers.kt` | DTO → `Favorite` |
| `data/repository/FavoritesRepository.kt` / `FavoritesRepositoryImpl.kt` | `getFavorites()`, `getFavorite(id): AppResult<Favorite?>` (404 → `null`), `add(id, nickname?, notes?)`, `update(id, nickname?, notes?)`, `remove(id)` (404 → éxito) |
| `di/RepositoryModule.kt` | Añadir binding |
| `presentation/favorites/FavoritesViewModel.kt` | Estado `Loading/Empty/Success/Error`; `remove`, `update`; eventos `ShowMessage` |
| `presentation/favorites/FavoritesScreen.kt` | Lista de `PokemonCard` con apodo/notas, botón eliminar (con confirmación breve), botón editar, `EmptyState` ("Aún no tienes favoritos"), recarga al entrar a la pantalla |
| `presentation/favorites/EditFavoriteDialog.kt` | Campos apodo y notas con límites de longitud |
| `presentation/pokemon/detail/PokemonDetailViewModel.kt` | Añadir estado de favorito (`Unknown/Loading/IsFavorite/NotFavorite`) cargado **en paralelo** con el detalle; `toggleFavorite()` |
| `presentation/pokemon/detail/PokemonDetailScreen.kt` | Icono corazón (`Favorite`/`FavoriteBorder`) en la barra superior; indicador mientras se alterna |
| `navigation/*` | Pestaña/ruta `Favorites` |

**4. Dependencias:** las existentes.

**5. Tareas**
1. **Sin almacenamiento local como fuente de verdad:** la lista se recarga desde el backend cada vez que se muestra la pantalla de favoritos.
2. Alternar favorito en detalle **no es optimista**: se muestra progreso, se llama al backend y solo al recibir éxito cambia el icono. Si falla → Snackbar con el error y el icono no cambia.
3. `409` al añadir → se interpreta como "ya es favorito" y se sincroniza el icono.
4. `DELETE` 404 → éxito idempotente.
5. Un fallo al consultar el estado de favorito **no bloquea** la vista del detalle (el icono queda deshabilitado con opción de reintentar).
6. Edición: `PATCH` solo con campos modificados; tras éxito se reemplaza el ítem en la lista con la respuesta del backend.
7. Estado en memoria permitido únicamente dentro del ViewModel de cada pantalla (se destruye al salir).

**6. Resultado:** Favoritos persistentes por usuario, coherentes entre detalle y lista.

**7. Criterios de aceptación**
- Marcar favorito en detalle → aparece en la pestaña Favoritos.
- Reabrir el detalle muestra el corazón activo.
- Editar apodo/notas se refleja tras recargar la lista (confirmando que se guardó en backend).
- Eliminar desde lista o detalle lo quita en ambos lugares.
- Con otro usuario de Firebase la lista está vacía (aislamiento por usuario).
- Error de red en cualquier operación muestra mensaje y no altera el estado visible.

**8. Depende de:** Fase 5. **9. Integración backend:** los 5 endpoints `/me/favorites` (Q5, Q6, Q7, Q9).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 6.1 | `feat(favorites): add favorites mappers and repository` | mappers, repo, binding | Operaciones verificadas contra backend |
| 6.2 | `feat(favorites): implement favorites screen with edit and remove` | ViewModel, Screen, `EditFavoriteDialog`, pestaña | Lista/edición/eliminación funcionan |
| 6.3 | `feat(favorites): add favorite toggle to pokemon detail` | Cambios en ViewModel/Screen de detalle | Alternar favorito sincroniza con la lista |

---

## FASE 7 — Robustez: sesión expirada, errores y pruebas mínimas

**1. Objetivo:** Cerrar los casos de error exigidos y garantizar mensajes consistentes.

**2–3. Archivos y responsabilidades**

| Archivo | Responsabilidad |
|---|---|
| `presentation/session/SessionViewModel.kt` | Recolectar `sessionExpired` y emitir evento de mensaje |
| `navigation/PokedexApp.kt` / `AppNavHost.kt` | Mostrar Snackbar "Tu sesión expiró, inicia sesión de nuevo" tras la redirección a Login |
| `presentation/common/ErrorMessages.kt` | Revisar cobertura de todos los `AppError` |
| `res/values/strings.xml` | Mensajes finales |
| `src/test/.../AuthValidatorsTest.kt`, `core/SafeCallTest.kt` | Pruebas unitarias mínimas (opcionales) |

**4. Dependencias:** `junit`, `kotlinx-coroutines-test` (solo test).

**5. Tareas — matriz de estados a verificar**

| Situación | Comportamiento esperado |
|---|---|
| Carga | Spinner central (inicial) o pie de lista (incremental); botones con progreso durante operaciones |
| Vacío | `EmptyState` en búsqueda sin resultados y en favoritos vacíos |
| Error de conexión | `ErrorState` con "Reintentar" (pantallas) o Snackbar (acciones) |
| Error de autenticación (login/registro) | Mensaje bajo el formulario según C.6 |
| Sesión expirada (401 persistente) | `signOut` → Login con Snackbar informativo; back stack limpio |
| Favorito exitoso/fallido | Snackbar breve de confirmación o error |
| Backend caído (5xx / timeout) | Mensaje de servidor + reintentar |

1. Probar manualmente cada fila (detener backend, activar modo avión, invalidar token borrando el usuario en Firebase Console).
2. Asegurar que ningún `catch` traga `CancellationException`.
3. Escribir las dos pruebas unitarias opcionales (puras, sin Android).

**6. Resultado:** Comportamiento de error uniforme y documentado.

**7. Criterios de aceptación:** cada fila de la matriz se reproduce y se comporta como se indica, sin crashes.

**8. Depende de:** Fase 6. **9. Integración backend:** respuestas 401, 5xx y formato de error (Q8).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 7.1 | `fix(auth): handle expired firebase sessions` | Evento `sessionExpired`, Snackbar, redirección | 401 persistente verificado |
| 7.2 | `fix(ui): unify error messages and empty states` | Ajustes a `ErrorMessages`, strings y pantallas | Toda la matriz verificada |
| 7.3 | `test(core): add unit tests for validators and error mapping` | Tests (opcional; omitir commit si no se escriben) | `./gradlew test` en verde |

---

## FASE 8 — Documentación y cierre

**1. Objetivo:** Que cualquier persona pueda configurar y ejecutar el frontend, y dejar el MVP versionado.

**2–3. Archivos**

| Archivo | Responsabilidad |
|---|---|
| `README.md` | Requisitos (Android Studio, JDK), pasos Firebase (crear proyecto, habilitar Email/Password, registrar app, colocar `google-services.json`), configuración de `backend.baseUrl` por entorno (C.8), cómo levantar backend (referencia al README del backend), cómo ejecutar, arquitectura resumida, limitaciones del MVP |

**5. Tareas:** completar README; ejecutar la validación final (sección F); corregir lo que falle (con commits `fix(...)` propios); crear tag.

**6–7. Resultado y aceptación:** README suficiente para clonar y ejecutar; sección F completa en verde.

**8. Depende de:** Fase 7. **9. Integración backend:** coordinación final de URL/puerto y credenciales de Firebase del mismo proyecto que usa el backend (el backend debe validar tokens del **mismo proyecto Firebase**).

**Commits**

| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 8.1 | `docs: add setup and run instructions to readme` | README | Instrucciones probadas siguiéndolas desde cero |
| 8.2 | tag `v1.0.0-mvp` (`git tag -a v1.0.0-mvp -m "Frontend MVP"`) | — | Validación final F completada |

---

# E. Estrategia de commits Git

## E.1 Reglas

1. **El agente ejecutor realiza los commits** (`git commit`), no solo los propone.
2. **Cuándo commitear:** al terminar una unidad funcional coherente que compila y cuyo criterio de aceptación parcial se cumple. Nunca por archivo suelto ni acumulando varias funcionalidades.
3. **Antes de cada commit:** `./gradlew assembleDebug` OK y `git status` revisado (sin `local.properties`, `google-services.json`, `build/`).
4. **Formato:** Conventional Commits en inglés, imperativo, ≤ 72 caracteres en la primera línea: `tipo(ámbito): descripción`.
5. **Tipos usados:** `feat`, `fix`, `build`, `chore`, `docs`, `test`, `refactor`.
6. **Ámbitos usados:** `project`, `deps`, `core`, `ui`, `auth`, `navigation`, `profile`, `network`, `pokemon`, `favorites`.
7. Si una funcionalidad ya commiteada falla en una fase posterior, se corrige con un commit `fix(...)` propio, **sin** reescribir el historial.
8. Si el backend no está disponible aún, usar el contrato C como referencia y marcar la verificación contra backend real como pendiente en el mensaje del commit (cuerpo opcional) — no mockear con código permanente.

## E.2 Línea de tiempo esperada (≈ 22 commits)

| Orden | Commit |
|---|---|
| 1 | `chore(project): initialize android project and git repository` |
| 2 | `build(deps): configure version catalog, hilt, retrofit, firebase and coil` |
| 3 | `feat(core): add theme, domain models and app error handling` |
| 4 | `feat(ui): add shared loading, error, empty and pokemon components` |
| 5 | `feat(auth): add firebase auth data source and repository` |
| 6 | `feat(auth): add login, register and session viewmodels with validation` |
| 7 | `feat(auth): implement login and register screens` |
| 8 | `feat(navigation): add navigation graph with auth guard and splash` |
| 9 | `feat(profile): add profile screen with sign out` |
| 10 | `feat(network): configure retrofit, dtos and base url per environment` |
| 11 | `feat(network): add firebase token interceptor and 401 authenticator` |
| 12 | `feat(pokemon): add pokemon mappers and repository` |
| 13 | `feat(pokemon): implement pokemon listing with incremental loading and search` |
| 14 | `feat(pokemon): implement pokemon detail screen` |
| 15 | `feat(favorites): add favorites mappers and repository` |
| 16 | `feat(favorites): implement favorites screen with edit and remove` |
| 17 | `feat(favorites): add favorite toggle to pokemon detail` |
| 18 | `fix(auth): handle expired firebase sessions` |
| 19 | `fix(ui): unify error messages and empty states` |
| 20 | `test(core): add unit tests for validators and error mapping` (opcional) |
| 21 | `docs: add setup and run instructions to readme` |
| 22 | tag `v1.0.0-mvp` |

---

# F. Validación final

Ejecutar con el backend y PostgreSQL levantados (Docker Compose) y el **mismo proyecto Firebase** configurado en ambos lados. Probar en emulador (`10.0.2.2`) y, si es posible, en un dispositivo físico.

## F.1 Flujo completo (camino feliz)

| # | Paso | Resultado esperado | OK |
|---|---|---|---|
| 1 | Instalación limpia y apertura de la app | Splash → Login | ☐ |
| 2 | Ir a Registro; crear usuario con correo y contraseña válidos | Entra a la pantalla de Pokémon | ☐ |
| 3 | Ver el listado | Tarjetas con número, nombre e imagen | ☐ |
| 4 | Hacer scroll hasta el final de la primera página | Carga la siguiente sin duplicados | ☐ |
| 5 | Buscar un Pokémon por nombre | Muestra coincidencias; limpiar restaura el listado | ☐ |
| 6 | Abrir un detalle | Imagen, número, nombre, tipos y estadísticas | ☐ |
| 7 | Marcar como favorito | Corazón activo; Snackbar de éxito | ☐ |
| 8 | Ir a Favoritos | El Pokémon aparece | ☐ |
| 9 | Editar apodo y notas | Se guardan y persisten tras recargar | ☐ |
| 10 | Cerrar completamente la app y reabrirla | Sigue autenticado; favoritos intactos (vienen del backend) | ☐ |
| 11 | Reiniciar el backend (misma BD) | Favoritos siguen presentes | ☐ |
| 12 | Eliminar el favorito | Desaparece de la lista; en el detalle el corazón queda inactivo | ☐ |
| 13 | Perfil → Cerrar sesión | Vuelve a Login; "atrás" no accede a pantallas protegidas | ☐ |
| 14 | Iniciar sesión de nuevo con las mismas credenciales | Acceso correcto | ☐ |

## F.2 Casos de error y seguridad

| # | Caso | Resultado esperado | OK |
|---|---|---|---|
| 1 | Login con contraseña incorrecta | Mensaje "Correo o contraseña incorrectos" | ☐ |
| 2 | Registro con correo ya usado | "Ese correo ya está registrado" | ☐ |
| 3 | Registro con contraseña < 6 caracteres o confirmación distinta | Error en el campo, sin llamar a Firebase | ☐ |
| 4 | Modo avión durante la carga del listado | `ErrorState` con Reintentar; al reconectar y reintentar, carga | ☐ |
| 5 | Backend detenido | Mensaje de error de servidor/conexión sin crash | ☐ |
| 6 | Marcar favorito dos veces (respuesta 409) | Estado coherente (favorito), sin error visible grave | ☐ |
| 7 | Eliminar el usuario en Firebase Console y operar en la app | Sesión expirada → Login con Snackbar informativo | ☐ |
| 8 | Segundo usuario distinto | Su lista de favoritos está vacía y es independiente del primero | ☐ |
| 9 | Inspeccionar tráfico (logs debug) | Todas las peticiones llevan `Authorization: Bearer`; ninguna envía UID en URL ni cuerpo | ☐ |
| 10 | Rotar pantalla en login, lista, detalle y favoritos | No se pierde estado ni se reinicia la carga | ☐ |

## F.3 Criterios de "frontend terminado"

- [ ] Los 7 requisitos de pantallas (Splash, Login, Registro, Listado, Detalle, Favoritos, Perfil) existen y navegan correctamente.
- [ ] F.1 y F.2 completamente en verde.
- [ ] El frontend **no** consume PokéAPI directamente (solo descarga de imágenes por `imageUrl`).
- [ ] No existe almacenamiento local de favoritos.
- [ ] No hay textos hardcodeados ni secretos versionados (`google-services.json`, `local.properties` fuera del repo).
- [ ] Historial Git con commits de la sección E y tag `v1.0.0-mvp`.
- [ ] Todos los puntos **[CONFIRMAR]** (C.9) cerrados o sus supuestos por defecto verificados contra el backend real.
