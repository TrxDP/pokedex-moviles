# Pokédex Móvil — Proyecto de Desarrollo de Aplicaciones Móviles

[![CI](https://github.com/TrxDP/pokedex-moviles/actions/workflows/ci.yml/badge.svg)](https://github.com/TrxDP/pokedex-moviles/actions/workflows/ci.yml)

Aplicación Android nativa (Kotlin + Jetpack Compose) con backend propio (Kotlin + Spring Boot + PostgreSQL)
que consume **PokéAPI**, autentica con **Firebase** y permite guardar Pokémon favoritos y simular combates.

**Integrantes**

- Gabriel Uraza
- Kevin Castillo Perez

Universidad del Valle

---

## Arquitectura general

```mermaid
flowchart LR
    subgraph Android["App Android (android/)"]
        UI[Jetpack Compose] --> VM[ViewModels MVVM]
        VM --> REPO[Repositorios]
    end
    REPO -- "Firebase SDK" --> FA[(Firebase Auth)]
    REPO -- "HTTP + JSON<br/>Bearer ID Token" --> API
    subgraph Backend["Backend (backend/)"]
        API[Spring Boot REST /api/v1] --> SEC[Spring Security<br/>+ Firebase Admin SDK]
        API --> DB[(PostgreSQL)]
        API --> CACHE[Caché en memoria]
    end
    SEC -. verifica token .-> FA
    API -- RestClient --> POKE[(PokéAPI)]
```

| Carpeta | Contenido |
|---|---|
| [`android/`](android/README.md) | App móvil: MVVM, Hilt, Retrofit, Navigation Compose, Coil, Firebase Auth |
| [`backend/`](backend/README.md) | API REST: monolito modular, Spring Security, JPA + Flyway, Docker Compose |
| [`backend/docs/api-contract.md`](backend/docs/api-contract.md) | Contrato de integración entre ambos |
| [`docs/SRS_Pokedex_Movil.docx`](docs/SRS_Pokedex_Movil.docx) | Especificación de Requisitos de Software según **IEEE 830** (v1.2), también en [PDF](docs/SRS_Pokedex_Movil.pdf) |
| [`docs/diseno/guia-figma.md`](docs/diseno/guia-figma.md) | Guía de estilo y pasos para los diseños en Figma |
| [`docs/gestion/trello.md`](docs/gestion/trello.md) | Tablero Kanban: listas, tarjetas y enlaces a commits |
| [`docs/`](docs) | Planes de desarrollo del backend y del frontend |

## Funcionalidades

1. **Registro, inicio y cierre de sesión** con Firebase (correo/contraseña); la sesión persiste al reabrir la app.
2. **Pokédex** con carga incremental (scroll infinito) y **búsqueda** por nombre.
3. **Detalle**: imagen oficial, número, tipos, altura, peso, habilidades y estadísticas base.
4. **Favoritos** por usuario (persistidos en PostgreSQL): añadir, listar, editar apodo/notas y eliminar.
5. **Combate por turnos** (*Pokémon Stadium Lite*): dos Pokémon cargados por nombre/número o al azar.
6. Manejo uniforme de errores (sin conexión, servidor caído, sesión expirada) con opción de reintentar.
7. **Almacenamiento local en el dispositivo:**
   - **Historial de combates** con estadísticas (Room / SQLite).
   - **Favoritos sin conexión:** copia local que se muestra si el servidor no responde (Room).
   - **Búsquedas recientes** por usuario (DataStore).
8. **Recuperación de contraseña:** enlace "¿Olvidaste tu contraseña?" que envía el correo de restablecimiento de Firebase, en español.
9. **Filtros en la Pokédex** por **tipo** (18 tipos) y **generación** (Gen 1 Kanto … Gen 9 Paldea), combinables, con contador de resultados. El listado muestra solo la Pokédex Nacional (1–1025), sin formas Mega ni Gigamax.
10. **Nick de la cuenta:** se elige al registrarse, se muestra en el saludo ("¡Hola, Ash Ketchum!") y en el perfil, y se puede cambiar desde Perfil.

## Capturas de pantalla

Tomadas en el emulador (Android 16, API 36) con la cuenta demo `ash@pokedex.test`.

| Inicio de sesión | Registro | Pokédex | Búsqueda |
|:---:|:---:|:---:|:---:|
| <img src="docs/capturas/01-login.png" width="200" alt="Inicio de sesión"> | <img src="docs/capturas/01b-registro.png" width="200" alt="Registro"> | <img src="docs/capturas/02-pokedex.png" width="200" alt="Pokédex"> | <img src="docs/capturas/03-busqueda.png" width="200" alt="Búsqueda"> |

| Detalle | Favoritos | Perfil |
|:---:|:---:|:---:|
| <img src="docs/capturas/04-detalle.png" width="200" alt="Detalle de Charizard"> | <img src="docs/capturas/05-favoritos.png" width="200" alt="Favoritos"> | <img src="docs/capturas/08-perfil.png" width="200" alt="Perfil"> |

| Combate en curso | Combate terminado | Historial (Room) |
|:---:|:---:|:---:|
| <img src="docs/capturas/06-combate.png" width="200" alt="Combate en curso"> | <img src="docs/capturas/07-combate-ganador.png" width="200" alt="Combate terminado"> | <img src="docs/capturas/10-historial-combates.png" width="200" alt="Historial de combates"> |

| Búsquedas recientes (DataStore) | Favoritos sin conexión (Room) |
|:---:|:---:|
| <img src="docs/capturas/09-busquedas-recientes.png" width="200" alt="Búsquedas recientes"> | <img src="docs/capturas/11-favoritos-sin-conexion.png" width="200" alt="Favoritos sin conexión"> |

| Filtro por tipo | Filtro por generación | Filtros combinados |
|:---:|:---:|:---:|
| <img src="docs/capturas/19-filtro-tipos.png" width="200" alt="Filtro por tipo"> | <img src="docs/capturas/20-filtro-generaciones.png" width="200" alt="Filtro por generación"> | <img src="docs/capturas/21-filtros-combinados.png" width="200" alt="Fuego y Gen 1"> |

| Recuperar contraseña | Correo enviado | Saludo con nick | Editar nick |
|:---:|:---:|:---:|:---:|
| <img src="docs/capturas/17-recuperar-contrasena.png" width="200" alt="Recuperar contraseña"> | <img src="docs/capturas/18-correo-enviado.png" width="200" alt="Correo enviado"> | <img src="docs/capturas/22-saludo-con-nick.png" width="200" alt="Saludo con nick"> | <img src="docs/capturas/24-editar-nick.png" width="200" alt="Editar nick"> |

## Lo que aplicamos de lo visto en clase

| Tema del curso | Dónde está en el proyecto |
|---|---|
| **Consumo de una API REST con JSON** | Backend: `PokeApiClient` (RestClient + DTOs). App: `PokedexApiService` (Retrofit + kotlinx.serialization). |
| **POO con responsabilidades separadas** | `BattlePokemon` (modelo con stats, tipos, sprite y PS actuales), `PokeApiClient` (consulta y parseo), `Battle` (reglas del combate); en general Controller/Service/Repository y Screen/ViewModel/Repository. |
| **Listeners / eventos** | Listener propio `BattleListener` con `onTurn`, `onHpChanged`, `onBattleEnded`: la UI del combate se actualiza **solo** desde esos eventos. Además `FirebaseAuth.AuthStateListener` para la sesión y los `onClick` de Compose. |
| **Concurrencia sin bloquear la UI** | Coroutines: llamadas de red `suspend` (fuera del hilo principal), `viewModelScope`, `delay` entre turnos del combate, `Flow/StateFlow`. Coil carga imágenes en segundo plano. |
| **Validaciones y UX** | "¡Pelear!" deshabilitado hasta que ambos Pokémon estén cargados; validación de formularios antes de llamar a Firebase; estados de carga, vacío y error. |
| **Manejo de errores visible** | "Pokémon no encontrado", "Sin conexión", "Error del servidor" sin congelar la app (`AppError` + `ErrorMessages.kt`). |
| **Arquitectura Android recomendada** | MVVM, UDF, inyección de dependencias con Hilt, repositorios con interfaz, navegación type-safe. |
| **Paquetes organizados y documentación** | Paquetes por capa/funcionalidad, KDoc en las clases clave, README por módulo. |

### Reglas del combate (fórmula documentada)

- Inicia el Pokémon con mayor **Velocidad**; si empatan, se sortea.
- Daño por turno: `base = ATK × r1 − (DEF × r2) / 2` con `r1, r2` aleatorios en [0, 1);
  `daño = max(1, redondear(base × crítico × efectividad))`.
  La defensa se divide entre 2 para que el daño medio sea positivo, y el mínimo de 1 garantiza que el combate termina.
- **Crítico**: 10 % de probabilidad, ×1.5.
- **Efectividad** (solo primer tipo): Agua > Fuego, Fuego > Planta, Planta > Agua (×1.3); la inversa ×0.7; el resto ×1.0.
- Los PS nunca son negativos; gana quien deja al rival en 0.

## Puesta en marcha rápida

1. **Firebase**: crear un proyecto, habilitar *Authentication → Correo/contraseña*, registrar la app Android
   `com.example.pokedex` y descargar:
   - `google-services.json` → `android/app/google-services.json`
   - Cuenta de servicio (*Configuración → Cuentas de servicio → Generar clave privada*) →
     `backend/secrets/firebase-service-account.json`
2. **Backend** (requiere Docker Desktop):
   ```powershell
   cd backend
   docker compose up --build
   ```
   Verificar <http://localhost:8080/actuator/health>.
3. **App**: abrir `android/` en Android Studio y ejecutar en un emulador
   (usa `http://10.0.2.2:8080/` por defecto; para un teléfono físico ver `android/README.md`).
4. **Iniciar sesión con una cuenta demo** (se crean solas al levantar el backend, ya con favoritos):

   | Correo | Contraseña |
   |---|---|
   | `ash@pokedex.test` | `Pikachu123` |
   | `misty@pokedex.test` | `Starmie123` |
   | `brock@pokedex.test` | `Onix12345` |

   Detalles en [`backend/README.md`](backend/README.md#datos-de-demostración-precargados).

> Los archivos de Firebase **no** se suben al repositorio (están en `.gitignore`).

## Pruebas

Cada pull request ejecuta automáticamente la integración continua (`.github/workflows/ci.yml`): compila el backend y la app, corre las pruebas unitarias, la prueba de integración del backend contra un PostgreSQL real y publica el APK de depuración como artefacto descargable.

```powershell
cd backend;  .\gradlew.bat test               # backend: unitarias (+ integración con POKEDEX_IT=true)
cd android;  .\gradlew.bat testDebugUnitTest         # app: validadores, errores, combate, almacenamiento local
cd android;  .\gradlew.bat connectedDebugAndroidTest # app: base de datos Room real (emulador encendido)
```

## Tecnologías

| Capa | Tecnologías |
|---|---|
| App | Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose, Hilt (KSP), Retrofit 3 + OkHttp, kotlinx.serialization, Coroutines/Flow, Coil 3, Firebase Auth, Room, DataStore |
| Backend | Kotlin 2.2, Spring Boot 3.5 (Web, Security, Data JPA, Validation, Cache, Actuator), Firebase Admin SDK, PostgreSQL 17, Flyway, Docker Compose |
| Pruebas | JUnit 4/5, Mockito-Kotlin, Spring MockMvc, kotlinx-coroutines-test, AndroidX Test (instrumentadas) |
