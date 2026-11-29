# Party list

The look of the party list (`UI-14`, `UI-18`), opened from the main menu. Written on 2026-11-29 from `docs/mockups/party-list.png` and `docs/mockups/party-list-scroll.png`, approved by the product owner that day. The "Ejemplo" note of the images is not part of the screen. Every measure is on the window at 1920 by 1080. The buttons are those of `VIEW-61`: `#34495e`, `#46627f` under the pointer, white text, no border and square corners, and a disabled one at 40% opacity (`VIEW-40`).

- **VIEW-70** The party list:
  - **Background.** The whole window is the color Night (`docs/specs/ui/palette.md`), a little lighter around its middle.
  - **Column.** Everything but the button to go back is in one column, 1100 px wide and centered on the window, whose top is 124 px from the top edge. With a window narrower than 1148 px it is as wide as the window minus 24 px at each side.
  - **Heading.** The title "Partidas", white, bold and at the title level of `VIEW-55`, at the left, and the button "Actualizar" at the right, with a circular arrow icon before its text.
  - **List.** Under the heading, on a panel `#1b2631` with rounded corners of 8 px and 24 px of padding. Each party is a row 75 px tall, separated from the next by a line of 1 px `#34495e`: its name "Partida de <name>" (`UI-14`) at the left in white at the body level, its members out of the capacity ("2 / 4") in light grey `#bdc3c7` at the body level, and the button "Unirse" at the right. A full party shows the button disabled. The panel is as tall as its rows, up to a maximum that ends 248 px above the bottom edge of the window; beyond it the rows scroll inside the panel, with the wheel and with the keyboard (Tab moves the focus to each button of a row and the arrows and Page Up and Page Down scroll the panel when it has the focus), and a thin bar of `#34495e`, 8 px wide, shows the scroll at the right of the panel.
  - **No parties.** With no party in the list, the panel shows only the text "No hay partidas abiertas." in light grey, centered. **[PROPOSED]** The text is mine, pending the approval of the product owner.
  - **Message of a rejected join.** Under the panel, at the left, 8 px below it: the rejection, in red on dark `#ff6b6b` at the label level (`UI-14`, `UI-18`). It stays until the next action of the list.
  - **Join by code.** Below the list, aligned to the right of the column: a label "Unirse con código" in light grey at the label level, and under it, on one row, a field and the button "Unirse". The field is 240 px wide and 46 px tall, with a fill of Night, a border of 2 px `#34495e` and the placeholder "Código" in light grey; with the focus its border is white. The failures of joining with it (`UI-18`) are in red on dark at the label level, under the field, aligned to its left.
  - **Back.** A button "← Volver" at the bottom left corner, `HUD_MARGIN` (24 px) from the left and from the bottom edge, that goes back to the main menu (`UI-17`).
  - **Skins.** The party list has no skin and no skin changes it (`FX-10`).
  - **Effects** (`UI-26`). None: nothing in it moves. A button changes its background under the pointer at once.

## Scenarios

**A full party**
- Given a list with a party of 4 members out of 4
- When the list is shown
- Then its row shows "4 / 4" and its button "Unirse" disabled

**Rejected join**
- Given a list where the user presses "Unirse" on a party that filled up
- When the server rejects it with `exception.party.is_full`
- Then the message is shown under the list in red and the list is loaded again

**Many parties**
- Given more parties than fit above the field of the code
- When the list is shown
- Then the panel ends 248 px above the bottom edge and its rows scroll inside it with a bar at its right

## Effects

None in `docs/specs/ui/effects/`.
