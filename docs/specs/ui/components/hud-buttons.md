# HUD: buttons, spectator label and turn panel

The buttons of the HUD and of the confirmation dialog (`UI-3`, `UI-15`), and what a spectator sees next to the button to leave (`UI-8`). The durations and curves are in `docs/specs/ui/motion-base.md`. Decided with the product owner on 2026-11-15, from the videos `hud-hover-instantaneo.mp4` and `hud-hover-transicion-150ms.mp4`.

- **VIEW-28** A spectator or eliminated player (`UI-8`) sees, besides the button to leave, a label "Estás observando la partida" in grey just above it, so it is clear they are watching and cannot act. The confirmation dialog has a border of the color of the buttons.
  - **When it appears.** The label and the button to leave take the place of the buttons of a player when the elimination of the local player ends (`VIEW-11`), so they do not give away the end of the last hit: 4200 ms after the dark red of their zone starts to fade in, which waits for the hit and the death of the leader. Until then the buttons of a player stay in their place, disabled (`UI-4`). When the elimination ends the game they are not seen, because the result hides the HUD at that moment (`VIEW-23`). Entering or restoring a game where the local player is already a spectator shows them at once. Decided by the product owner on 2026-12-28.
  - **Pointer over a button.** The buttons of the HUD, the same ones of the confirmation dialog, change their background when the pointer is over them. When the pointer enters a button, its background changes to the one of the pointer in 150 ms, slowing down at the end; when it leaves, it goes back in 150 ms, slowing down at the end, as the enlargement of `VIEW-63` (`VIEW-30`, `VIEW-31`). A pointer that leaves before the change ends goes back from the background reached.
  - On the end turn button, the background goes back to the one of its pulse (`VIEW-38`).
- **VIEW-42** The button of the confirmation dialog that has the keyboard focus (`UI-32`) has an underline under its whole box: white, 2 board units thick and 4 units under the button, drawn over the panel of the dialog, with no arrow. It is the underline of the selected option of the game menu (`VIEW-60`) and it blinks the same way: from 100% opacity down to 0% and back, as a smooth wave, once every 1600 ms, starting again at 100% when the focus moves to the other button. Its white is the accent `FOCUS` of the skin of the HUD, so a skin changes it as it changes the rest of the dialog (`FX-10`). It is a different mark from the background under the pointer (`VIEW-28`): the two can be seen at once on different buttons or on the same one. The underline appears and moves at once. Pressing a button acts at once: the dialog has no gold wait of 400 ms, as the options of the menu do (`VIEW-60`). The underline is essential (`UI-26`): it shows which button Enter presses. The blink is non-essential: without it, and with the operating system asking for reduced motion (`UI-30`), the underline stays at 100%. Decided by the product owner on 2026-11-22 and 2026-11-29, over the white frame it replaces. **[Post-MVP]** It has no low quality version (`UI-28`).
- **VIEW-43** The end turn button is the primary action and the surrender button the destructive one, so they look different and are far from each other. Decided with the product owner on 2026-11-19.
  - **End turn.** Background `#1a5fa8`, `#2674c4` under the pointer, white text. It stays at the bottom right corner of the screen, `HUD_MARGIN` from each edge.
  - **Surrender.** Background `#34495e`, the one of the other buttons, white text. Under the pointer its background is red `#c0392b` and its text stays white. It is at the bottom left corner of the screen, `HUD_MARGIN` from each edge, so it is never next to the end turn button. Surrendering keeps its confirmation (`UI-15`).
  - The button to leave and the buttons of the confirmation dialog keep the background `#34495e` and `#46627f` under the pointer. The label of a spectator stays just above the button to leave, which is at the bottom right corner.
  - Every text reaches the contrast of `VIEW-40`: 4.5:1 for white on each of these backgrounds.
- **VIEW-44** The round and the turn (`UI-3`) are on one line inside a panel at the top left corner of the screen, `HUD_MARGIN` from each edge. The panel has the fill and the border of the confirmation dialog (`#1b2631` and `#34495e`, 2 board units thick) and is as big as its text with the padding of the buttons. The line says "Ronda N · Tu turno" when it is the local player's turn and "Ronda N · Turno de <name>" otherwise, the same words as the notices of `VIEW-15`. Before the first round it says only the turn, and before the first turn only the round. It follows the board being shown (`UI-3`). Decided with the product owner on 2026-11-19.
- **VIEW-61** Every button of the HUD and of the dialogs, and the menu button (`VIEW-60`), is as tall as one line of the body text of `VIEW-55` (24 px, in the font of the interface) plus 6 px of padding above and below. The line height is the one the browser measures for that font, so it is not a fixed number of pixels. The width of a text button is its text plus 12 px of padding at each side; the menu button is a square of that height. Decided with the product owner on 2026-11-22.
  - **Effects** (`UI-26`). The label, the border and the background under the pointer are essential: they show that the player is watching, where the dialog is and which button a click acts on. The change in 150 ms is non-essential: without it, the background changes at once.

## Scenarios

**Pointer over a button**
- Given the end turn button of the local player
- When the pointer enters it
- Then its background changes to the one of the pointer in 150 ms, and goes back in 150 ms when the pointer leaves

**Surrender under the pointer**
- Given the buttons of a player who can act
- When the pointer enters the surrender button
- Then it is at the bottom left corner, its background turns red and its text stays white, while the end turn button stays blue at the bottom right corner

**Spectator**
- Given an eliminated player
- When the HUD is drawn
- Then they see the button to leave and, just above it, "Estás observando la partida" in grey

**The last hit on the local player**
- Given a game of 3 players
- When an attack kills the leader of the local player
- Then the hit, the death of the leader and the elimination play with the buttons of a player disabled, and "Estás observando la partida" and the button to leave appear 4200 ms after the zone starts to turn dark red

## Effects

- `docs/specs/ui/effects/game-pulses.md` — the pulse of the end turn button (`VIEW-38`).

The change of the buttons under the pointer is still part of this file, until it is split.
