# Settings screen

The look of the settings screen (`UI-13`, `UI-33`), opened from the main menu and from the game menu. Written on 2026-11-29 from `docs/mockups/settings-profile.png` and `docs/mockups/settings-graphics.png`, approved by the product owner that day. The "Ejemplo" note of the images is not part of the screen. Every measure is on the window at 1920 by 1080. The buttons are those of `VIEW-61`: `#34495e`, `#46627f` under the pointer, white text, no border and square corners, and a disabled one at 40% opacity (`VIEW-40`).

- **VIEW-72** The settings screen:
  - **Cover.** It covers the whole window and hides what is under it: the main menu or the board. It has no veil (`UI-33`).
  - **Side.** A column 360 px wide at the left, with a fill `#1b2631` and a line of 2 px `#34495e` on its right edge. At its top, 40 px from the left, the title "Ajustes", white, bold and at the title level of `VIEW-55`. Under it, 40 px below, the four tabs one under the other in the order of `UI-33`, each one a row as wide as the column and 58 px tall, with its text 40 px from the left, at the body level in light grey `#bdc3c7`. The tab that is open has a fill `#34495e`, a bar of 4 px of white at its left edge and its text in white; one under the pointer has the fill `#46627f`.
  - **Content.** The rest of the window has a fill `#111a22`, with 64 px of padding from the line of the side. At its top, the name of the tab in white, bold, at the body level, and under it, 28 px below, its contents.
  - **Close.** A square button with an X, white, at the top right corner, `HUD_MARGIN` (24 px) from the top edge and from the right edge, as high as a button of the HUD.
  - **Perfil.** A section "Nombre" in white, bold, at the body level. Under it, in one row 12 px apart, a field 420 px wide and 46 px tall, with a fill of Night (`docs/specs/ui/palette.md`), a border of 2 px `#34495e` and the name in white at the body level, and the button "Guardar". Under it, the line "De 3 a 20 caracteres." in light grey at the label level (`USER-4`), and below that line, a rejection in red on dark `#ff6b6b` at the label level (`UI-13`). With the focus, the border of the field is white. Inside a party the field and the button are disabled, and under them is the text "No puedes cambiar el nombre dentro de una party." in light grey at the label level (`UI-13`).
  - **Gráficos.** One section for each option of `UI-33`, 48 px apart: its title in white, bold, at the body level, and under it, 12 px below, the choices as buttons stuck together in one row with no gaps, 46 px tall, with 22 px of padding at each side of the text. The chosen one has the blue of the end turn button (`#1a5fa8`) and the other `#34495e`. The sections are "Cámara del tablero" ("Cenital", "Inclinada") and "Atenuar el resto al atacar" ("No", "Sí").
  - **Controles.** One row for each key of the table of `KeyboardSystem` (`UI-32`, `UI-33`), 58 px tall, with a line of 1 px `#34495e` under it: the name of the key at the left, in white, bold, at the body level, in a column 360 px wide, and what it does at its right, in light grey at the body level. Nothing in it can be changed. The texts are in the table below.
  - **Créditos.** **[OPEN]** The text is given by the product owner (`UI-33`). It is shown at the body level in light grey, and it scrolls when it does not fit.
  - **Skins.** The settings screen has no skin and no skin changes it (`FX-10`).
  - **Window sizes.** The side keeps its width. The content takes the rest of the window, and its sections stay at the left.
  - **Effects** (`UI-26`). None: nothing in it moves. A button changes its background under the pointer at once.

## Texts of "Controles"

**[PROPOSED]** The texts are mine, pending the approval of the product owner (`UI-33`). They are the keys `ui.keys.*` that the table of keys points at (`frontend/src/core/KeyboardSystem.ts`).

| Key of the table | Name of the key | What it does |
|---|---|---|
| `END_TURN` | Espacio | Terminar el turno |
| `ESCAPE` | Escape | Abrir el menú, cerrar lo que esté abierto o cancelar la selección de un ataque |
| `FOCUS_NEXT` | Tab | Pasar al siguiente botón u opción |
| `FOCUS_PREVIOUS` | Mayús + Tab | Volver al botón u opción anterior |
| `ARROW_PREVIOUS` | Flecha izquierda o arriba | Elegir la opción anterior |
| `ARROW_NEXT` | Flecha derecha o abajo | Elegir la opción siguiente |
| `CONFIRM` | Intro | Pulsar el botón o elegir la opción seleccionada |

## Scenarios

**Opening**
- Given the main menu
- When the user chooses "Ajustes"
- Then the settings screen covers the window with "Perfil" open, "Ajustes" and the four tabs at the left, and the X at the top right corner

**Name inside a party**
- Given a user in a party
- When "Perfil" is open
- Then the field and "Guardar" are disabled and the text "No puedes cambiar el nombre dentro de una party." is shown under them

**Choosing the camera**
- Given "Gráficos" open with "Cenital" chosen
- When the user presses "Inclinada"
- Then "Inclinada" takes the blue and "Cenital" the grey at once

## Effects

None in `docs/specs/ui/effects/`.
