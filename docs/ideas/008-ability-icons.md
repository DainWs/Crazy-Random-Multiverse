---
id: IDEA-008
title: Ability icons and how they are used
status: idea
date: 2026-12-31
rules: []
phase: null
---

# IDEA-008 — Ability icons and how they are used

## Problem or opportunity

The abilities of a card are not specified yet (`docs/specs/post-mvp.md`, `UPLOAD-9`). The player has to know at a glance which abilities a card has, which ones are ready and which ones are lost for the rest of the game, and needs a way to use them.

## Proposal

Said by the product owner on 2026-12-31.

- **Icon.** Each ability has a square icon. It is in color when the ability is ready, and in black and white while it waits to be used again or when it is spent for good. An ability that is ready but cannot be used at that moment (the turn of another player, a disabled card, a condition that is not met) stays in color.
- **Text at the right of the icon.** While it is ready, the uses left: "x2". While it waits, the rounds left: "2 R", where R means "Ronda", only when it can be used again.
- **A single use in the whole game.** It has no text at all, neither before nor after it is used, so "x1" always means that the ability comes back. One with several uses in the game loses its number when it has one left. Its description tells how many uses it has.
- **Passives.** They have an icon too, with a different frame, because they work on their own and are not clicked. A passive has either a single use in the game or no limit, and it spends its use when it acts.
- **When the card enters.** It depends on the ability, not on the card: some act when the card enters the board, and some can be used as soon as it is placed. The card still cannot attack until the next turn of its owner (`BOARD-8`).
- **Wait before the first use.** An ability that cannot be used yet when its card enters, such as one that needs 2 rounds on the board, is in black and white with the rounds left, "2 R", counting down, also when it has a single use.
- **Attacks.** Using an ability takes no attack of the card (`BOARD-9`), unless its text says that the card cannot attack when it uses it.
- **First click.** An ability that needs no target is used with the first click on its icon, also when it has a single use: a mistake is part of the fun. Each player can ask for a second click in the settings (`UI-33`).

How the player uses an ability is chosen by the client, among three options shown in images. On the board, an icon drawn inside the card is about 5 px wide with 2 players and no zoom, so it cannot be clicked there without zooming in.

1. A click on the own card shows its icons next to it, at a size that can be clicked.
2. The icons of the chosen card are in a fixed bar at the bottom of the screen.
3. The icons are clicked on the card itself.

The images are local, in `docs/cartas/decisiones del cliente/uso de las habilidades/`, and not in this repository, because they show the cards of the board game.

## Open questions

- **[OPEN]** Which of the three options is used. Decided by the client.
- **[OPEN]** How the other players see that an ability has been used.
- **[OPEN]** Whether the abilities of an equipment have an icon on the card that carries it (`EQUIP-4`).
- **[OPEN]** Where the icons are in a card of a basic deck and in one of a free deck (`FORMAT-12`), and how many fit.
- **[OPEN]** What the format of a deck needs: the icon, the name and the text of each ability, the rounds it waits before its first use and between uses, and whether the card cannot attack when it uses it. The format of the generator only has the uses in the game and in each round.

## Decision
