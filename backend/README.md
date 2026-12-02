# Pokédex — Backend (Kotlin + Spring Boot)

API REST que usa la app Android. Expone el catálogo de Pokémon (a partir de [PokéAPI](https://pokeapi.co)),
guarda los **favoritos** de cada usuario en **PostgreSQL** y valida la identidad con **Firebase Authentication**.

| Tema | Decisión |
|---|---|
| Arquitectura | Monolito modular ligero (`auth`, `pokemon`, `favorites`, `config`, `common`) con capas `Controller → Service → Repository/Client` |
| Lenguaje / JVM | Kotlin 2.2 · JDK 17 |
| Framework | Spring Boot 3.5 (Web MVC, Security, Data JPA, Validation, Cache, Actuator) |
| Persistencia | PostgreSQL 17 + Hibernate (solo valida) + **Flyway** (única autoridad del esquema) |
| Autenticación | Firebase Admin SDK verifica el ID Token enviado como `Authorization: Bearer <token>` |
| Cliente externo | `RestClient` hacia PokéAPI, con timeouts y caché en memoria |
| Puerto / prefijo | `8080` · `/api/v1` |

---

## 1. Requisitos

- JDK 17 (o superior).
- Docker Desktop (para PostgreSQL o para levantar todo con Compose).
- Un proyecto de Firebase con **Authentication → Email/Password** habilitado.

## 2. Estructura

```
backend/
├── build.gradle.kts          # Dependencias, toolchain, bootJar -> app.jar
├── compose.yaml              # PostgreSQL + backend
├── Dockerfile                # Multi-stage, usuario no-root, sin credenciales
├── .env.example              # Plantilla de variables
├── docs/api-contract.md      # Contrato completo de la API (lo usa la app Android)
├── secrets/                  # Aquí va firebase-service-account.json (ignorado por Git)
└── src/main/kotlin/com/example/pokedex/
    ├── PokedexApplication.kt
    ├── config/               # Firebase, Security, RestClient de PokéAPI, caché, propiedades
    ├── common/error/         # ErrorCode, ApiException, ErrorResponse, GlobalExceptionHandler
    ├── auth/                 # Filtro Firebase, verificador de token, entry points 401/403, GET /me
    ├── pokemon/              # Cliente PokéAPI, mapper, servicio, controlador
    └── favorites/            # Entidad JPA, repositorio, servicio con reglas de propiedad, controlador
```

Reglas de dependencia: `pokemon` no conoce `favorites`; `auth` no conoce a nadie; ningún controlador usa
repositorios; el UID **solo** sale de `@AuthenticationPrincipal` (nunca del body, query o path).

## 3. Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5432` / `pokedex` | Conexión a PostgreSQL |
| `DB_USER` / `DB_PASSWORD` | `pokedex` / `pokedex` | Credenciales de PostgreSQL |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `pokedex` | Usadas por `compose.yaml` |
| `FIREBASE_CREDENTIALS_PATH` | `./secrets/firebase-service-account.json` (perfil `dev`) | JSON de la cuenta de servicio |
| `POKEAPI_BASE_URL` | `https://pokeapi.co/api/v2` | URL de PokéAPI |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (IDE) o `docker` (contenedor) |

## 4. Cuenta de servicio de Firebase

1. Firebase Console → ⚙️ *Configuración del proyecto* → *Cuentas de servicio* → **Generar nueva clave privada**.
2. Guardar el archivo como `backend/secrets/firebase-service-account.json`.
3. **Debe ser el mismo proyecto Firebase** que el `google-services.json` de la app Android; si no,
   la verificación falla (audience incorrecta) y todo responde `401 AUTH_TOKEN_INVALID`.

> El backend **falla rápido** al arrancar si el archivo no existe, con un mensaje que explica qué hacer.
> El JSON nunca se versiona ni se copia a la imagen Docker (se monta como *secret* de Compose).

## 5. Ejecución

### Opción A — Todo con Docker

```powershell
cd backend
docker compose up --build
```

Comprobar: <http://localhost:8080/actuator/health> → `{"status":"UP"}`.
`docker compose down` detiene todo **conservando** los datos (volumen `pgdata`); `down -v` los borra.

### Opción B — Backend desde el IDE y PostgreSQL en Docker

```powershell
cd backend
docker compose up -d db
.\gradlew.bat bootRun
```

En IntelliJ: ejecutar `PokedexApplication` con *working directory* = carpeta `backend`
(el perfil `dev` es el predeterminado). No ejecutar a la vez el servicio `backend` de Compose (puerto 8080).

### Datos de demostración (precargados)

Al arrancar con Docker Compose (o con el perfil `dev`) el backend crea automáticamente **tres usuarios en
Firebase** y sus **favoritos en PostgreSQL**, para poder presentar la app sin preparar nada:

| Usuario | Correo | Contraseña | Favoritos precargados |
|---|---|---|---|
| Ash Ketchum | `ash@pokedex.test` | `Pikachu123` | Pikachu ("Sparky"), Charizard, Bulbasaur, Squirtle, Snorlax |
| Misty | `misty@pokedex.test` | `Starmie123` | Starmie, Psyduck, Lapras, Gyarados |
| Brock | `brock@pokedex.test` | `Onix12345` | Onix, Geodude, Zubat |

- Es **idempotente**: reiniciar o volver a hacer `docker compose up` no duplica nada; si se borran los
  favoritos de un usuario demo, se vuelven a cargar en el siguiente arranque.
- Si el correo ya estaba registrado a mano en Firebase, se reutiliza esa cuenta.
- Para desactivarlo: `APP_DEMO_ENABLED=false` (en `.env` o como variable de entorno).
- Los datos están en [`DemoData.kt`](src/main/kotlin/com/example/pokedex/demo/DemoData.kt). Son cuentas de
  **prueba**: no usar esas contraseñas para nada real.

> Requiere la cuenta de servicio de Firebase (sección 4): con ella el backend tiene permiso para crear usuarios.

## 6. Probar con un token real (sin Android)

1. Crear un usuario email/contraseña en Firebase Console → Authentication.
2. Obtener un ID Token (la *Web API Key* está en la configuración del proyecto):

```powershell
$body = @{ email = "ash@example.com"; password = "pikachu123"; returnSecureToken = $true } | ConvertTo-Json
$TOKEN = (Invoke-RestMethod -Method Post -ContentType "application/json" -Body $body `
  -Uri "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=<WEB_API_KEY>").idToken
```

3. Llamar a la API:

```powershell
Invoke-RestMethod -Headers @{ Authorization = "Bearer $TOKEN" } http://localhost:8080/api/v1/me
Invoke-RestMethod -Headers @{ Authorization = "Bearer $TOKEN" } "http://localhost:8080/api/v1/pokemon?limit=5"
```

## 7. Endpoints

Todos los `/api/v1/**` exigen `Authorization: Bearer <FIREBASE_ID_TOKEN>`. Detalle completo en
[`docs/api-contract.md`](docs/api-contract.md).

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/actuator/health` | Estado (público) |
| GET | `/api/v1/me` | `{ uid, email, name }` |
| GET | `/api/v1/pokemon?limit=20&offset=0` | Página `{ count, limit, offset, hasMore, results[] }` |
| GET | `/api/v1/pokemon/{id}` | Detalle (tipos, habilidades, stats, altura en m, peso en kg, imágenes) |
| GET | `/api/v1/pokemon/search?name=pika` | `{ query, results[] }` (prefijo primero, luego contiene; máx. 20) |
| GET | `/api/v1/me/favorites` | Lista de favoritos del usuario (más recientes primero) |
| GET | `/api/v1/me/favorites/{pokemonId}` | Un favorito o `404 FAVORITE_NOT_FOUND` |
| POST | `/api/v1/me/favorites` `{ "pokemonId": 25 }` | `201` + `Location` · `409` si ya existe · `404` si el Pokémon no existe |
| PATCH | `/api/v1/me/favorites/{pokemonId}` `{ "nickname", "notes" }` | `200` (ausente = no cambia, `""` = borra) |
| DELETE | `/api/v1/me/favorites/{pokemonId}` | `204` |

Todas las respuestas de error tienen el mismo formato:

```json
{ "timestamp": "2026-11-26T15:04:05.123Z", "status": 409, "error": "Conflict",
  "code": "FAVORITE_ALREADY_EXISTS", "message": "Pokemon 25 is already in your favorites.",
  "path": "/api/v1/me/favorites", "details": [] }
```

## 8. Pruebas

```powershell
.\gradlew.bat test                      # pruebas unitarias (filtro Firebase y servicio de favoritos)
docker compose up -d db
$env:POKEDEX_IT = "true"; .\gradlew.bat test   # + prueba de extremo a extremo (PostgreSQL real + PokéAPI real)
```

`ApiIntegrationTest` levanta Spring Boot completo y recorre: 401 sin token / token inválido / expirado,
catálogo, errores 400/404, CRUD de favoritos, duplicados (409), Pokémon inexistente, `PATCH {}` y
**aislamiento entre dos usuarios**. Solo se simula Firebase.

## 9. Decisiones y desviaciones respecto al plan

| # | Decisión | Motivo |
|---|---|---|
| 1 | **JDK 17** en lugar de 21 | Es el JDK instalado en los equipos del curso; Spring Boot 3.5 lo soporta. Cambiar a 21 es solo editar `jvmToolchain` y la imagen del Dockerfile. |
| 2 | **Kotlin 2.2.21** (no el 1.9.25 de Initializr) | Misma versión de Kotlin en backend y Android. |
| 3 | `spring.profiles.default: dev` | `bootRun` / IDE funcionan sin argumentos; Docker fija `docker`. |
| 4 | `/pokemon/**` requiere token (A.8) | Una sola regla para `/api/v1/**` y evitar un proxy abierto a PokéAPI. |
| 5 | `pokemonName` es `NOT NULL` | El servicio siempre lo conoce porque valida el Pokémon contra PokéAPI antes de guardar. |
| 6 | `GET /api/v1/me` adicional | Permite verificar el token extremo a extremo. |
| 7 | Prueba de integración adicional (`ApiIntegrationTest`) | Validación automática de la sección G del plan; se activa con `POKEDEX_IT=true`. |
| 8 | Módulo `demo` con usuarios y favoritos precargados | Presentación rápida: la app tiene datos apenas se levanta con Docker Compose. |

## 10. Problemas frecuentes

| Síntoma | Causa / solución |
|---|---|
| `Firebase service account file not found` al arrancar | Falta `secrets/firebase-service-account.json` o la ruta de `FIREBASE_CREDENTIALS_PATH`. |
| Todo responde `401 AUTH_TOKEN_INVALID` | El token es de otro proyecto Firebase distinto al de la cuenta de servicio. |
| `401 AUTH_TOKEN_EXPIRED` | Los ID Tokens duran ~1 h; la app los refresca sola (`getIdToken(true)`). |
| `Connection refused` a PostgreSQL | `docker compose up -d db` no está corriendo o el puerto 5432 está ocupado. |
| Puerto 8080 ocupado | Otro backend (IDE o Compose) ya está corriendo. |
| `502 EXTERNAL_SERVICE_ERROR` / `504` | PokéAPI no responde o no hay Internet. |
