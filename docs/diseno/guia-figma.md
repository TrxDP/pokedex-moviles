# Guía para armar los diseños en Figma

Requisito del curso: **"Los diseños en Figma son obligatorios"**. Esta guía permite armarlos rápido usando
las capturas reales de la app (`docs/capturas/`, todas de **360 × 800 px**, el mismo tamaño del marco
*Android Compact* de Figma).

Tiempo estimado: **1 hora** para la versión mínima (pasos 1 a 5) y **2–3 horas** para la versión completa
(con el paso 6, componentes reconstruidos).

---

## 1. Crear el archivo

1. Entra a <https://www.figma.com> → **New design file**.
2. Nómbralo **"Pokédex Móvil — Diseños de interfaz"**.
3. Crea 3 páginas (panel izquierdo, sección *Pages*): **Estilos**, **Pantallas** y **Prototipo**.

## 2. Página "Estilos" (guía de estilo)

Crea un rectángulo de 80 × 80 por color, con su nombre debajo. Luego selecciónalo → panel derecho *Fill*
→ ícono de estilos → **+ Create style** con el mismo nombre.

### Colores — tema claro

| Nombre | Hex | Uso |
|---|---|---|
| Primary | `#E3350D` | Barra superior, botones, corazón activo |
| On Primary | `#FFFFFF` | Texto sobre rojo |
| Primary Container | `#FFDAD3` | Tarjeta de estadísticas del historial, panel ganador |
| Secondary | `#30A7D7` | Acentos |
| Tertiary | `#FFCB05` | Amarillo Pokédex |
| Background / Surface | `#FFFBFA` | Fondo de pantallas |
| On Surface | `#1D1D1F` | Texto principal |

### Colores — tema oscuro

| Nombre | Hex |
|---|---|
| Primary (oscuro) | `#FF8A65` |
| Primary Container (oscuro) | `#B3200A` |
| Background (oscuro) | `#151213` |
| Tertiary | `#FFCB05` |

### Colores por tipo de Pokémon (chips)

| Tipo | Hex | Tipo | Hex | Tipo | Hex |
|---|---|---|---|---|---|
| Normal | `#A8A77A` | Fuego | `#EE8130` | Agua | `#6390F0` |
| Planta | `#7AC74C` | Eléctrico | `#F7D02C` | Hielo | `#96D9D6` |
| Lucha | `#C22E28` | Veneno | `#A33EA1` | Tierra | `#E2BF65` |
| Volador | `#A98FF3` | Psíquico | `#F95587` | Bicho | `#A6B91A` |
| Roca | `#B6A136` | Fantasma | `#735797` | Dragón | `#6F35FC` |
| Siniestro | `#705746` | Acero | `#B7B7CE` | Hada | `#D685AD` |

### Tipografía (Material 3, fuente Roboto)

| Estilo | Tamaño | Peso | Uso |
|---|---|---|---|
| Headline Large | 32 | Bold | Nombre del Pokémon en el detalle |
| Headline Medium | 28 | Bold | Títulos de Login / Registro |
| Title Large | 22 | SemiBold | Títulos de barra superior |
| Title Medium | 16 | SemiBold | Nombre en tarjetas |
| Body Large | 16 | Regular | Texto general |
| Body Small | 12 | Regular | Notas, registro de batalla |
| Label Medium | 12 | Medium | Número `#025`, chips |

### Medidas

Espaciado base de **8 px** (márgenes de pantalla de 16 px, separación entre tarjetas de 12 px). Las tarjetas
tienen esquinas de **12 px**, los chips de tipo son píldoras (esquinas al 50 %) y los botones principales miden
52 px de alto.

## 3. Página "Pantallas"

1. Pulsa **F** (herramienta *Frame*) → en el panel derecho elige **Phone → Android Compact (360 × 800)**.
2. Crea un marco por pantalla de la tabla de abajo y nómbralo igual.
3. Arrastra la captura correspondiente dentro del marco y colócala en X = 0, Y = 0.
4. Ordénalos en filas por flujo: Autenticación, Catálogo, Favoritos, Combate, Perfil, Estados.

| Marco | Captura | Requisitos (SRS) |
|---|---|---|
| 01 Inicio de sesión | `01-login.png` | RF-02 |
| 02 Registro | `01b-registro.png` | RF-01 |
| 03 Pokédex | `02-pokedex.png` | RF-06 |
| 04 Búsqueda | `03-busqueda.png` | RF-07 |
| 05 Búsquedas recientes | `09-busquedas-recientes.png` | RF-22 |
| 06 Detalle | `04-detalle.png` | RF-08, RF-09 |
| 07 Favoritos | `05-favoritos.png` | RF-10 |
| 08 Editar favorito (diálogo) | `12-editar-favorito.png` | RF-11 |
| 09 Eliminar favorito (diálogo) | `13-confirmar-eliminar.png` | RF-12 |
| 10 Favoritos sin conexión | `11-favoritos-sin-conexion.png` | RF-21 |
| 11 Combate en curso | `06-combate.png` | RF-14, RF-15, RF-16 |
| 12 Combate terminado | `07-combate-ganador.png` | RF-15, RF-16 |
| 13 Historial de combates | `10-historial-combates.png` | RF-20 |
| 14 Perfil | `08-perfil.png` | RF-17 |
| 15 Error sin servidor | `14-error-sin-servidor.png` | RF-18 |
| 16 Pokédex (tema oscuro) | `15-modo-oscuro-pokedex.png` | RNF de usabilidad |
| 17 Detalle (tema oscuro) | `16-modo-oscuro-detalle.png` | RNF de usabilidad |
| 18 Recuperar contraseña | `17-recuperar-contrasena.png` | RF-23 |
| 19 Correo enviado | `18-correo-enviado.png` | RF-23 |
| 20 Filtro por tipo (menú) | `19-filtro-tipos.png` | RF-24 |
| 21 Filtro por generación (menú) | `20-filtro-generaciones.png` | RF-24 |
| 22 Filtros combinados | `21-filtros-combinados.png` | RF-24 |
| 23 Saludo con nick | `22-saludo-con-nick.png` | RF-25 |
| 24 Perfil con nick | `23-perfil-con-nick.png` | RF-25 |
| 25 Editar nick (diálogo) | `24-editar-nick.png` | RF-26 |
| 26 Nick actualizado | `25-nick-actualizado.png` | RF-26 |

## 4. Anotaciones (lo que el profe valora)

Al lado de cada marco agrega una nota amarilla (*Sticky* o un rectángulo con texto) con:
- **Objetivo de la pantalla** (1 línea).
- **Componentes:** barra superior, tarjeta, chip de tipo, barra inferior, etc.
- **Estados:** carga, vacío, error y sin conexión, cuando aplique.
- **Requisitos del SRS** (columna de la tabla anterior).

## 5. Página "Prototipo" (flujo clicable)

Copia los marcos a esta página. Pulsa **Shift + E** (modo *Prototype*) y conecta, arrastrando el círculo azul
desde el elemento hasta el marco de destino:

| Desde | Elemento | Hacia | Animación |
|---|---|---|---|
| Inicio de sesión | Botón "Entrar" | Pokédex | Dissolve |
| Inicio de sesión | "¿No tienes cuenta? Regístrate" | Registro | Slide in → |
| Pokédex | Tarjeta de un Pokémon | Detalle | Smart animate |
| Detalle | Flecha atrás | Pokédex | Slide out ← |
| Barra inferior | Cada pestaña | Pokédex / Combate / Favoritos / Perfil | Instant |
| Favoritos | Lápiz | Editar favorito | Open overlay (centrado) |
| Favoritos | Papelera | Eliminar favorito | Open overlay |
| Combate | Botón "¡Pelear!" | Combate terminado | Dissolve |
| Combate | Ícono de lista | Historial de combates | Slide in → |
| Perfil | "Cerrar sesión" | Inicio de sesión | Dissolve |
| Inicio de sesión | "¿Olvidaste tu contraseña?" | Recuperar contraseña | Slide in → |
| Recuperar contraseña | "Enviar enlace" | Correo enviado | Dissolve |
| Pokédex | Chip "Tipo" | Filtro por tipo (menú) | Open overlay |
| Pokédex | Chip "Generación" | Filtro por generación (menú) | Open overlay |
| Perfil | "Editar nick" | Editar nick (diálogo) | Open overlay |

Marca **Inicio de sesión** como *Flow starting point* y pulsa ▶ (*Present*) para probarlo.

## 6. Versión completa (opcional, suma en el eje de Diseño)

1. Duplica el *Material 3 Design Kit* oficial de Google desde la comunidad de Figma (busca "Material 3 Design Kit").
2. Reconstruye como **componentes** (Ctrl + Alt + K) los elementos que se repiten: tarjeta de Pokémon,
   chip de tipo, barra inferior, tarjeta de favorito y panel de jugador del combate.
3. En cada marco, baja la captura al 30 % de opacidad, bloquéala (Ctrl + Shift + L) y arma encima la pantalla
   con los componentes y los estilos de la página "Estilos".

## 7. Compartir

**Share** → *Anyone with the link* → **can view** → copia el enlace y pégalo:
- en el README (sección de capturas),
- en la tarjeta "Diseños en Figma" de Trello,
- en la presentación de la entrega.

> **Sugerencia:** el profe puede notar que los diseños se hicieron después del código. Preséntalos como
> "documentación de diseño de la interfaz y guía de estilo".
