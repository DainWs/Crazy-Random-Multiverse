# SPECS

Functional specification of Crazy Random Multiverse. Source of truth for behavior. Derived from `docs/requirements.md`, the previous frontend backlog and the decisions taken with the product owner.

## Conventions

- Every rule has an identifier (`COMBAT-3`). Tests and roadmap tasks refer to rules by that identifier.
- Identifiers are never reused. A removed rule leaves a gap in the numbering.
- Rules with a non-obvious outcome have scenarios in Given/When/Then form.
- **[OPEN]** marks something that must be resolved by a person before being implemented. Do not guess it.
- **[Post-MVP]** marks a rule that is part of the design but is not built in the MVP.

## Sections

The index of every file of `docs/specs/`, with the prefixes and the rules it holds, is the Specification section of `docs/index.md`.

## Overview

A strategic showdown. Each player receives a random leader card, shown publicly. The objective is to eliminate the enemy leaders before they eliminate yours.

## Architecture constraints

- **ARCH-1** The backend holds the only authoritative game state, in memory.
- **ARCH-2** The frontend is a view of that state. It sends commands and renders confirmed results; it never mutates game state before the server confirms.
- **ARCH-3** Commands use REST `POST /game/{gameCode}/action`. Updates use Socket.IO events. See `docs/specs/contract.md`.

## MVP scope

- **SCOPE-1** The first playable version covers deal, placement, combat and victory or defeat, every player against every other.
- **SCOPE-2** The base content is at least one Leader, three Warrior types (Common, Uncommon, Rare) and basic equipment, and the MVP ends when a party can play with an uploaded deck (`docs/specs/uploaded-decks.md`, Phases 17.1 to 17.4 of `docs/roadmap/roadmap.md`), decided by the product owner on 2026-12-25 in place of the cards that Phase 17 was going to add to `CARD-5`, also with a free deck (`FORMAT-12`), added by the product owner on 2026-12-30, and the section "MVP pre-delivery" of `docs/roadmap/roadmap.md` is done, added by the product owner on 2026-12-12.
- **SCOPE-3** The only game mode is Classic. The party still shows a mode selector.
- **SCOPE-4** Out of the MVP, besides every rule marked **[Post-MVP]**: spells, abilities, teams, complex equipment effects, infinite stats, true damage, combat log, translations other than Spanish, spectators from outside the game, premium animations, cursor animations and sounds.
- **SCOPE-5** The AI is a rival played by a language model, specified in `docs/specs/ai.md` and built in its own phase (`docs/roadmap/roadmap-archive.md`, Phases 14.1 and 14.2).

## Non-functional requirements

- **NFR-1** The MVP sets no numeric targets for capacity or latency until there are measurements.
- **NFR-2** All state is lost when the server restarts.
- **NFR-3** The session id is a credential and is never shared with other users. The id they see is a public one (`CON-24`).
