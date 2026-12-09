# Contrato de API — Pokédex backend

> Copia fiel de la sección C de `docs/plan-backend-pokedex.md`. Es el contrato que consume la app Android.

## C.1 Convenciones generales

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

## C.2 Formato de error unificado (todas las respuestas ≥ 400)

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

## C.3 Matriz de autorización

| Endpoint | Auth | Regla de propiedad |
|---|---|---|
| `GET /actuator/health` | Pública | — |
| `GET /api/v1/me` | Bearer | UID del token |
| `GET /api/v1/pokemon`, `/{id}`, `/search` | Bearer | Datos públicos de catálogo |
| `/api/v1/me/favorites/**` | Bearer | Todas las consultas se filtran por el UID del token. Un favorito ajeno es indistinguible de uno inexistente → **404** (nunca 403, para no revelar existencia) |

## C.4 Pokémon

### `GET /api/v1/pokemon?limit=20&offset=0`
| Parámetro | Tipo | Default | Validación |
|---|---|---|---|
| `limit` | int | 20 | 1–100 |
| `offset` | int | 0 | ≥ 0 |
| `type` | string | — | Opcional. Uno de los 18 tipos de `GET /pokemon/types` (`fire`, `water`…). Otro valor → 400 `INVALID_PARAMETER` |
| `generation` | int | — | Opcional. 1–9 (rangos de la Pokédex Nacional: Gen 1 = 1–151 … Gen 9 = 906–1025) |

Con `type` y/o `generation` la lista se filtra, se ordena por número, se excluyen las formas especiales (ids > 1025) y `count` pasa a ser el total **filtrado**.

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

### `GET /api/v1/pokemon/types`
Los 18 tipos jugables, en el orden de PokéAPI. **200 OK**
```json
{ "types": ["normal", "fighting", "flying", "poison", "ground", "rock", "bug", "ghost", "steel", "fire", "water", "grass", "electric", "psychic", "ice", "dragon", "dark", "fairy"] }
```

### `GET /api/v1/pokemon/{id}`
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

### `GET /api/v1/pokemon/search?name={name}`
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

## C.5 Identidad

### `GET /api/v1/me` *(adición, ver C.8)*
**200 OK**
```json
{ "uid": "abc123", "email": "ash@example.com", "name": null }
```
Útil para que Android valide que el backend acepta su token tras el login.

## C.6 Favoritos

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

## C.7 Ejemplo completo

```http
POST /api/v1/me/favorites HTTP/1.1
Authorization: Bearer <FIREBASE_ID_TOKEN>
Content-Type: application/json

{ "pokemonId": 25 }
```
→ `201 Created` con `FavoriteResponse` (ver C.6).

## C.8 Cambios y adiciones respecto al contrato preliminar (requieren coordinación con el frontend)

| # | Cambio | Motivo | Acción del agente frontend |
|---|---|---|---|
| 1 | Endpoints `/pokemon/**` **requieren** Bearer | Política única y evitar proxy abierto | Usar el mismo interceptor OkHttp para todo |
| 2 | `FavoriteResponse` añade `spriteUrl` y `createdAt` (campos **aditivos**; los 4 del contrato original se mantienen) | Evitar N+1 llamadas para pintar la lista de favoritos | Ignorables si no se usan; incluir en el modelo para usarlos |
| 3 | Nuevo `GET /api/v1/me` | Verificar token extremo a extremo, mostrar email | Opcional |
| 4 | Estructuras de respuesta definidas para list/detail/search (el contrato no las fijaba) | Contrato explícito | Crear DTOs Retrofit equivalentes |
| 5 | Formato de error unificado con `code` estable | Manejo uniforme de errores | Mapear `code` → mensaje UI |
| 6 | Semántica PATCH (`""` borra) | Simplicidad del contrato JSON | Enviar `""` para limpiar nickname/notes |
| 7 | **Ningún path del contrato preliminar ha sido modificado** | — | — |

