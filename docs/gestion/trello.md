# Tablero Kanban en Trello

Requisito del curso: **"El tablero de Kanban es obligatorio, se recomienda Trello"**. El profe lo revisa en las
sesiones de seguimiento, así que conviene mantenerlo al día desde ahora.

Tiempo estimado para armarlo: **30–45 minutos**.

---

## 1. Crear el tablero

1. Entra a <https://trello.com> (puedes registrarte con tu cuenta de Google).
2. **Crear → Crear tablero** → título **"Pokédex Móvil — Proyecto de curso"**.
3. Crea 5 listas, en este orden: **Backlog**, **Por hacer**, **En curso**, **En revisión** y **Hecho**.
4. Crea las etiquetas (abre una tarjeta → *Etiquetas* → *Crear una etiqueta nueva*):

| Etiqueta | Color |
|---|---|
| Backend | Azul |
| App | Verde |
| Documentación | Amarillo |
| Diseño | Morado |
| Pruebas | Naranja |
| Gestión | Gris |

## 2. Crear las tarjetas de una vez

En cada lista pulsa **"+ Añadir una tarjeta"** y **pega el bloque completo** de abajo. Trello detecta que son
varias líneas y pregunta si quieres crear una tarjeta por línea: elige **"Crear N tarjetas"**.

### Lista "Hecho"

```
Plan de desarrollo del backend y del frontend
SRS v1.0 (requisitos funcionales y no funcionales)
Backend: proyecto Spring Boot y PostgreSQL en Docker
Backend: JPA, Flyway y perfiles de configuración
Backend: modelo de errores unificado
Backend: autenticación con Firebase Admin y Spring Security
Backend: endpoint /me
Backend: cliente de PokéAPI y mapeo de respuestas
Backend: endpoints de listado, detalle y búsqueda
Backend: caché en memoria de PokéAPI
Backend: favoritos (entidad, repositorio y migración)
Backend: favoritos (reglas de propiedad por usuario)
Backend: favoritos (endpoints REST)
Backend: imagen Docker y docker compose
Backend: prueba de integración de extremo a extremo
Backend: datos de demostración precargados
App: proyecto Android y dependencias (Hilt, Retrofit, Firebase, Coil)
App: tema, modelos y manejo de errores
App: componentes comunes de interfaz
App: autenticación con Firebase (datos y ViewModels)
App: pantallas de inicio de sesión y registro
App: red con token e interceptor 401
App: listado con scroll infinito y búsqueda
App: detalle de Pokémon con favorito
App: pantalla de favoritos (editar y eliminar)
App: motor de combate con BattleListener
App: pantalla de combate (Pokémon Stadium Lite)
App: perfil y cierre de sesión
App: navegación con guard de autenticación
App: pruebas unitarias
Capturas de pantalla y README
```

### Lista "En revisión"

Cada tarjeta corresponde a un pull request abierto; muévela a "Hecho" cuando lo fusiones.

```
App: Room, historial de combates (PR #1)
App: Room, favoritos sin conexión (PR #1)
App: DataStore, búsquedas recientes (PR #1)
App: pruebas unitarias e instrumentadas de almacenamiento local (PR #1)
SRS v1.1 IEEE 830, guía de Figma y guía de Trello (PR #2)
Integración continua con GitHub Actions (PR #3)
Recuperación de contraseña (PR #4)
Backend: filtros por tipo y generación (PR #5)
App: filtros por tipo y generación en la Pokédex (PR #6)
Ocultar formas especiales del listado y la búsqueda (PR #7)
Nick de la cuenta: registro, saludo y perfil (PR #8)
Editar el nick desde el perfil (PR #9)
SRS v1.2 y documentación de las nuevas funciones (PR #10)
```

### Lista "En curso"

```
Diseños en Figma (agregar las pantallas 17 a 25)
Videos de demostración de las nuevas funciones
```

### Lista "Por hacer"

```
Fusionar PR #1 (almacenamiento local) a main
Preparar presentación de la penúltima entrega
Informar al docente sobre la situación de Gabriel
```

### Lista "Backlog" (mejoras futuras, tomadas del SRS sección 2.6)

```
Notificaciones push con Firebase Cloud Messaging
Nombres y habilidades en español
Publicar el backend en la nube con HTTPS
```

## 3. Completar las tarjetas (lo que más suma)

1. **Etiquetas:** asigna a cada tarjeta la etiqueta de su prefijo (Backend, App, etc.). Las de SRS y README
   llevan *Documentación*; Figma lleva *Diseño*; las de pruebas llevan *Pruebas*.
2. **Miembros:** asígnate en todas las tarjetas que hiciste.
3. **Enlace a GitHub:** en las tarjetas de "Hecho" y "En revisión", pega en la descripción el enlace del commit
   o del PR (tabla de abajo). Así el tablero queda conectado con el control de versiones, que es justamente lo
   que evalúa el eje "Uso de control de versiones y gestión del proyecto".
4. **Checklist:** en "Diseños en Figma" y "SRS v1.1" agrega una checklist con los pasos de su guía.
5. **Fechas:** pon fecha de vencimiento a las tarjetas de "Por hacer" y "En curso".

> **Transparencia:** el tablero se está creando después de buena parte del desarrollo. Agrega una tarjeta fija
> arriba en "Hecho" que diga *"Tablero creado el 2 de diciembre de 2026; las tarjetas en Hecho reflejan el
> trabajo registrado en GitHub"*. Es mejor decirlo que dejar que el profe lo descubra.

## 4. Enlaces para cada tarjeta

Base de los enlaces: `https://github.com/TrxDP/pokedex-moviles/commit/<código>`

| Tarjeta | Commit / PR |
|---|---|
| Backend: proyecto Spring Boot y PostgreSQL en Docker | `f5e8c3e`, `58d2bbf` |
| Backend: JPA, Flyway y perfiles de configuración | `e4f03f7` |
| Backend: modelo de errores unificado | `11d6cdd` |
| Backend: autenticación con Firebase Admin y Spring Security | `64cb107`, `7746b33` |
| Backend: endpoint /me | `2b02b4a` |
| Backend: cliente de PokéAPI y mapeo de respuestas | `b19ba48` |
| Backend: endpoints de listado, detalle y búsqueda | `1d61571` |
| Backend: caché en memoria de PokéAPI | `e0a511d` |
| Backend: favoritos (entidad, repositorio y migración) | `ba1f16f` |
| Backend: favoritos (reglas de propiedad por usuario) | `9ae2256` |
| Backend: favoritos (endpoints REST) | `143ae80` |
| Backend: imagen Docker y docker compose | `0797aa6` |
| Backend: prueba de integración de extremo a extremo | `8e54d49` |
| Backend: datos de demostración precargados | `716b824` |
| App: proyecto Android y dependencias | `1a1b461`, `c78b8bf` |
| App: tema, modelos y manejo de errores | `02a1485` |
| App: componentes comunes de interfaz | `3fc00b3` |
| App: autenticación con Firebase (datos y ViewModels) | `afe9bab`, `cc6936a` |
| App: pantallas de inicio de sesión y registro | `0d27566` |
| App: red con token e interceptor 401 | `5ededb0` |
| App: listado con scroll infinito y búsqueda | `bc884cf`, `b853b0b` |
| App: detalle de Pokémon con favorito | `c125702` |
| App: pantalla de favoritos (editar y eliminar) | `3e9b9aa`, `308a379` |
| App: motor de combate con BattleListener | `d9f7a56` |
| App: pantalla de combate (Pokémon Stadium Lite) | `728af22` |
| App: perfil y cierre de sesión | `63523c1` |
| App: navegación con guard de autenticación | `57f3f76` |
| App: pruebas unitarias | `a6e4ee1` |
| SRS v1.0 | `343e2e4` |
| Capturas de pantalla y README | `67df9c0`, `2a99301` |
| Almacenamiento local (4 tarjetas en revisión) | PR #1: <https://github.com/TrxDP/pokedex-moviles/pull/1> |
| Documentación IEEE 830, Figma y Trello | PR #2 |
| Integración continua | PR #3 |
| Recuperación de contraseña | PR #4 |
| Backend: filtros | PR #5 |
| App: filtros | PR #6 |
| Ocultar formas especiales | PR #7 |
| Nick de la cuenta | PR #8 |
| Editar el nick | PR #9 |
| SRS v1.2 | PR #10 |

Enlace de cada PR: `https://github.com/TrxDP/pokedex-moviles/pull/<número>`.

## 5. Mantenerlo vivo

Cada vez que empieces algo, mueve la tarjeta a **En curso**. Cuando abras un PR, pásala a **En revisión**, y
cuando se fusione, a **Hecho**. Trello guarda la fecha de cada movimiento: esa actividad es la evidencia de
gestión que revisa el profe.
