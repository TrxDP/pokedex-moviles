# Plan de desarrollo técnico — Backend Pokédex (Kotlin + Spring Boot)

> **Destinatario:** agente de programación que ejecutará este plan de forma secuencial.
> **Alcance:** únicamente el BACKEND. El frontend Android (Jetpack Compose + MVVM) lo planifica otro agente.
> **Regla de oro:** ejecutar las fases en orden, sin improvisar arquitectura. Si se debe desviar algo, anotarlo en `README.md` → sección "Decisiones y desviaciones".

---

## 0. Resumen y supuestos

| Tema | Decisión |
|---|---|
| Estilo | Monolito modular ligero (1 proceso, 1 BD) |
| Lenguaje / JVM | Kotlin, JDK 21 (toolchain Gradle) |
| Framework | Spring Boot 3.5.x (rama 3.x estable más reciente al implementar) |
| Build | Gradle Kotlin DSL (`build.gradle.kts`, `settings.gradle.kts`) |
| Persistencia | PostgreSQL 17 + Spring Data JPA + Hibernate + **Flyway** (1 migración) |
| Auth | Firebase Authentication (cliente) + Firebase Admin SDK (verificación en backend) |
| Cliente HTTP externo | **`RestClient`** (síncrono) |
| Base package | `com.example.pokedex` (ajustable, pero constante en todo el proyecto) |
| Puerto | `8080` |
| Prefijo API | `/api/v1` |
| Política de acceso | **Todo `/api/v1/**` exige Bearer token**; solo `/actuator/health` es público |

**Nota sobre versiones:** generar el esqueleto con Spring Initializr (o replicar sus plugins) y usar la versión de Kotlin que Initializr asigne a la versión de Boot elegida; no forzar otra. Verificar al implementar las últimas versiones estables de Spring Boot 3.5.x y `firebase-admin` (rama 9.x).

---

## A. Decisiones arquitectónicas

### A.1 Por qué un monolito modular ligero
- El MVP tiene 3 capacidades pequeñas (auth, catálogo Pokémon, favoritos) y un único equipo/agente: un solo artefacto desplegable minimiza configuración, Docker y depuración.
- Los módulos internos permiten mantener fronteras claras (quién depende de quién) sin el costo operativo de la distribución.
- Si algún día un módulo debiera extraerse, la frontera por paquete ya existe.

### A.2 Por qué NO microservicios
- No hay requisitos de escalado independiente, equipos separados ni despliegues independientes.
- Introducirían red entre servicios, trazabilidad distribuida, versionado de contratos internos y orquestación: todo fuera del alcance académico.

### A.3 Organización de módulos internos

| Módulo (paquete) | Responsabilidad | Puede depender de |
|---|---|---|
| `auth` | Verificación de Firebase ID Token, principal autenticado, `GET /me` | `common` |
| `pokemon` | Catálogo vía PokéAPI (cliente, DTOs, caché, endpoints) | `common` |
| `favorites` | CRUD de favoritos por usuario (JPA) | `common`, `pokemon` (solo `PokemonService` y `PokemonAssetUrls`), `auth` (solo `AuthenticatedUser`) |
| `config` | Beans de infraestructura: Firebase, Security, RestClient, caché, propiedades | `auth`, `common` |
| `common` | Modelo de error unificado y manejador global | nada |

**Reglas de dependencia (obligatorias):**
- `pokemon` **no** conoce `favorites`.
- `auth` **no** conoce `pokemon` ni `favorites`.
- Ningún controlador accede a un repositorio; ningún servicio accede a `HttpServletRequest`.
- Los controladores nunca reciben el UID por body, query o path; solo vía `@AuthenticationPrincipal AuthenticatedUser`.

### A.4 Relación entre monolito modular, capas y SOLID
- **Monolito modular** = eje *vertical*: cortes por funcionalidad (`auth`, `pokemon`, `favorites`).
- **Arquitectura por capas** = eje *horizontal dentro de cada módulo*: `Controller → Service → Repository/Client`. Cada capa solo conoce a la inferior.
- **SOLID** = reglas de diseño a nivel de clase que hacen que ambos ejes se mantengan limpios:

| Principio | Aplicación concreta (sin sobreingeniería) |
|---|---|
| **S** | `PokemonController` solo traduce HTTP; `PokemonService` orquesta; `PokeApiClient` solo habla con PokéAPI; `PokemonMapper` solo transforma; `FirebaseTokenVerifier` solo verifica tokens; `FirebaseAuthenticationFilter` solo extrae/propaga autenticación. |
| **O** | Toda la integración externa vive en `PokeApiClient`; cambiar de proveedor/URL no toca controladores ni servicios. Los errores nuevos se añaden como subclases de `ApiException` sin modificar el handler. |
| **L** | Todas las excepciones de negocio extienden `ApiException` y son tratadas uniformemente por `GlobalExceptionHandler`. |
| **I** | Repositorio con solo los métodos necesarios; servicios expuestos a otros módulos con 1–3 métodos públicos. **No** se crean interfaces para clases con una única implementación. |
| **D** | Inyección por constructor (Spring). Los servicios dependen de abstracciones de Spring (`JpaRepository`, `RestClient`) y de clases propias inyectadas; la lógica de negocio no instancia infraestructura. |

> No se aplica Clean/Hexagonal: no hay puertos/adaptadores, ni mapeo dominio↔entidad separado. Entidad JPA y DTO API son clases distintas (para no filtrar el modelo de persistencia), y eso es todo.

### A.5 Integración Firebase Authentication ↔ Spring Security
1. Android obtiene el ID Token con el SDK de Firebase y lo envía como `Authorization: Bearer <token>`.
2. `FirebaseAuthenticationFilter` (un `OncePerRequestFilter`) se registra **antes de** `UsernamePasswordAuthenticationFilter` dentro de la `SecurityFilterChain`.
3. El filtro extrae el token y delega en `FirebaseTokenVerifier`, que invoca `FirebaseAuth.verifyIdToken(token, checkRevoked)`.
4. Con un token válido se construye `AuthenticatedUser(uid, email, name)` y se guarda en el `SecurityContext` mediante `FirebaseAuthenticationToken` (authority `ROLE_USER`; credentials = `null`, nunca se retiene el token).
5. Sin cabecera Bearer el filtro continúa la cadena; `authorizeHttpRequests` rechaza con 401 a través de `RestAuthenticationEntryPoint`.
6. Con token presente pero inválido/expirado/revocado el filtro limpia el contexto y llama al `AuthenticationEntryPoint` con un `FirebaseAuthenticationException` que lleva el `ErrorCode` específico → 401 JSON uniforme.
7. Los controladores obtienen el UID con `@AuthenticationPrincipal AuthenticatedUser`.

**Configuración de seguridad (SecurityConfig):**
- Sesión `STATELESS`; CSRF deshabilitado (API stateless con Bearer, sin cookies); `formLogin`, `httpBasic` y `logout` deshabilitados; sin CORS (cliente nativo; solo se añadiría si aparece un cliente web).
- `/actuator/health` → `permitAll`; `/error` → `permitAll`; `/api/v1/**` → `authenticated`; `anyRequest` → `denyAll`.
- `AccessDeniedHandler` y `AuthenticationEntryPoint` escriben el mismo `ErrorResponse` JSON que el resto de la API (el `@RestControllerAdvice` no captura excepciones del filtro, por eso se escriben a mano con `ErrorResponseWriter`).
- El filtro se instancia dentro de `SecurityConfig` **sin `@Component`** (si no, Spring Boot lo registraría también como filtro de servlet y se ejecutaría dos veces). Además sobrescribe `shouldNotFilter` para `/actuator/**`.
- Para evitar el aviso/usuario "generated security password", excluir `UserDetailsServiceAutoConfiguration` en `@SpringBootApplication`.

**Mapeo de errores de Firebase (`FirebaseTokenVerifier`):**

| Condición | `ErrorCode` | HTTP |
|---|---|---|
| Sin cabecera / esquema distinto de `Bearer` / token vacío | `AUTH_TOKEN_MISSING` | 401 |
| `AuthErrorCode.EXPIRED_ID_TOKEN` | `AUTH_TOKEN_EXPIRED` | 401 |
| `AuthErrorCode.REVOKED_ID_TOKEN` (solo si `check-revoked=true`) | `AUTH_TOKEN_REVOKED` | 401 |
| Cualquier otra `FirebaseAuthException` / `IllegalArgumentException` | `AUTH_TOKEN_INVALID` | 401 |

**Inicialización de Firebase Admin SDK (`FirebaseConfig`):**
- Lee `app.firebase.credentials-path` (variable `FIREBASE_CREDENTIALS_PATH`), abre el JSON de cuenta de servicio y construye `FirebaseOptions` con `GoogleCredentials.fromStream`.
- Protege contra doble inicialización: `if (FirebaseApp.getApps().isEmpty())`.
- Expone `@Bean FirebaseApp` y `@Bean FirebaseAuth`.
- **Falla rápido** (arranque abortado con mensaje claro) si el fichero no existe.
- El JSON de la cuenta de servicio **nunca** se versiona ni se incluye en la imagen Docker (ver Docker: `secrets`).
- **Requisito de coherencia:** el `google-services.json` de Android y la cuenta de servicio deben pertenecer al **mismo proyecto Firebase**; de lo contrario la verificación fallará por `audience` distinto.
- Propiedad `app.firebase.check-revoked` (default `false`): evita una llamada de red extra por petición. Consecuencia aceptada: un token de un usuario que cerró sesión sigue válido hasta ~1 h.

### A.6 JPA, Hibernate y PostgreSQL
- **JPA** (`jakarta.persistence`) es la especificación (anotaciones); **Hibernate** es la implementación; **Spring Data JPA** genera los repositorios sobre ella; el **driver JDBC** de PostgreSQL y **HikariCP** (incluido en Boot) gestionan la conexión.
- **Flyway** es la única autoridad del esquema; Hibernate solo valida (`ddl-auto: validate`). Justificación: la restricción única `(firebase_uid, pokemon_id)` queda explícita, reproducible y no depende de la autogeneración. Es la única dependencia "extra" de persistencia y se justifica por reproducibilidad con Docker.
- `spring.jpa.open-in-view: false` para evitar abrir sesiones en la capa web.
- Hibernate con `jdbc.time_zone: UTC`; `Instant` ↔ `TIMESTAMPTZ`.
- Naming físico: la estrategia por defecto de Spring Boot convierte `camelCase` → `snake_case`.

### A.7 Aislamiento de PokéAPI
- Un único `PokeApiClient` (con su `RestClient` configurado en `PokeApiClientConfig`) es el **único** punto que conoce URLs, formato JSON y códigos de error de PokéAPI.
- DTOs crudos de PokéAPI viven en `pokemon/client/dto` (internos, nunca expuestos); DTOs de la API propia en `pokemon/dto`. `PokemonMapper` los transforma.
- **Elección `RestClient` vs `WebClient`:** la app es Spring MVC bloqueante; `RestClient` (Spring 6.1+) ofrece API fluida síncrona, evita añadir `spring-boot-starter-webflux` y mantiene un modelo mental sencillo. `WebClient` aportaría reactividad que no se usa.
- **Timeouts:** conexión 3 s, lectura 5 s (configurables). **Errores:** 404 → `PokemonNotFoundException`; otros 4xx/5xx/IO → `ExternalServiceException` (502); timeout → `ExternalServiceTimeoutException` (504).
- **Caché en memoria (mínima, no "avanzada"):** `spring-boot-starter-cache` con `ConcurrentMapCacheManager` (`spring.cache.type: simple`). Justificación: la política de uso justo de PokéAPI pide cachear localmente y reduce latencia en móvil. Conjunto acotado (~1.350 Pokémon), sin Redis/Caffeine. Las excepciones no se cachean.

### A.8 Política de autenticación de endpoints de Pokémon
**Decisión:** `/api/v1/pokemon/**` **requiere autenticación**.
- *Consistencia:* una sola regla ("todo `/api/v1/**` es privado").
- *Seguridad:* evita que el backend funcione como proxy abierto hacia PokéAPI.
- *Costo para el frontend:* nulo; el interceptor de OkHttp añade el Bearer a todas las llamadas y la app exige login igualmente.

### A.9 Responsabilidades exclusivas del frontend (NO se implementan en backend)
Login/registro/recuperación de contraseña (UI y SDK de Firebase), obtención y refresco del ID Token (`getIdToken`), logout (cerrar sesión en Firebase; el backend es stateless y no tiene endpoint de logout), inyección del header `Authorization`, reintento ante `AUTH_TOKEN_EXPIRED`, estados de UI, paginación en pantalla (Paging), carga de imágenes, localización/formato de nombres y tipos, traducción de `code` de error a mensajes, caché/offline, configuración de red de Android (cleartext HTTP en desarrollo).

### A.10 Dependencias (`build.gradle.kts`)

| Dependencia | Justificación |
|---|---|
| `spring-boot-starter-web` | API REST (MVC) |
| `spring-boot-starter-security` | Protección de endpoints |
| `spring-boot-starter-data-jpa` | JPA/Hibernate/Hikari |
| `spring-boot-starter-validation` | Bean Validation en DTOs |
| `spring-boot-starter-actuator` | **Solo** `/health` (healthcheck y verificación de BD) |
| `spring-boot-starter-cache` | Caché en memoria de PokéAPI |
| `jackson-module-kotlin`, `kotlin-reflect` | Serialización Kotlin |
| `org.postgresql:postgresql` (runtimeOnly) | Driver |
| `org.flywaydb:flyway-core`, `flyway-database-postgresql` | Migración de esquema |
| `com.google.firebase:firebase-admin` | Verificación de ID Tokens |
| Test: `spring-boot-starter-test`, `spring-security-test`, `org.mockito.kotlin:mockito-kotlin` | Pruebas mínimas (2 clases) |

Plugins: `org.springframework.boot`, `io.spring.dependency-management`, `kotlin("jvm")`, `kotlin("plugin.spring")`, `kotlin("plugin.jpa")`; bloque `allOpen` para `@Entity`/`@MappedSuperclass`/`@Embeddable`; `-Xjsr305=strict`; `jvmToolchain(21)`; `bootJar` con `archiveFileName = "app.jar"` y `tasks.jar { enabled = false }`.

---

## B. Árbol de carpetas completo

```
pokedex-backend/
├── build.gradle.kts                  # Plugins, dependencias, toolchain 21, bootJar → app.jar
├── settings.gradle.kts               # rootProject.name = "pokedex-backend"
├── gradlew / gradlew.bat             # Wrapper Gradle
├── gradle/wrapper/
│   ├── gradle-wrapper.jar
│   └── gradle-wrapper.properties
├── Dockerfile                        # Multi-stage: build (JDK 21) → runtime (JRE 21, usuario no-root)
├── compose.yaml                      # Servicios db + backend, volumen pgdata, secret Firebase
├── .dockerignore                     # Excluye .git, .gradle, build, secrets, .env, .idea
├── .gitignore                        # build/, .gradle/, .idea/, .env, secrets/* (excepto .gitkeep), *.log
├── .env.example                      # Plantilla de variables (sin secretos reales)
├── README.md                         # Arranque (Docker/IDE), variables, decisiones, cómo obtener un token de prueba
├── docs/
│   └── api-contract.md               # Copia de la sección C (contrato para el agente frontend)
├── secrets/
│   └── .gitkeep                      # Mantiene la carpeta; aquí se coloca firebase-service-account.json (ignorado por Git)
└── src/
    ├── main/
    │   ├── kotlin/com/example/pokedex/
    │   │   ├── PokedexApplication.kt            # @SpringBootApplication(exclude UserDetailsServiceAutoConfiguration) + @ConfigurationPropertiesScan
    │   │   │
    │   │   ├── config/                          # Infraestructura transversal
    │   │   │   ├── FirebaseProperties.kt        # @ConfigurationProperties("app.firebase"): credentialsPath, checkRevoked
    │   │   │   ├── FirebaseConfig.kt            # Beans FirebaseApp y FirebaseAuth (usa FirebaseProperties)
    │   │   │   ├── SecurityConfig.kt            # SecurityFilterChain, instancia FirebaseAuthenticationFilter, handlers 401/403
    │   │   │   ├── PokeApiProperties.kt         # @ConfigurationProperties("app.pokeapi"): baseUrl, connectTimeout, readTimeout
    │   │   │   ├── PokeApiClientConfig.kt       # Bean RestClient "pokeApiRestClient" con baseUrl y timeouts
    │   │   │   └── CacheConfig.kt               # @EnableCaching + nombres de cachés (pokemon-page, pokemon-detail, pokemon-names)
    │   │   │
    │   │   ├── common/error/                    # Modelo de error compartido
    │   │   │   ├── ErrorCode.kt                 # enum: código estable + HttpStatus
    │   │   │   ├── ApiException.kt              # open class (errorCode, message); base de excepciones de negocio
    │   │   │   ├── ErrorResponse.kt             # DTO de error + FieldErrorDetail(field, message)
    │   │   │   ├── ErrorResponseWriter.kt       # Escribe ErrorResponse JSON en HttpServletResponse (filtros/handlers de Security)
    │   │   │   └── GlobalExceptionHandler.kt    # @RestControllerAdvice: ApiException + excepciones de Spring MVC + fallback 500
    │   │   │
    │   │   ├── auth/
    │   │   │   ├── AuthenticatedUser.kt              # data class (uid, email?, name?): principal
    │   │   │   ├── FirebaseAuthenticationToken.kt    # Authentication con principal AuthenticatedUser, authority ROLE_USER
    │   │   │   ├── FirebaseAuthenticationException.kt# extends AuthenticationException; lleva ErrorCode
    │   │   │   ├── FirebaseTokenVerifier.kt          # @Component: verifyIdToken + mapeo a ErrorCode (depende de FirebaseAuth)
    │   │   │   ├── FirebaseAuthenticationFilter.kt   # OncePerRequestFilter (NO @Component); usa FirebaseTokenVerifier + entry point
    │   │   │   ├── RestAuthenticationEntryPoint.kt   # 401 JSON (usa ErrorResponseWriter)
    │   │   │   ├── RestAccessDeniedHandler.kt        # 403 JSON (usa ErrorResponseWriter)
    │   │   │   ├── AuthController.kt                 # GET /api/v1/me (adición documentada)
    │   │   │   └── dto/
    │   │   │       └── MeResponse.kt                 # uid, email?, name?
    │   │   │
    │   │   ├── pokemon/
    │   │   │   ├── PokemonController.kt         # GET /pokemon, /pokemon/{id}, /pokemon/search
    │   │   │   ├── PokemonService.kt            # list(limit, offset), getDetail(id), search(name) (usa PokeApiClient + PokemonMapper)
    │   │   │   ├── PokemonMapper.kt             # PokeAPI DTO → DTO propio; parseo de id desde URL
    │   │   │   ├── PokemonAssetUrls.kt          # object: sprite(id) determinista (usado también por favorites)
    │   │   │   ├── PokemonExceptions.kt         # PokemonNotFoundException, ExternalServiceException, ExternalServiceTimeoutException
    │   │   │   ├── client/
    │   │   │   │   ├── PokeApiClient.kt         # @Component: fetchPage, fetchPokemon (@Cacheable), fetchAllNames (@Cacheable); traduce errores
    │   │   │   │   └── dto/
    │   │   │   │       └── PokeApiDtos.kt       # Respuestas crudas de PokéAPI (solo campos usados; internos)
    │   │   │   └── dto/
    │   │   │       └── PokemonResponses.kt      # PokemonSummaryResponse, PokemonPageResponse, PokemonSearchResponse,
    │   │   │                                    # PokemonDetailResponse, AbilityResponse, StatResponse
    │   │   │
    │   │   └── favorites/
    │   │       ├── FavoriteController.kt        # /api/v1/me/favorites (usa @AuthenticationPrincipal; nunca UID del cliente)
    │   │       ├── FavoriteService.kt           # Reglas: duplicado, existencia en PokéAPI, propiedad, normalización PATCH
    │   │       ├── FavoriteMapper.kt            # Entidad → FavoriteResponse
    │   │       ├── FavoriteExceptions.kt        # FavoriteNotFoundException, FavoriteAlreadyExistsException
    │   │       ├── model/
    │   │       │   └── FavoritePokemon.kt       # @Entity tabla favorite_pokemon
    │   │       ├── repository/
    │   │       │   └── FavoritePokemonRepository.kt  # JpaRepository + consultas derivadas filtradas por firebaseUid
    │   │       └── dto/
    │   │           └── FavoriteDtos.kt          # CreateFavoriteRequest, UpdateFavoriteRequest, FavoriteResponse
    │   │
    │   └── resources/
    │       ├── application.yml                  # Config base con variables de entorno y valores por defecto
    │       ├── application-dev.yml              # Perfil IDE: BD en localhost, logs DEBUG, SQL visible
    │       ├── application-docker.yml           # Perfil contenedor: logs INFO, sin detalle de errores
    │       └── db/migration/
    │           └── V1__create_favorite_pokemon.sql   # Tabla, restricción única, CHECK
    │
    └── test/kotlin/com/example/pokedex/         # Pruebas MÍNIMAS (proyecto académico)
        ├── auth/FirebaseAuthenticationFilterTest.kt  # Sin header → continúa; token inválido → 401 con código; válido → principal
        └── favorites/FavoriteServiceTest.kt          # Duplicado → 409; ajeno → 404; PATCH vacío → 400 (Mockito)
```

### Dependencias relevantes entre componentes

```
FavoriteController → FavoriteService → FavoritePokemonRepository (JPA/PostgreSQL)
                                     → PokemonService → PokeApiClient → RestClient(pokeApiRestClient) → PokéAPI
PokemonController  → PokemonService → PokemonMapper
SecurityConfig     → FirebaseAuthenticationFilter → FirebaseTokenVerifier → FirebaseAuth (FirebaseConfig)
                   → RestAuthenticationEntryPoint / RestAccessDeniedHandler → ErrorResponseWriter
GlobalExceptionHandler ← ApiException ← {PokemonNotFound, ExternalService*, FavoriteNotFound, FavoriteAlreadyExists}
```

---

## C. Contrato de integración con el frontend

> Este apartado se replica íntegro en `docs/api-contract.md`.

### C.1 Convenciones generales

| Aspecto | Valor |
|---|---|
| Base URL (emulador Android) | `http://10.0.2.2:8080` (dispositivo físico: IP LAN del equipo) |
| Prefijo | `/api/v1` |
| Formato | JSON UTF-8; `Content-Type: application/json` en POST/PATCH |
| Autenticación | `Authorization: Bearer <FIREBASE_ID_TOKEN>` en **todos** los endpoints `/api/v1/**` |
| Nombres de campos | `camelCase` |
| Nulos | Se serializan explícitamente (`"nickname": null`) |
| Fechas | ISO-8601 UTC (`2026-11-26T15:04:05.123Z`) |
| Nombres Pokémon/tipos/habilidades | Slugs de PokéAPI: minúsculas, inglés, con guiones (`mr-mime`, `special-attack`) |
| IDs | `pokemonId` es el ID numérico de PokéAPI (entero ≥ 1) |
| Mensajes de error | En inglés; el frontend debe basarse en `code`, no en `message` |

### C.2 Formato de error unificado (todas las respuestas ≥ 400)

```json
{
  "timestamp": "2026-11-26T15:04:05.123Z",
  "status": 409,
  "error": "Conflict",
  "code": "FAVORITE_ALREADY_EXISTS",
  "message": "Pokemon 25 is already in your favorites.",
  "path": "/api/v1/me/favorites",
  "details": []
}
```
`details` solo se rellena en `VALIDATION_ERROR`: `[{ "field": "pokemonId", "message": "must be greater than or equal to 1" }]`.

| `code` | HTTP | Cuándo |
|---|---|---|
| `AUTH_TOKEN_MISSING` | 401 | Falta header `Authorization` o no es `Bearer` |
| `AUTH_TOKEN_INVALID` | 401 | Token malformado, firma/audience incorrectos |
| `AUTH_TOKEN_EXPIRED` | 401 | Token expirado → el cliente debe refrescar (`getIdToken(true)`) y **reintentar una vez** |
| `AUTH_TOKEN_REVOKED` | 401 | Token revocado (solo si `check-revoked=true`) |
| `ACCESS_DENIED` | 403 | Acceso denegado por Security (rutas no previstas) |
| `VALIDATION_ERROR` | 400 | Falla Bean Validation o regla (p. ej. PATCH vacío) |
| `MALFORMED_REQUEST` | 400 | JSON ilegible |
| `INVALID_PARAMETER` | 400 | Parámetro con tipo incorrecto (p. ej. `/pokemon/abc`) o `limit`/`offset` fuera de rango |
| `POKEMON_NOT_FOUND` | 404 | El Pokémon no existe en PokéAPI |
| `FAVORITE_NOT_FOUND` | 404 | El favorito no existe **para el usuario autenticado** |
| `RESOURCE_NOT_FOUND` | 404 | Ruta inexistente |
| `METHOD_NOT_ALLOWED` | 405 | Método HTTP no soportado |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | `Content-Type` no soportado |
| `FAVORITE_ALREADY_EXISTS` | 409 | El usuario ya tiene ese Pokémon como favorito |
| `EXTERNAL_SERVICE_ERROR` | 502 | PokéAPI devolvió error o no respondió |
| `EXTERNAL_SERVICE_TIMEOUT` | 504 | PokéAPI superó el tiempo de espera |
| `INTERNAL_ERROR` | 500 | Error no controlado (sin stack trace) |

### C.3 Matriz de autorización

| Endpoint | Auth | Regla de propiedad |
|---|---|---|
| `GET /actuator/health` | Pública | — |
| `GET /api/v1/me` | Bearer | UID del token |
| `GET /api/v1/pokemon`, `/{id}`, `/search` | Bearer | Datos públicos de catálogo |
| `/api/v1/me/favorites/**` | Bearer | Todas las consultas se filtran por el UID del token. Un favorito ajeno es indistinguible de uno inexistente → **404** (nunca 403, para no revelar existencia) |

### C.4 Pokémon

#### `GET /api/v1/pokemon?limit=20&offset=0`
| Parámetro | Tipo | Default | Validación |
|---|---|---|---|
| `limit` | int | 20 | 1–100 |
| `offset` | int | 0 | ≥ 0 |

**200 OK**
```json
{
  "count": 1350,
  "limit": 20,
  "offset": 0,
  "hasMore": true,
  "results": [
    { "id": 1, "name": "bulbasaur", "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/1.png" }
  ]
}
```
`count` = total en PokéAPI. `hasMore` = existe página siguiente. Si `offset ≥ count` → 200 con `results: []`.

#### `GET /api/v1/pokemon/{id}`
`id`: entero ≥ 1. **200 OK**
```json
{
  "id": 25,
  "name": "pikachu",
  "heightMeters": 0.4,
  "weightKilograms": 6.0,
  "baseExperience": 112,
  "types": ["electric"],
  "abilities": [
    { "name": "static", "hidden": false },
    { "name": "lightning-rod", "hidden": true }
  ],
  "stats": [
    { "name": "hp", "baseStat": 35 },
    { "name": "attack", "baseStat": 55 }
  ],
  "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/25.png",
  "artworkUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/25.png"
}
```
`baseExperience` y `artworkUrl` pueden ser `null`. Errores: 400 `INVALID_PARAMETER`, 404 `POKEMON_NOT_FOUND`, 502/504.

#### `GET /api/v1/pokemon/search?name={name}`
`name`: obligatorio, se recorta y se pasa a minúsculas; longitud 2–50. Coincidencia por **prefijo primero**, luego **contiene**; máximo 20 resultados, orden alfabético dentro de cada grupo.

**200 OK**
```json
{
  "query": "pika",
  "results": [
    { "id": 25, "name": "pikachu", "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/25.png" }
  ]
}
```
Sin coincidencias → 200 con `results: []`. Longitud inválida → 400 `VALIDATION_ERROR`/`INVALID_PARAMETER`.
> Nota de implementación: la ruta literal `/pokemon/search` tiene prioridad sobre `/pokemon/{id}`.

### C.5 Identidad

#### `GET /api/v1/me` *(adición, ver C.8)*
**200 OK**
```json
{ "uid": "abc123", "email": "ash@example.com", "name": null }
```
Útil para que Android valide que el backend acepta su token tras el login.

### C.6 Favoritos

**DTO `FavoriteResponse`** (todas las respuestas de favoritos)
```json
{
  "pokemonId": 25,
  "pokemonName": "pikachu",
  "nickname": null,
  "notes": null,
  "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/25.png",
  "createdAt": "2026-11-26T15:04:05.123Z"
}
```
`spriteUrl` se calcula (no se persiste). El UID **nunca** aparece en las respuestas.

| Operación | Request | Éxito | Errores |
|---|---|---|---|
| **Listar** `GET /api/v1/me/favorites` | — | **200** `FavoriteResponse[]` (array JSON plano), orden `createdAt` desc; `[]` si no hay | 401 |
| **Obtener** `GET /api/v1/me/favorites/{pokemonId}` | — | **200** `FavoriteResponse` | 400 `INVALID_PARAMETER`, 401, 404 `FAVORITE_NOT_FOUND` |
| **Crear** `POST /api/v1/me/favorites` | `{ "pokemonId": 25 }` | **201** + header `Location: /api/v1/me/favorites/25` + `FavoriteResponse` | 400 `VALIDATION_ERROR`/`MALFORMED_REQUEST`, 401, 404 `POKEMON_NOT_FOUND`, **409** `FAVORITE_ALREADY_EXISTS`, 502, 504 |
| **Modificar** `PATCH /api/v1/me/favorites/{pokemonId}` | `{ "nickname": "Sparky", "notes": "Starter" }` | **200** `FavoriteResponse` | 400, 401, 404 `FAVORITE_NOT_FOUND` |
| **Eliminar** `DELETE /api/v1/me/favorites/{pokemonId}` | — | **204** sin cuerpo | 401, 404 `FAVORITE_NOT_FOUND` |

**DTOs de entrada y validaciones**

| DTO | Campo | Regla |
|---|---|---|
| `CreateFavoriteRequest` | `pokemonId` | Obligatorio, entero ≥ 1 (se declara nullable en Kotlin para que un campo ausente produzca `VALIDATION_ERROR` y no un error de Jackson). El body **no** acepta UID, nickname ni notes. |
| `UpdateFavoriteRequest` | `nickname` | Opcional, máx. 50 caracteres |
| `UpdateFavoriteRequest` | `notes` | Opcional, máx. 500 caracteres |

**Semántica de PATCH** (decisión para evitar el estado "ausente vs null" de Jackson):
- Campo **ausente o `null`** → no se modifica.
- Campo con **cadena vacía o en blanco** (`""`) → se **borra** (queda `NULL` en BD).
- Cadena con contenido → se recorta (`trim`) y se guarda.
- Body sin ninguno de los dos campos (`{}`) → 400 `VALIDATION_ERROR` ("At least one of nickname or notes must be provided").
- `pokemonId`, `pokemonName` y `createdAt` son inmutables.

**Comportamientos especiales**
- *Duplicado:* `POST` de un Pokémon ya favorito → **409** `FAVORITE_ALREADY_EXISTS` (también ante carrera concurrente, gracias a la restricción única).
- *Pokémon inexistente:* `POST` con ID no existente en PokéAPI → **404** `POKEMON_NOT_FOUND`; no se persiste nada.
- *DELETE no idempotente:* eliminar algo inexistente → 404. El frontend puede tratar 404 como "ya eliminado".
- Todos los endpoints de favoritos operan sobre el UID del token; no existe forma de especificar otro propietario.

### C.7 Ejemplo completo

```http
POST /api/v1/me/favorites HTTP/1.1
Authorization: Bearer <FIREBASE_ID_TOKEN>
Content-Type: application/json

{ "pokemonId": 25 }
```
→ `201 Created` con `FavoriteResponse` (ver C.6).

### C.8 Cambios y adiciones respecto al contrato preliminar (requieren coordinación con el frontend)

| # | Cambio | Motivo | Acción del agente frontend |
|---|---|---|---|
| 1 | Endpoints `/pokemon/**` **requieren** Bearer | Política única y evitar proxy abierto | Usar el mismo interceptor OkHttp para todo |
| 2 | `FavoriteResponse` añade `spriteUrl` y `createdAt` (campos **aditivos**; los 4 del contrato original se mantienen) | Evitar N+1 llamadas para pintar la lista de favoritos | Ignorables si no se usan; incluir en el modelo para usarlos |
| 3 | Nuevo `GET /api/v1/me` | Verificar token extremo a extremo, mostrar email | Opcional |
| 4 | Estructuras de respuesta definidas para list/detail/search (el contrato no las fijaba) | Contrato explícito | Crear DTOs Retrofit equivalentes |
| 5 | Formato de error unificado con `code` estable | Manejo uniforme de errores | Mapear `code` → mensaje UI |
| 6 | Semántica PATCH (`""` borra) | Simplicidad del contrato JSON | Enviar `""` para limpiar nickname/notes |
| 7 | **Ningún path del contrato preliminar ha sido modificado** | — | — |

---

## D. Modelo de datos y persistencia

### D.1 Qué se persiste y qué no
| Dato | ¿Persistido? | Motivo |
|---|---|---|
| `firebaseUid`, `pokemonId` | Sí | Identidad del propietario y referencia al Pokémon |
| `pokemonName` | Sí (snapshot, `NOT NULL`) | Listar favoritos sin llamar a PokéAPI. Se rellena siempre al crear (el backend ya consulta PokéAPI para validar existencia). *Desviación menor:* el requisito lo marcaba opcional; internamente es obligatorio porque el servicio siempre dispone del valor. |
| `nickname`, `notes` | Sí (opcionales) | Metadatos del usuario |
| `createdAt` | Sí | Orden y trazabilidad |
| Tipos, stats, sprites, habilidades | **No** | Se obtienen bajo demanda (y cacheadas) desde PokéAPI; evita duplicación y desincronización |
| Usuarios (email, nombre…) | **No** | Firebase es la fuente de identidad. Una tabla `users` solo se justificaría si se necesitaran perfiles propios, roles o FK con integridad referencial; no es el caso |

### D.2 Entidad `FavoritePokemon` (tabla `favorite_pokemon`)

| Campo Kotlin | Columna | Tipo SQL | Restricciones |
|---|---|---|---|
| `id: Long?` | `id` | `BIGINT GENERATED BY DEFAULT AS IDENTITY` | PK; `GenerationType.IDENTITY` |
| `firebaseUid: String` | `firebase_uid` | `VARCHAR(128)` | `NOT NULL` (128 = longitud máxima del UID de Firebase) |
| `pokemonId: Int` | `pokemon_id` | `INTEGER` | `NOT NULL`, `CHECK (pokemon_id > 0)` |
| `pokemonName: String` | `pokemon_name` | `VARCHAR(100)` | `NOT NULL` |
| `nickname: String?` | `nickname` | `VARCHAR(50)` | nullable |
| `notes: String?` | `notes` | `VARCHAR(500)` | nullable |
| `createdAt: Instant` | `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` |

- **Restricción única:** `CONSTRAINT uk_favorite_user_pokemon UNIQUE (firebase_uid, pokemon_id)`.
- **Índices:** el índice implícito de la restricción única cubre (a) la búsqueda `(uid, pokemonId)` y (b) el filtrado por `uid` (prefijo). No se crean índices adicionales: el volumen por usuario es pequeño y ordenar por `created_at` en memoria de BD es trivial.
- **Relaciones:** ninguna (sin FK). Es una tabla autocontenida.
- **Kotlin/JPA:** clase normal (no `data class`), `var` para `nickname`/`notes`, `id` nullable con valor por defecto `null`, `createdAt = Instant.now()` por defecto; `kotlin-jpa` aporta el constructor sin argumentos y `allOpen` abre la clase.
- **Sin `updatedAt`** (no requerido; añadirlo sería especulativo).

### D.3 Migración `V1__create_favorite_pokemon.sql`
Contenido esperado: `CREATE TABLE favorite_pokemon (...)` con las columnas anteriores, la restricción `uk_favorite_user_pokemon` y el `CHECK`.

### D.4 Repositorio `FavoritePokemonRepository : JpaRepository<FavoritePokemon, Long>`

| Método (consulta derivada) | Uso |
|---|---|
| `findAllByFirebaseUidOrderByCreatedAtDesc(uid): List<FavoritePokemon>` | Listar |
| `findByFirebaseUidAndPokemonId(uid, pokemonId): FavoritePokemon?` | Obtener / modificar |
| `existsByFirebaseUidAndPokemonId(uid, pokemonId): Boolean` | Detección temprana de duplicado |
| `deleteByFirebaseUidAndPokemonId(uid, pokemonId): Long` | Eliminar; retorna nº borrado (0 → 404) |

> **Todos** los métodos incluyen `firebaseUid`: no se expone ningún método por `id` suelto desde el servicio, de modo que es imposible tocar datos de otro usuario por descuido.

### D.5 Estrategia de persistencia y transacciones
- **No** mantener una transacción abierta durante la llamada a PokéAPI: `FavoriteService.create` consulta PokéAPI primero y luego persiste con `saveAndFlush` (transacción propia del repositorio).
- Flujo de creación: (1) `existsBy…` → 409 si ya existe; (2) `PokemonService.getDetail(id)` → 404/502/504; (3) `saveAndFlush(FavoritePokemon(uid, id, name))`; (4) si salta `DataIntegrityViolationException` (carrera) → `FavoriteAlreadyExistsException`.
- `update` y `delete` son `@Transactional`.
- Normalización de `nickname`/`notes` (trim, blanco → `null`) en el servicio.

### D.6 Configuración de PostgreSQL (resumen de `application.yml`)

| Propiedad | Valor |
|---|---|
| `spring.datasource.url` | `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:pokedex}` |
| `spring.datasource.username/password` | `${DB_USER:pokedex}` / `${DB_PASSWORD:pokedex}` |
| `spring.jpa.hibernate.ddl-auto` | `validate` |
| `spring.jpa.open-in-view` | `false` |
| `spring.jpa.properties.hibernate.jdbc.time_zone` | `UTC` |
| `spring.flyway.enabled` | `true` (`locations: classpath:db/migration`) |
| `spring.cache.type` | `simple` |
| `app.firebase.credentials-path` | `${FIREBASE_CREDENTIALS_PATH}` |
| `app.firebase.check-revoked` | `false` |
| `app.pokeapi.base-url` | `${POKEAPI_BASE_URL:https://pokeapi.co/api/v2}` |
| `app.pokeapi.connect-timeout` / `read-timeout` | `3s` / `5s` |
| `management.endpoints.web.exposure.include` | `health` |
| `server.error.include-message` / `include-stacktrace` | `never` / `never` |

**Perfiles:** `dev` (IDE: `DB_HOST=localhost`, `credentials-path` por defecto `./secrets/firebase-service-account.json`, logs DEBUG para `com.example.pokedex`, `spring.jpa.show-sql: true`) y `docker` (logs INFO; las variables llegan desde `compose.yaml`).

---

## E. Desarrollo por fases (con commits integrados — ver F)

**Convenciones de ejecución comunes a todas las fases**
- Trabajar sobre la rama `main`. Antes de cada commit: `./gradlew build -x test` (o `build` completo si hay tests) debe pasar, y `git status` no debe contener `secrets/*`, `.env` ni `build/`.
- Cada fase termina con todos sus criterios de aceptación cumplidos y el árbol de trabajo limpio.

---

### FASE 0 — Andamiaje del proyecto

1. **Objetivo:** proyecto Gradle/Kotlin/Spring Boot que compila y arranca vacío; repositorio Git inicializado.
2. **Archivos:** `build.gradle.kts`, `settings.gradle.kts`, wrapper, `PokedexApplication.kt`, `.gitignore`, `.env.example`, `README.md` (esqueleto), `secrets/.gitkeep`.
3. **Responsabilidades:** ver árbol (B).
4. **Dependencias:** las de A.10 declaradas desde el inicio (el arranque aún no requerirá BD hasta Fase 1; mientras tanto, usar `./gradlew build` como verificación, o excluir temporalmente autoconfiguración de DataSource **solo** si se ejecuta la app; preferible: ejecutar la Fase 1 antes del primer `bootRun`).
5. **Tareas:**
   - `git init`; crear estructura con Initializr o manualmente.
   - Configurar plugins, `jvmToolchain(21)`, `allOpen`, `-Xjsr305=strict`, `bootJar` → `app.jar`, `tasks.jar { enabled = false }`.
   - `PokedexApplication.kt` con `@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])` y `@ConfigurationPropertiesScan`.
   - `.gitignore` con `build/`, `.gradle/`, `.idea/`, `*.iml`, `.env`, `secrets/*` y `!secrets/.gitkeep`.
   - `.env.example` con `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `FIREBASE_CREDENTIALS_PATH`.
   - `README.md` con título y secciones vacías a completar en Fase 7.
6. **Resultado:** `./gradlew build` en verde.
7. **Aceptación:** compila; `.gitignore` efectivo; no hay secretos en el repo.
8. **Dependencias de fase:** ninguna.
9. **Integración frontend:** ninguna.
10. **Verificación:** `./gradlew build -x test`; `git status` limpio tras el commit.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 0.1 | `chore(project): initialize gradle kotlin spring boot project` | Gradle, wrapper, `PokedexApplication.kt`, `.gitignore`, `secrets/.gitkeep` | Al compilar en verde |
| 0.2 | `docs(backend): add readme skeleton and env example` | `README.md`, `.env.example` | Tras 0.1 |

---

### FASE 1 — PostgreSQL local y configuración base

1. **Objetivo:** PostgreSQL en Docker, conexión validada, perfiles y `health` operativos.
2. **Archivos:** `compose.yaml` (solo `db` + volumen `pgdata`), `application.yml`, `application-dev.yml`, `application-docker.yml`.
3. **Responsabilidades:** `compose.yaml` levanta Postgres con healthcheck `pg_isready` y puerto `5432` publicado (necesario para ejecutar desde el IDE); los YAML definen datasource, JPA, Flyway, actuator y perfiles (D.6).
4. **Dependencias:** ya declaradas (JPA, Postgres driver, Flyway, actuator).
5. **Tareas:**
   - `compose.yaml` con imagen `postgres:17`, variables `${POSTGRES_*:-pokedex}`, volumen nombrado, healthcheck (`$${POSTGRES_USER}` con doble `$`).
   - `application.yml` según D.6. Hasta Fase 5 no hay migraciones: dejar `spring.flyway.fail-on-missing-locations: false` (valor por defecto) y comprobar que el arranque no falla.
   - Perfil `dev` con valores por defecto que coinciden con `.env.example`.
6. **Resultado:** `docker compose up -d db` + `./gradlew bootRun --args='--spring.profiles.active=dev'` arrancan y conectan.
7. **Aceptación:** `GET /actuator/health` → `UP` con componente `db` en `UP`.
8. **Dependencias de fase:** Fase 0.
9. **Integración frontend:** ninguna (el puerto 8080 y prefijo `/api/v1` ya quedan fijados).
10. **Verificación:** `curl localhost:8080/actuator/health`; reiniciar el contenedor `db` y comprobar que la app reconecta.

> Nota: sin `FirebaseConfig` todavía, esta fase no requiere credenciales. `SecurityConfig` aún no existe: Spring Security aplicará su configuración por defecto (401 en todo); para comprobar `health` en esta fase, añadir un `SecurityConfig` provisional **no** es necesario: verificar el arranque y la conexión por logs (`HikariPool-1 - Start completed`), y validar `health` íntegramente en la Fase 3.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 1.1 | `build(docker): add postgres service for local development` | `compose.yaml` (solo `db`) | Al levantar `db` sano |
| 1.2 | `feat(config): configure datasource, jpa, flyway and profiles` | `application*.yml` | Cuando la app conecta a la BD |

---

### FASE 2 — Modelo de error unificado

1. **Objetivo:** respuestas de error consistentes antes de crear endpoints.
2. **Archivos:** `common/error/{ErrorCode, ApiException, ErrorResponse, ErrorResponseWriter, GlobalExceptionHandler}.kt`.
3. **Responsabilidades:** `ErrorCode` (código + `HttpStatus`, catálogo completo de C.2); `ApiException(errorCode, message)`; `ErrorResponse` + `FieldErrorDetail`; `ErrorResponseWriter` serializa a JSON con `ObjectMapper` en un `HttpServletResponse`; `GlobalExceptionHandler` mapea:
   `ApiException`, `MethodArgumentNotValidException` (con `details`), `HandlerMethodValidationException` y `ConstraintViolationException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `NoResourceFoundException`, `HttpRequestMethodNotSupportedException`, `HttpMediaTypeNotSupportedException`, y `Exception` (500 genérico, registrando el stack en log pero no devolviéndolo).
4. **Dependencias:** `validation`, `web`.
5. **Tareas:** implementar lo anterior; `path` se toma de `HttpServletRequest.requestURI`; `error` = reason phrase del status; `timestamp` = `Instant.now()`.
   **Pitfall Kotlin:** en DTOs usar `@field:NotNull`, `@field:Size`, etc. (use-site target `field`), de lo contrario la validación no se aplica.
   **Pitfall MVC:** no anotar controladores con `@Validated` si se usan constraints en parámetros (Spring 6.1+ ya valida y lanza `HandlerMethodValidationException`).
6. **Resultado:** formato C.2 disponible globalmente.
7. **Aceptación:** una excepción de prueba (usar un test rápido o el 404 de ruta inexistente) devuelve el JSON de C.2 con `code` correcto; el 500 no filtra stack trace.
8. **Dependencias de fase:** Fase 0 (Fase 1 no es técnicamente requerida).
9. **Integración frontend:** define el formato de error que Retrofit deberá parsear.
10. **Verificación:** `GET /ruta-inexistente` → `RESOURCE_NOT_FOUND`; `POST` con JSON roto → `MALFORMED_REQUEST` (estas verificaciones se completan tras la Fase 3 porque Security protegerá las rutas; hasta entonces basta con el test de arranque y revisión de código).

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 2.1 | `feat(common): add unified error model and global exception handler` | Los 5 archivos de `common/error` | Al compilar y comprobar un caso de error |

---

### FASE 3 — Firebase Admin SDK y Spring Security

1. **Objetivo:** autenticar peticiones con Firebase ID Tokens y proteger `/api/v1/**`.
2. **Archivos:** `config/{FirebaseProperties, FirebaseConfig, SecurityConfig}.kt`; `auth/{AuthenticatedUser, FirebaseAuthenticationToken, FirebaseAuthenticationException, FirebaseTokenVerifier, FirebaseAuthenticationFilter, RestAuthenticationEntryPoint, RestAccessDeniedHandler, AuthController}.kt`; `auth/dto/MeResponse.kt`; `auth/FirebaseAuthenticationFilterTest.kt`.
3. **Responsabilidades:** según el árbol (B) y A.5.
4. **Dependencias:** `firebase-admin`, `spring-boot-starter-security`, `spring-security-test`, `mockito-kotlin`.
5. **Tareas:**
   - **3.a (Firebase):** `FirebaseProperties`, `FirebaseConfig` (beans, guardia de doble init, fallo rápido si falta el JSON). Crear/descargar la cuenta de servicio del proyecto Firebase y colocarla en `secrets/firebase-service-account.json`.
   - **3.b (Security):** `AuthenticatedUser`, `FirebaseAuthenticationToken`, `FirebaseAuthenticationException`, `FirebaseTokenVerifier` (tabla de mapeo A.5), `FirebaseAuthenticationFilter` (con `shouldNotFilter` para `/actuator/**`), `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`, `SecurityConfig` (reglas A.5, `/error` permitido).
   - **3.c (`/me`):** `AuthController` + `MeResponse`, leyendo `@AuthenticationPrincipal AuthenticatedUser`.
   - Prueba mínima del filtro (sin header → sigue; token inválido → 401 con `AUTH_TOKEN_INVALID`; token válido → principal con el UID).
   - Nunca registrar el token en logs; a lo sumo el UID en nivel DEBUG.
6. **Resultado:** `/api/v1/**` exige token válido; `GET /api/v1/me` devuelve la identidad.
7. **Aceptación:**
   - Sin header → `401 AUTH_TOKEN_MISSING`; token basura → `401 AUTH_TOKEN_INVALID`; token expirado → `401 AUTH_TOKEN_EXPIRED`.
   - Token válido → `200` en `/api/v1/me` con el UID correcto.
   - `/actuator/health` accesible sin token.
8. **Dependencias de fase:** Fases 0, 1 y 2.
9. **Integración frontend:** el agente frontend puede ya integrar login Firebase + interceptor Bearer y probar `GET /api/v1/me`.
10. **Verificación (sin Android):** crear un usuario email/contraseña en la consola de Firebase (habilitar el proveedor Email/Password) y obtener un ID Token por REST:
    `POST https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=<WEB_API_KEY>` con `{ "email": "...", "password": "...", "returnSecureToken": true }` → campo `idToken`. Documentar este procedimiento en el README. Probar con `curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/v1/me`.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 3.1 | `feat(auth): integrate firebase admin sdk` | `FirebaseProperties`, `FirebaseConfig` | La app arranca con credenciales válidas y falla claro sin ellas |
| 3.2 | `feat(security): validate firebase id tokens with spring security` | `SecurityConfig`, filtro, verificador, token, excepción, handlers, test del filtro | Los 3 casos 401 y el caso válido comprobados |
| 3.3 | `feat(auth): add authenticated user endpoint` | `AuthController`, `MeResponse` | `/me` devuelve el UID del token |

---

### FASE 4 — Módulo Pokémon (integración con PokéAPI)

1. **Objetivo:** exponer el catálogo vía endpoints propios.
2. **Archivos:** `config/{PokeApiProperties, PokeApiClientConfig, CacheConfig}.kt`; `pokemon/PokemonExceptions.kt`, `pokemon/PokemonAssetUrls.kt`, `pokemon/client/PokeApiClient.kt`, `pokemon/client/dto/PokeApiDtos.kt`, `pokemon/dto/PokemonResponses.kt`, `pokemon/PokemonMapper.kt`, `pokemon/PokemonService.kt`, `pokemon/PokemonController.kt`.
3. **Responsabilidades (detalle):**
   - `PokeApiClientConfig`: `RestClient` con `baseUrl`, `Accept: application/json`, `User-Agent` identificable y timeouts desde `PokeApiProperties` (usar `RestClient.Builder` + `ClientHttpRequestFactorySettings` de Boot 3.4+; verificar la API exacta de la versión usada).
   - `PokeApiClient`: `fetchPage(limit, offset)` → `GET /pokemon?limit&offset`; `fetchPokemon(id)` → `GET /pokemon/{id}`; `fetchAllNames()` → `GET /pokemon?limit=100000&offset=0`. Traducción de errores: 404 → `PokemonNotFoundException`; otros estados o `RestClientException` → `ExternalServiceException`; `ResourceAccessException` cuya causa sea `SocketTimeoutException` o `java.net.http.HttpTimeoutException` → `ExternalServiceTimeoutException`.
   - `PokemonMapper`: extrae `id` de la URL con regex `/pokemon/(\d+)/?$`; convierte `height` (dm) → `heightMeters` = dm/10.0 y `weight` (hg) → `weightKilograms` = hg/10.0; `spriteUrl` = `sprites.front_default` ?: `PokemonAssetUrls.sprite(id)`; `artworkUrl` = `sprites.other["official-artwork"].front_default` (nullable).
   - `PokemonService`: `list`, `getDetail`, `search` (normaliza, valida largo ya en controller; prefijo primero, luego contiene, orden alfabético, máx. 20, sobre `fetchAllNames()` cacheado).
   - `PokemonController`: `@RequestParam(defaultValue = "20") @Min(1) @Max(100) limit`, `@RequestParam(defaultValue = "0") @Min(0) offset`, `@PathVariable @Min(1) id`, `@RequestParam @Size(min = 2, max = 50) name`.
4. **Dependencias:** `spring-boot-starter-cache` (si no estaba), `web`, `validation`.
5. **Tareas:** implementar por subpasos con commits separados (abajo). Los DTOs crudos incluyen solo los campos usados; Jackson ignora el resto.
6. **Resultado:** los tres endpoints de C.4 funcionales y cacheados.
7. **Aceptación:**
   - `GET /pokemon?limit=5` devuelve 5 resultados con `id` y `spriteUrl` correctos.
   - `GET /pokemon/25` → `pikachu`, tipo `electric`.
   - `GET /pokemon/9999999` → 404 `POKEMON_NOT_FOUND`; `/pokemon/abc` → 400 `INVALID_PARAMETER`; `limit=0` → 400.
   - `GET /pokemon/search?name=pika` incluye `pikachu`; `name=a` → 400.
   - Con PokéAPI inaccesible (p. ej. `POKEMON_BASE_URL` inválida) → 502; con timeout forzado (`read-timeout` mínimo) → 504.
   - La segunda llamada idéntica es notablemente más rápida (caché).
8. **Dependencias de fase:** Fases 2 y 3.
9. **Integración frontend:** el agente frontend ya puede implementar listado paginado, detalle y búsqueda.
10. **Verificación:** `curl` con token (ver Fase 3, punto 10) para cada caso anterior.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 4.1 | `feat(pokemon): implement pokeapi client and response mapping` | Properties, RestClient config, `PokeApiClient`, DTOs crudos, mapper, DTOs propios, excepciones, `PokemonAssetUrls` | Cliente compila y un test manual/`CommandLineRunner` temporal (no commiteado) obtiene un Pokémon |
| 4.2 | `feat(pokemon): expose list, detail and search endpoints` | `PokemonService`, `PokemonController` | Los casos de aceptación 1–5 funcionan |
| 4.3 | `perf(pokemon): cache pokeapi responses in memory` | `CacheConfig`, `@Cacheable` en el cliente | Se observa la mejora y las excepciones no se cachean |

---

### FASE 5 — Módulo Favoritos

1. **Objetivo:** CRUD de favoritos con aislamiento por usuario y unicidad en BD.
2. **Archivos:** `resources/db/migration/V1__create_favorite_pokemon.sql`; `favorites/model/FavoritePokemon.kt`; `favorites/repository/FavoritePokemonRepository.kt`; `favorites/dto/FavoriteDtos.kt`; `favorites/FavoriteExceptions.kt`; `favorites/FavoriteMapper.kt`; `favorites/FavoriteService.kt`; `favorites/FavoriteController.kt`; `favorites/FavoriteServiceTest.kt`.
3. **Responsabilidades:** ver B y D.
4. **Dependencias:** Flyway, JPA, `PokemonService`, `AuthenticatedUser`.
5. **Tareas:**
   - Crear migración V1 y entidad; con `ddl-auto: validate` el arranque debe confirmar que entidad y esquema coinciden.
   - Repositorio con los 4 métodos de D.4.
   - Servicio: `list(uid)`, `get(uid, pokemonId)`, `create(uid, pokemonId)` (flujo D.5), `update(uid, pokemonId, request)` (semántica PATCH de C.6), `delete(uid, pokemonId)` (0 borrados → `FavoriteNotFoundException`).
   - Controlador: devuelve `201` + `Location` en POST, `204` en DELETE; el UID siempre de `@AuthenticationPrincipal`.
   - DTOs con `@field:` y `pokemonId: Int?` en `CreateFavoriteRequest`.
   - Pruebas mínimas del servicio (duplicado, ajeno, PATCH vacío).
6. **Resultado:** los 5 endpoints de C.6 completos.
7. **Aceptación:**
   - POST 25 → 201 con `pokemonName: "pikachu"`; segundo POST → 409.
   - POST 9999999 → 404 `POKEMON_NOT_FOUND` y **no** se crea fila.
   - PATCH cambia `nickname`/`notes`; `""` los borra; `{}` → 400.
   - GET lista ordenada por `createdAt` desc; GET por ID → 200; DELETE → 204; luego GET → 404.
   - Con dos usuarios distintos: el usuario B no ve, lee, modifica ni borra favoritos de A (404).
   - Dos POST simultáneos del mismo Pokémon → uno 201 y otro 409.
8. **Dependencias de fase:** Fases 1, 3 y 4.
9. **Integración frontend:** el frontend puede completar la pantalla de favoritos y el botón "añadir/quitar".
10. **Verificación:** secuencia `curl` con dos tokens (usuarios A y B) y consulta SQL directa (`SELECT * FROM favorite_pokemon;`) para confirmar el `firebase_uid` almacenado.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 5.1 | `feat(favorites): add favorite entity, repository and flyway migration` | V1 SQL, entidad, repositorio | Arranca con `validate` y se crea la tabla con la restricción única |
| 5.2 | `feat(favorites): implement favorites service with ownership rules` | DTOs, excepciones, mapper, servicio, test de servicio | Tests del servicio en verde |
| 5.3 | `feat(favorites): expose favorites rest endpoints` | `FavoriteController` | Criterios de aceptación 1–6 comprobados |

---

### FASE 6 — Dockerización completa

1. **Objetivo:** `docker compose up --build` levanta backend + PostgreSQL.
2. **Archivos:** `Dockerfile`, `.dockerignore`, `compose.yaml` (se amplía), `application-docker.yml` (si requiere ajustes), `.env.example` (actualizar).
3. **Responsabilidades:**
   - **Dockerfile multi-stage:**
     - *build:* `eclipse-temurin:21-jdk`; copiar primero `gradlew`, `gradle/`, `build.gradle.kts`, `settings.gradle.kts` y resolver dependencias (capa cacheable); luego `src/` y `./gradlew bootJar -x test --no-daemon`.
     - *runtime:* `eclipse-temurin:21-jre`; usuario no-root; copiar solo `app.jar`; `EXPOSE 8080`; `ENTRYPOINT ["java","-jar","/app/app.jar"]`. **Sin** credenciales en la imagen.
   - **`compose.yaml` (servicio `backend`):** `build: .`, `depends_on: db: condition: service_healthy`, `ports: "8080:8080"`, `restart: unless-stopped`, `secrets: [firebase_service_account]`, `environment`:
     `SPRING_PROFILES_ACTIVE=docker`, `DB_HOST=db`, `DB_PORT=5432`, `DB_NAME=${POSTGRES_DB:-pokedex}`, `DB_USER=${POSTGRES_USER:-pokedex}`, `DB_PASSWORD=${POSTGRES_PASSWORD:-pokedex}`, `FIREBASE_CREDENTIALS_PATH=/run/secrets/firebase_service_account`.
     Sección `secrets: firebase_service_account: file: ./secrets/firebase-service-account.json`; sección `volumes: pgdata:`.
   - Comunicación entre contenedores: red por defecto de Compose; el backend usa el hostname `db`.
   - Verificar que el fichero montado como secret es legible por el usuario no-root del contenedor (los secrets de Compose basados en fichero se montan con permisos de lectura); si no, ajustar `mode` en el secret.
4. **Dependencias:** Docker/Compose instalados.
5. **Tareas:** crear/ajustar los archivos; healthcheck opcional del backend contra `/actuator/health` solo si la imagen runtime dispone de `curl`/`wget` (verificar; si no, omitirlo).
6. **Resultado:** arranque completo con un único comando.
7. **Aceptación:** `docker compose up --build` deja ambos servicios `running`; `GET /actuator/health` → `UP`; la imagen no contiene el JSON de Firebase (`docker run --rm <img> ls /` / revisión de capas).
8. **Dependencias de fase:** Fases 1–5.
9. **Integración frontend:** URL base estable `http://<host>:8080/api/v1` para el emulador (`10.0.2.2`) o IP LAN.
10. **Verificación:** flujo completo de Fase 5 contra el contenedor; `docker compose down` (sin `-v`) + `up` y comprobar que los favoritos persisten.

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 6.1 | `build(docker): containerize backend and postgres` | `Dockerfile`, `.dockerignore`, `compose.yaml` completo, `.env.example` | `docker compose up --build` funciona y `health` está `UP` |

---

### FASE 7 — Documentación y cierre

1. **Objetivo:** documentación ejecutable y contrato final para el frontend.
2. **Archivos:** `README.md` (completo), `docs/api-contract.md`.
3. **Responsabilidades:**
   - `README.md`: requisitos, estructura, variables de entorno (tabla), cómo obtener la cuenta de servicio y colocarla en `secrets/`, **ejecución con Docker** (`docker compose up --build`), **ejecución desde el IDE** (ver abajo), cómo obtener un ID Token de prueba (Fase 3, punto 10), tabla de endpoints resumida, sección "Decisiones y desviaciones" (incluye A.8, C.8 y la nota sobre `pokemonName` NOT NULL), troubleshooting (audience incorrecta por proyecto Firebase distinto, `secrets` ausente, puertos ocupados, `down -v` borra datos).
   - `docs/api-contract.md`: copia fiel de la sección C.
4. **Dependencias:** ninguna nueva.
5. **Tareas:** redactar; revisar que los ejemplos JSON coinciden con las respuestas reales.
6. **Resultado:** un tercero puede levantar y probar el backend leyendo solo el README.
7. **Aceptación:** seguir el README desde cero (clon limpio) conduce a un backend operativo.
8. **Dependencias de fase:** todas.
9. **Integración frontend:** entrega de `docs/api-contract.md` al agente frontend.
10. **Verificación:** ejecutar la validación final (sección G) completa.

**Ejecución desde el IDE con PostgreSQL en Docker (para el README):**
1. `docker compose up -d db` (Postgres expuesto en `localhost:5432`).
2. Colocar `secrets/firebase-service-account.json`.
3. En IntelliJ: *Run configuration* de `PokedexApplication` con *Active profiles* = `dev` (y, si difieren de los valores por defecto, variables `DB_*` y `FIREBASE_CREDENTIALS_PATH`); *working directory* = raíz del proyecto (para que la ruta relativa `./secrets/...` resuelva). Alternativa por consola: `./gradlew bootRun --args='--spring.profiles.active=dev'`.
4. No ejecutar a la vez el servicio `backend` de Compose (puerto 8080).

**Commits:**
| # | Mensaje | Contenido | Cuándo |
|---|---|---|---|
| 7.1 | `docs(backend): document api endpoints and local setup` | `README.md`, `docs/api-contract.md` | Documentación revisada contra el comportamiento real |
| 7.2 | `fix(backend): address issues found in final validation` | Solo si la validación G detecta fallos (un commit por problema distinto, mensajes `fix(<módulo>): ...`) | Tras corregir y repetir la comprobación |
| 7.3 | *(tag)* `git tag -a v1.0.0 -m "Backend MVP"` | — | Tras pasar toda la validación G |

---

## F. Estrategia de commits Git

### F.1 Reglas
1. **Un commit = una unidad funcional coherente y verificable** (compila, hace algo comprobable). No por archivo; no acumular funcionalidades terminadas.
2. **Cada fase tiene uno o varios puntos de control** (tablas de la sección E). El agente **ejecuta** `git add` + `git commit`, no los sugiere.
3. **Conventional Commits** en inglés: `tipo(alcance): descripción` en imperativo, minúsculas, sin punto final, ≤ 72 caracteres. Tipos usados: `feat`, `fix`, `build`, `chore`, `docs`, `perf`, `test`. Alcances: `project`, `config`, `common`, `auth`, `security`, `pokemon`, `favorites`, `docker`, `backend`.
4. Las pruebas viajan **en el mismo commit** que la funcionalidad que verifican.
5. **Antes de cada commit:** (a) compilación en verde; (b) criterio del punto de control cumplido; (c) `git status`/`git diff --staged` sin secretos (`secrets/*.json`, `.env`), sin `build/`, sin código temporal de depuración.
6. Si una verificación falla tras el commit, corregir con un commit `fix(...)` nuevo (no reescribir historia compartida).
7. Trabajo directo en `main` (proyecto de un solo agente); el tag `v1.0.0` marca la entrega.

### F.2 Secuencia completa esperada (17 commits)

| Orden | Fase | Mensaje |
|---|---|---|
| 1 | 0 | `chore(project): initialize gradle kotlin spring boot project` |
| 2 | 0 | `docs(backend): add readme skeleton and env example` |
| 3 | 1 | `build(docker): add postgres service for local development` |
| 4 | 1 | `feat(config): configure datasource, jpa, flyway and profiles` |
| 5 | 2 | `feat(common): add unified error model and global exception handler` |
| 6 | 3 | `feat(auth): integrate firebase admin sdk` |
| 7 | 3 | `feat(security): validate firebase id tokens with spring security` |
| 8 | 3 | `feat(auth): add authenticated user endpoint` |
| 9 | 4 | `feat(pokemon): implement pokeapi client and response mapping` |
| 10 | 4 | `feat(pokemon): expose list, detail and search endpoints` |
| 11 | 4 | `perf(pokemon): cache pokeapi responses in memory` |
| 12 | 5 | `feat(favorites): add favorite entity, repository and flyway migration` |
| 13 | 5 | `feat(favorites): implement favorites service with ownership rules` |
| 14 | 5 | `feat(favorites): expose favorites rest endpoints` |
| 15 | 6 | `build(docker): containerize backend and postgres` |
| 16 | 7 | `docs(backend): document api endpoints and local setup` |
| 17 | 7 | *(condicional)* `fix(...)` + tag `v1.0.0` |

---

## G. Validación final

Sustituir `$TOKEN_A` y `$TOKEN_B` por ID Tokens de dos usuarios distintos (procedimiento en Fase 3, punto 10). Ejecutar contra `docker compose up --build`.

| # | Comprobación | Cómo | Resultado esperado |
|---|---|---|---|
| 1 | Inicio correcto de Spring Boot | `docker compose logs backend` | `Started PokedexApplication`, sin excepciones |
| 2 | Conexión a PostgreSQL + Flyway + validate | `curl localhost:8080/actuator/health`; logs de Flyway | `status: UP`, migración V1 aplicada, esquema validado |
| 3 | Validación de ID Tokens | `curl -H "Authorization: Bearer $TOKEN_A" localhost:8080/api/v1/me` | 200 con el UID de A |
| 4 | Rechazo de tokens | Sin header / `Bearer basura` / token expirado | 401 con `AUTH_TOKEN_MISSING` / `AUTH_TOKEN_INVALID` / `AUTH_TOKEN_EXPIRED` |
| 5 | Protección de endpoints | Llamar `/api/v1/pokemon` y `/api/v1/me/favorites` sin token | 401; solo `/actuator/health` es público |
| 6 | Consumo de PokéAPI | `GET /api/v1/pokemon?limit=5`, `/pokemon/25`, `/pokemon/search?name=pika` | Datos correctos conforme a C.4 |
| 7 | CRUD de favoritos | POST 25 → GET lista → GET 25 → PATCH → DELETE → GET 25 | 201 → 200 → 200 → 200 → 204 → 404 |
| 8 | Duplicados | POST 25 dos veces | 201 y luego 409 `FAVORITE_ALREADY_EXISTS` |
| 9 | Pokémon inexistente | POST `{"pokemonId": 9999999}` | 404 `POKEMON_NOT_FOUND`, sin fila nueva |
| 10 | Aislamiento por usuario | A crea 25; con `$TOKEN_B`: GET lista, GET 25, PATCH 25, DELETE 25 | `[]`, 404, 404, 404; el favorito de A intacto |
| 11 | Imposibilidad de suplantar UID | Enviar `firebaseUid` en el body del POST | Ignorado; la fila se guarda con el UID del token |
| 12 | Manejo de errores | Body JSON roto; `/pokemon/abc`; `limit=0`; `name=a`; PATCH `{}`; ruta inexistente; método no permitido | 400 `MALFORMED_REQUEST` / 400 `INVALID_PARAMETER` / 400 / 400 / 400 `VALIDATION_ERROR` / 404 `RESOURCE_NOT_FOUND` / 405 — siempre con el formato C.2 y sin stack trace |
| 13 | Errores externos | Reiniciar con `POKEAPI_BASE_URL` inválida; con `read-timeout` mínimo | 502 `EXTERNAL_SERVICE_ERROR` / 504 `EXTERNAL_SERVICE_TIMEOUT` |
| 14 | Persistencia entre reinicios | `docker compose down` (sin `-v`) → `up` → `GET /me/favorites` | Favoritos intactos (volumen `pgdata`) |
| 15 | Ejecución con Docker Compose | Clon limpio + `secrets/` + `docker compose up --build` | Ambos servicios operativos |
| 16 | Ejecución desde IDE | `docker compose up -d db` + perfil `dev` | Arranca y conecta a `localhost:5432` |
| 17 | Higiene del repositorio | `git log --oneline`, `git status`, búsqueda de secretos | Historial según F.2; sin secretos versionados; árbol limpio |

**Definición de "terminado":** las 17 comprobaciones superan el resultado esperado, `docs/api-contract.md` coincide con el comportamiento real y el tag `v1.0.0` está creado.

---

## Apéndice — Nota para la coordinación con el agente frontend

- Contrato único de referencia: `docs/api-contract.md` (sección C).
- Antes de implementar nada contrario a la sección C.8 (cambios/adiciones), el agente ejecutor del frontend debe confirmar que ha asimilado esas decisiones.
- Para desarrollo con HTTP en claro (sin TLS) Android requiere `networkSecurityConfig`/`usesCleartextTraffic` limitado a debug; es responsabilidad del frontend.
- El backend no ofrece login, registro, refresh ni logout: toda la gestión de sesión es de Firebase en el cliente.
