# Main menu

The look of the main menu (`UI-1`, `UI-13`, `UI-18`), not the game menu of the game screen (`docs/specs/ui/components/hud-menu.md`). Written on 2026-11-29 from `docs/mockups/main-menu.png`, approved by the product owner that day. The "Ejemplo" note of the image is not part of the screen. Every measure is on the window at 1920 by 1080.

- **VIEW-69** The main menu:
  - **Background.** The whole window is a very dark blue (`#0a1016` at the left edge and `#0d1822` near the middle), lighter towards the cards and the lower curve, with a few small dots as stars. A thin curve, as the edge of a planet, crosses the bottom of the window. It does not use the background image of the game (`VIEW-26`).
  - **Title.** "CRM Game", in white, bold and 64 px, 64 px from the left edge of the window. It is the name of the game and the only text of the interface that is not one of the four levels of `VIEW-55`.
  - **Options.** Under the title, aligned to the left at the same 64 px, one under the other, in this order: "Crear partida", "Unirse a partida" and "Ajustes". They are drawn as the options of the game menu (`VIEW-60`): only their text, white, at the body level of `VIEW-55`, 12 px apart, with the arrow, the underline, the blink and the gold choice of its "Selected option", "Blink" and "Chosen option". The block of the title and the options is centered vertically on the window. Unlike the game menu, there is no veil and no panel behind them.
  - **Who is playing.** At the top right corner, `HUD_MARGIN` (24 px) from the top edge and from the right edge, a small person icon, the text "Jugando como" at the label level of `VIEW-55` in white, and, after it, the name of the user at the body level, in bold and white (`UI-13`). It is only text: the name is changed in the settings screen (`UI-33`).
  - **Illustration.** On the right half, five cards of the game seen from the front and fanned out, drawn as outlines with no names and no values: the one in the middle is the leader, in front and straight, with a gold frame, a soft gold glow and a gold crown; the others lean on each side, each with its own frame color (green, blue, cyan and red, from left to right). It only decorates (`UI-26`): it plays no animation, is not interactive and hides nothing.
  - **Skins.** The main menu has no skin and no skin changes it (`FX-10`).
  - **Window sizes.** The title and the options keep their size and their 64 px from the left edge. The illustration shrinks with the window and never goes under the options. The block is placed again when the window changes size.
  - **Effects** (`UI-26`). The arrow and the underline are essential: they show which option Enter presses. The blink, the gold wait and the glow of the illustration are non-essential: without them the underline stays at 100% and the option acts at once.

## Scenarios

**Opening**
- Given a user with no party
- When the main menu is shown
- Then "Crear partida" is selected, with its arrow and its blinking underline, under the title "CRM Game", and "Jugando como <name>" is at the top right corner

**Choosing "Unirse a partida"**
- Given the main menu with "Unirse a partida" selected
- When the user presses Enter
- Then the text, the arrow and the underline turn gold, and 400 ms later the party list opens

## Effects

None in `docs/specs/ui/effects/`. The blink and the choice are those of `VIEW-60`, which says they are still part of its own rules.
