---
id: IDEA-009
title: Animated cards
status: idea
date: 2026-12-31
rules: []
phase: null
---

# IDEA-009 — Animated cards

## Problem or opportunity

The illustrations of the cards are still images. The product owner asked on 2026-12-31 for the card of a Mythic of the board game with a small animation in its illustration, saw it, and asked to keep it as an idea.

## Proposal

The illustration of a card has a small animation in a loop, while its frame stays still. The first one lasts 4 seconds: a black hole turns, the stars twinkle and the character breathes slowly. It was made by moving the original illustration, without generating any image.

Today a deck with an animated image is rejected (`FORMAT-3`), and an image takes at most 1 MB (`FORMAT-2`). The example takes 1.05 MB at 512 × 768, the size of a card of a free deck (`FORMAT-12`).

The example is local, in `docs/cartas/cartas nuevas/Miticas/`, and not in this repository, because it shows a card of the board game.

## Open questions

- **[OPEN]** Which cards can be animated: only the Mythic ones, or those of any rarity.
- **[OPEN]** Where the animation is seen: always on the board, or only in the side panel (`VIEW-14`) and while the pointer is over the card. Without zoom, a card on the board is about 58 px wide with 2 players.
- **[OPEN]** How much it costs with several animated cards at once. It has to be measured before deciding.
- **[OPEN]** How it is saved in the deck: an animated image, or the pieces of the illustration and how they move. And its maximum size.
- **[OPEN]** What a player with reduced motion sees (`UI-29`).

## Decision
