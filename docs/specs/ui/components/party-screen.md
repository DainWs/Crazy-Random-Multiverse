# Party screen

The look of the party screen (`UI-16`, `UI-19`, `UI-20`, `UI-23`), where a user waits in a party before the game. Written on 2026-11-29 from `docs/mockups/party-screen.png`, approved by the product owner that day, which shows the view of the owner. The "Ejemplo" note of the image is not part of the screen. Every measure is on the window at 1920 by 1080. The buttons are those of `VIEW-61`: `#34495e`, `#46627f` under the pointer, white text, no border and square corners, and a disabled one at 40% opacity (`VIEW-40`).

- **VIEW-71** The party screen:
  - **Background.** The whole window is the color Night (`docs/specs/ui/palette.md`).
  - **Panels.** Two panels with a fill `#1b2631`, a border of 2 px `#34495e` and rounded corners of 8 px, `HUD_MARGIN` (24 px) from the top edge: the party panel at the left, which takes the window except the configuration panel, and the configuration panel at the right, 480 px wide, 24 px from the party panel and from the right edge. Both end 94 px above the bottom edge of the window, over the bar of buttons. Their padding is 40 px.
  - **Party panel.** At its top left, the name "Partida de <name>" (`UI-19`), white, bold and at the title level of `VIEW-55`, and under it "<n> / <capacity> jugadores" in light grey `#bdc3c7` at the label level. At its top right, the code of the party (`PARTY-5`): a box with a fill of Night and a border of 2 px `#34495e`, with the code in white, bold, at the body level and with its letters spaced apart, and, stuck to its right, a square button with a clipboard icon that copies it. Once copied, the icon is a check mark for 2 seconds. Decided by the product owner on 2026-12-01.
  - **Members.** Under the header, 40 px below it, one row for each member, 67 px tall, in the order of `UI-19` (the owner first, then in the order they joined), separated by a line of 1 px `#34495e`. A row shows the name of the member in white at the body level. The owner is marked after their name with a gold `#f1c40f` star and the text "Anfitrión" at the label level. In the view of the owner, every other row has a button "Expulsar" at its right (`UI-23`), disabled while the party is locked (`UI-16`). The row of an AI (`UserDto.ai`, `AI-1`) shows, before its name, a robot icon of 26 px in light grey `#bdc3c7`, 10 px from the name: a head with two eyes, a mouth, an antenna and an ear at each side. A user named like an AI (`AI-3`) has no icon. Decided by the product owner on 2026-12-04.
  - **Configuration panel.** Only the owner sees it (`UI-23`); for any other member the party panel takes the whole width of the window. It has the title "Configuración", white, bold and at the body level, and under it two controls, one under the other, 24 px apart, each with its label in light grey at the label level:
    - "Capacidad": a stepper, which is a button "−", a box with the number in white at the body level, centered, with a fill of Night, and a button "+", in one row with no gaps, each part 46 px tall. The buttons are disabled at the limits of `PARTY-2`.
    - "Modo de juego": a selector as wide as the panel, 46 px tall, with a fill of Night, a border of 2 px `#34495e`, the chosen mode ("Clásico") in white at the body level and a small arrow pointing down at its right.

    - "Añadir IA" (`UI-23`, `AI-2`), only when the party has `aiAvailable`: a button of `VIEW-61` as wide as the panel and 46 px tall, with the text in white at the body level, 24 px under "Modo de juego", with no label. Decided by the product owner on 2026-12-04, who placed it with the configuration controls.

    - "Mazo" (`UI-38`): a selector with the look of "Modo de juego", under it. For the other members, the name of the deck is in the party panel, after "<n> / <capacity> jugadores", with the same look. **[OPEN]** The look of the progress of an upload and of the dialog with the problems of a deck.

    The controls are disabled while the party is locked (`UI-16`). A rejection (`UI-23`) is shown under the controls in red on dark `#ff6b6b` at the label level.
  - **Bar of buttons.** At the bottom of the window, `HUD_MARGIN` from the left, right and bottom edges: the button "Salir de la party" at the left, always enabled (`UI-16`), and, only for the owner, "Empezar partida" at the right, in the blue of the end turn button (`#1a5fa8`, `#2674c4` under the pointer, `VIEW-43`), disabled as `UI-20` says. Under each button there is a strip of one line of the label level, always reserved, so the buttons do not move when a message appears: the rejection of leaving (`UI-16`) is shown in it at the left, and the rejection of starting (`UI-20`) at the right, in red on dark.
  - **Confirmations.** Leaving and kicking (`UI-15`) open the confirmation dialog of `UI-32`, over a veil, with the look it has with no skin (`VIEW-42`).
  - **Skins.** The party screen has no skin and no skin changes it (`FX-10`).
  - **Effects** (`UI-26`). None: nothing in it moves. A button changes its background under the pointer at once.

## Scenarios

**The owner**
- Given an owner of a party of 3 members out of 4
- When the party screen is shown
- Then the party panel shows the three members with the owner first and marked "★ Anfitrión", "Expulsar" on the other two, the configuration panel at the right, and "Salir de la party" and "Empezar partida" at the bottom

**Another member**
- Given a member who is not the owner
- When the party screen is shown
- Then there is no "Expulsar", no configuration panel and no "Empezar partida", and the party panel takes the whole width

**Locked party**
- Given a locked party (`UI-16`)
- When the party screen is shown
- Then "Expulsar", the stepper, the selector and "Empezar partida" are disabled and "Salir de la party" is not

## Effects

None in `docs/specs/ui/effects/`.
