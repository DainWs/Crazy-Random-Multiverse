# ROADMAP

Phased work plan. One phase per session. Mark bullets `- [x]` in the same commit as the work that completes them. Closed phases are in `docs/roadmap/roadmap-archive.md`, closed decisions in `docs/roadmap/decisions.md` and proposals not planned yet in `docs/ideas/`.

**MVP goal:** a complete game loop: deal -> placement -> combat -> victory/defeat.

**MVP scope:** Phases 1 to 13 (including 2.5, 2.6, 5.5, 11.1 to 11.9 and 12.1 to 12.3). Phases 14 and 15 and the Post-MVP section are out of it.

## Phase 14 — AI

The AI is rethought around an LLM, starting from nothing. The current implementation is removed in Phase 2. Its rules are in `docs/specs/ai.md`. Split in two by the product owner on 2026-12-04: the AI in the party (14.1), and the AI playing (14.2).

## Phase 14.1 — AI: in the party

Started at: `8de140cc`
Review 1: changes requested at `b6203981`
Review 2: changes requested at `e2d0ec4a`. The product owner decided on 2026-12-07 to fix its findings and close the phase without a third round, and accepted the convention of the braces of the arrow functions (`.claude/skills/frontend-conventions/SKILL.md`), which the phase added outside its bullets

- [x] Discuss the specifications of the LLM model (`docs/specs/ai.md`, decided by the product owner on 2026-12-02)
- [x] Decide with the product owner, from an image of the party screen, whether the row of an AI has a mark (the `[OPEN]` of `VIEW-71`). The button "Añadir IA" goes with the configuration controls, decided on 2026-12-04
- [x] Backend: the AIs as members of a party (`AI-1` to `AI-5`, `PARTY-7`, `PARTY-8`), with `UserDto.ai`, `PartyDto.aiAvailable`, `POST /party/{partyCode}/ai`, `exception.party.ai_unavailable`, `crm.ai.enabled` and `crm.ai.model` (`AI-6`, `CON-35`, `CON-38`). If the code needs a common abstraction of a user and an AI, ask first (`docs/constitution.md`, section 4)
- [x] Backend: the AI as a player of the game: it confirms the load at once (`AI-13`), and the game and its party are removed when no person is left (`AI-17`). Until Phase 14.2 the AI asks no model: the server passes its turn, as in `AI-15`, `crm.ai.action-delay` after the turn starts (`AI-16`), on a scheduled task that takes the lock of the game and passes only if the AI still has that turn. Decided by the product owner on 2026-12-04: passing in the thread of the event of the turn chains the turns without end when only AIs are alive and a person watches, and overflows the stack
- [x] Frontend: `UserDto.ai` and `PartyDto.aiAvailable`, the button "Añadir IA" of the party screen and the text of `exception.party.ai_unavailable` (`UI-23`, `VIEW-71`)

## Phase 14.2 — AI: playing

- [ ] Backend: the trimmed state and the menu of valid values (`AI-8`, `AI-9`), with a test of every kind of action of the menu: each combination it offers is accepted by the server
- [ ] Backend: the AI in the game, against a fake model in the tests: the turn one action at a time without surrendering (`AI-14`), the turn passed on a failure, a timeout, an answer that cannot be read or a rejected action (`AI-15`), the late answer discarded (`AI-15`), the minimum time between actions (`AI-16`) and the log of the answers (`AI-12`). Waiting for the model never holds the lock of the game (`docs/constitution.md`, section 9)
- [x] Research with the product owner which local model plays (`AI-6`): kinds (a dense model or a mixture of experts), sizes, speed and how well each one keeps to the menu. Done on 2026-12-04 on a Strix Halo with Ollama 0.33.2: the API compatible with OpenAI constrains the answer to the menu (no answer out of it in more than 900), gemma4 12B and qwen3.8 27B chose a good action in 80 of 90 requests, and gemma4 took 6 seconds at most against 16. The product owner chose `gemma4:12b-it-q4_K_M` (`AI-6`), one list of slots per warrior to move (`AI-9`), the settings of the request (`AI-10`) and 120 seconds of timeout (`AI-15`). The first text of the instructions (`AI-11`) is this one:

  ```text
  You are an AI player of a card game. You hold one seat against the other players.
  Goal: kill the leaders of the other players and keep your own leader alive. The last player with a living leader wins.

  Board: each player has a zone. Row 0 holds only the leader. Row 1 (back) and row 2 (front) hold up to 3 warriors each.
  - Place (PUT_ACTION): put a warrior from your hand in a free slot. The back row must be full before the front row. A placed warrior cannot attack until your next turn.
  - Move (MOVE_ACTION): move a warrior inside your zone, or swap two warriors. Free.
  - Attack (ATTACK_ACTION): each of your cards attacks at most once per turn. A back-row card is protected while its front row has cards. A leader is protected while its zone has warriors, and it can only attack when your zone has no warriors.
  - Damage: physical damage hits physical armor first and ignores magic armor; magic damage hits magic armor first and ignores physical armor. An attack hits armor or health, never both. A card dies at 0 health.
  - Equip (EQUIP_ACTION): add the values of an equipment card from your hand to one of your cards on the board. Free, and it does not use the attack.

  Each message gives: "you" (your player code), "state" (the board; each card has its position, damage, armor and health), "hand" (your cards) and "menu" (the only values you may use).
  Answer with one action. Write a short reasoning first, then the action. Prefer, in this order: kill an exposed leader, kill a card that can die this turn, protect your leader by filling your rows, make your strongest attacks, and pass (PASS_TURN) only when nothing useful is left.
  ```

  The menu of the research encoded a slot of the own zone as `"<row>-<column>"`, a card of another player as `"<playerCode>@<row>-<column>"` and a card of the hand as `"<type>:<code>"`, and every model handled it
- [ ] Backend: the client of the chat API compatible with OpenAI, with the answer constrained to the menu (`AI-6`, `AI-10`), and the instructions in English (`AI-11`). A new dependency is asked first. Its tests use a local double, never the network (`docs/constitution.md`, section 11). A person checks that Ollama and llama.cpp constrain the answer the same way through that API, and records it in the "Pending checks" of `docs/roadmap/roadmap-test.md` if it is not done in the phase
- [ ] With the product owner and `gemma4:12b-it-q4_K_M`, served by Ollama, in real games: review the instructions (`AI-11`) and set `crm.ai.action-delay` (`AI-16`). It needs a person with a model, so it is recorded in the "Pending checks" of `docs/roadmap/roadmap-test.md` if the phase closes before

## Phase 15 — Skins

**[Post-MVP]** Skins of the HUD and of the battlefield (`FX-10` to `FX-21`). It needs Phase 11.1 (the minimum contrasts and text size of `FX-20`), Phase 11.5 (the default look, which is the default skin of `FX-19`) and the settings screen (`UI-13`, `UI-27`).

- [ ] Make `HudSkin` hold the value of every piece in the skin itself, with the optional code that draws a piece (`FX-18`), and let a skin define only part of them, taking the rest from the default skin (`FX-11`). Today it only has data and cannot describe the cut corners or the double border of `docs/skins/huds/fantasy/`
- [ ] Take the colors of the battlefield out of `PaletteColor` and into `BattlefieldSkin` (`FX-19`): today a new battlefield means editing `Palette.ts`, and `BattlefieldSkin` has only three colors, while the proposals of `docs/skins/battlefields/` are scenes. Decide with the product owner which parts of a battlefield a skin defines, and write it in `FX-10`
- [ ] Add a catalog for each element and choose the skin from it (`FX-11`, `FX-12`), instead of the default skins that `HudSystem` and `ScenerySystem` hold (Phase 11.9). The choice is read from the settings of the player (`UI-27`). A skin that cannot be used shows the default look (`FX-21`)
- [ ] Load the resources of a skin, such as images and fonts, when it is chosen. A new font file is a new asset: ask before adding it
- [ ] Check in a test, for every skin of the catalog, the minimum contrasts and text size of `FX-20`, so a skin that does not keep them cannot be added. The marks of the board follow the skin of the HUD and are drawn over the battlefield, so they are checked for every pair of a skin of the HUD and a skin of the battlefield
- [ ] Write in `.claude/skills/frontend-conventions/SKILL.md` how to add a skin (`FX-19`), with one skin of the repository as the example
- [ ] Port the skins of `docs/skins/`, one skin per commit, with a reference image of each. Which ones are ported first is decided with the product owner

## Pending tasks

Not tied to a phase.

- [ ] **Urgent.** Read the code and find out exactly what `frontend/src/scenes/GameLoad.ts` is for (`UI-17`, `VIEW-29`). It is a Phaser scene with a status text and a retry button (`ui.game_load.retry`), while `docs/roadmap/roadmap.md` says the loading screen is a Vue panel. Nothing says that the loading must be in Vue: the loader of Phaser only works inside a scene, so a loading scene is expected, and the retry button probably covers a failed load of the resources. The reasonable split would be that Phaser loads and Vue shows the screen, but that is only confirmed by reading the code. Answer in the roadmap, with the file and line of each piece: what `GameLoad.ts` loads and what its retry retries, which part of the loading screen is drawn by Phaser and which by Vue, and whether anything is dead code or duplicated. Then fix the documents (`docs/roadmap/roadmap.md`, `.claude/skills/frontend-conventions/SKILL.md`) if they are out of date. This task only finds out: it does not move anything
- [ ] Add the option "Atenuar el resto al atacar" to the settings screen, off by default, and dim the cards that are not the attacker nor a valid target while a card is selected (`VIEW-4`, `UI-33`). Show the product owner the 40% opacity before closing it
- [ ] Fix the order of the state sent when a socket is bound (`CON-23`): with Engine.IO v4, `netty-socketio` 2.0.12 runs the connect listeners on the handshake, so `SocketIOConnectionManager` sends the state before the namespace connect ack. The client works around it by starting the sync on `connecting`/`reconnecting` (`SessionSystem`), which blanks the screen for the whole reconnection, behind the notice of `UI-9`. The library has no hook after the ack; the options are a client request for the state (a new event, changing `CON-23`) or a delayed send
- [ ] Ignore the events of a game the user no longer has, remembering the code of the last one, and discard a `GAME_SYNC` or `GAME_LOADING` of the followed game whose `sequence` is lower than that of the last event applied (`CON-12`, `SPEC-3`): `GameStateApi` applies every `game:event`, and `GameEventQueue` applies every snapshot, rewinding the queue, so one in flight when a spectator leaves, or when a socket is bound after the game ended (`CON-23`), would rebuild the game state while the user is in the main menu or the party, and a late one of the previous game would restart the queue of the new one. The server stops sending them, so it only happens in a race
- [ ] Give `SettingsSystem` and `SessionSystem` a subscription of their own (a function that receives a listener and returns the one that removes it), so `frontend/src/scenes/Game.ts` stops importing `watch` from `vue` to follow the camera of the board and Phaser does not depend on Vue. Low priority: do it when that part is touched. Recorded by the product owner on 2026-11-29
- [ ] Remove `EventPublisher.publish(EventCode)` and its two implementations: nothing calls it (`Game` always sends details), and it builds `new EventDetails(null)`, whose `getGameCode()` would fail with a null game
- [ ] Make the HUD follow the snapshot of the board it is showing, not the live state (`UI-3`): `GameHudView` reads `StoreSystem` on every frame, so the round, the turn and the spectator buttons can run ahead of the animations of the board (`CON-12`)
- [ ] Define how production serves the frontend and the backend under one origin, routing `/resources` like the REST paths (`CON-29`): `config.prod.mjs` has no proxy and the relative URLs depend on it
- [ ] Read the Socket.IO port from `crm.communication.socket-io.port`, 9092 by default, instead of hardcoding it in `SocketIOConfiguration` (`CON-1`)
- [ ] Replace any use of `exception.game.not_in_progress` with `exception.player-action.game_not_in_progress`, the only key of `TURN-7` in the contract. `PassTurnAction` returned the old one on 2026-11-05; the code was not checked when the key was removed from the contract
- [ ] Send `damage`, `armor` and `health` of `CardDto` also with a value of 0, and `maxHealth` on combatants, and make them required in the frontend types (`CON-33`)
- [ ] Stop waiting for a missing event after 10 seconds and go on with the next one, discarding it if it arrives later, with the time in a client constant (`CON-12`)
- [ ] Reject `GET /game/{gameCode}/resources` with `exception.access_denied.wrong_game` for a spectator who left the game (`CON-28`, `SPEC-3`): `LoadUsecase.getManifest` only checks that the user is a player of it, and `Player.hasLeft` is ignored
- [ ] Find the frontend test that failed once in a full run (1 of 454, `npx vitest run`) and passed in the next runs, so it may be flaky. Its name was not recorded
- [ ] Make a card of a zone on the left or right side shake from top to bottom on the screen, along its zone, instead of from left to right: seen on 2026-11-14 by the product owner in the recording of the death of a leader in the left zone of a game of three. It contradicts `VIEW-5`, which says that the target moves horizontally on the screen: change `VIEW-5` first, with the direction for each side (`VIEW-1`, `VIEW-13`)
- [ ] Hide the health bar of a leader (`VIEW-50`) and the background and the shadow of the side panel of a card (`VIEW-14`) during the result (`VIEW-23`): after Phase 11.9 they are still drawn by `game/zone/ZoneLabelsView.ts` and `game/cards/tooltip/GlobalCardTooltipView.ts`, outside `HudSystem`, so `HudSystem.hide()` does not reach them and they are seen under the veil. Do it when the piece of `FX-17` that draws them is decided (the `[OPEN]` of "Creating" in `.claude/skills/frontend-conventions/SKILL.md`, section 11). Decided by the product owner on 2026-11-23
- [ ] Review the performance of the game: frame rate and frame time of the board with 10 players, with the animations of Phase 11.4 running, and the cost of the full-screen effects. Measure first and record what is found; the browser tests take screenshots of the whole page on every poll, which is also slow
- [ ] Take off the listener of `prerender` that `frontend/src/game/cards/tooltip/GlobalCardTooltipView.ts` adds with an anonymous function, which is never removed when the scene shuts down (`docs/constitution.md`, section 7). Found by the review of Phase 11.9, in code that the phase did not write
- [ ] Put the rule that each test checks in a comment above it (`// FX-17`, `// VIEW-28`) in `frontend/test/core/HudSystem.test.ts` and `frontend/test/core/SkinnedPart.test.ts`, as `.claude/skills/frontend-conventions/frontend-tests.md` asks. Found by the review of Phase 11.9
- [ ] Make `HudSystem.getCardSidePanel` forget its three texts when any of them is destroyed, not only `name` (`frontend/src/core/HudSystem.ts`), and cut the lines over 130 characters of `HudSystem.ts`, `SkinnedPart.ts`, `GameResultView.ts` and `ScenerySystem.ts`. Found by the review of Phase 11.9
- [ ] Give a constant to the literals of `frontend/src/game/cards/tooltip/GlobalCardTooltipView.ts` (the spacings of `createEquipmentText` and the alpha of the shadow), as `PADDING` and `ATTACK_LINE_GAP` already are. Found by the review of Phase 11.9, in code the phase touched only in part

## Post-MVP

Out of the MVP (`SCOPE-4`). When an item starts being worked out it becomes an idea of `docs/ideas/` (`/add-idea`), and its bullet leaves this list.

- Spells (including exposing `UseCardAction` and `UseSpellAction` in the API), autotrigger (`R`) spells and complex equipment effects
- Teams: a team model in the backend (from the game configuration and from spells) and its exposure to the frontend (for example a `team` in each `ZoneDto`), and in the interface: display, team victory and dead teammates
- Vote to kick a player in the middle of a game (the MVP has no turn time limit, so a disconnected player blocks the game until their user is deleted, and one who stays connected without acting blocks it until a session of the game expires, `TURN-4`, `USER-7`)
- Several decks instead of a single one per server: today one `Deck` bean, which is also the `CardRepository`, is injected into every game mode, and `PersistenceConfiguration` backs off if the application provides its own `Deck`; decide how a deck is chosen (per party, per game mode, uploaded as a zip, `VAR-3`), who uploads it, its format, validation and lifetime before designing it
- Leaders do not repeat when the deck has enough for every player
- Names and descriptions for the leaders (`CARD-5`)
- Balance of the base content: higher rarities do not stand out (Alien, Epic, has 5 damage and 15 health, worse than Perro, Uncommon, with 10 and 10; Policía reaches 20 damage with Pistolón), and Argoth and Odin are not dealt, because the schedule has no slots for their rarities
- Equipment on enemy cards
- Losing equipment (`EQUIP-7`), and equipment that disappears when its card permanently changes owner (`EQUIP-8`)
- Cards that can attack more than once per turn (`BOARD-9`)
- Excess damage carried over to health from 100 physical damage (`COMBAT-10`), once its meaning is resolved
- Rival hands shown as backs, one for each type and warrior rarity, through `PlayerDto.handBacks` and their keys in `fixed`, with the back a rival receives animated (`CON-13`, `VIEW-3`, `VIEW-8`)
- Spectators from outside the game
- English translation
- Discussion: defensive programming between actions and the domain. Some rules are validated twice (for example `MoveAction.checkContext` and `Zone.putCombatant`); decide where each rule lives
- Infinite stats and true damage
- Excess damage of Legendary cards carried over to health (`COMBAT-5`), once Legendary cards are dealt
- Combat log and dynamic localization
- Premium animations (particles, special effects)
- Effects that grow with the rarity of a card, like the audio variants: a glowing card border, and a screen that dims with a heartbeat when it attacks. `CalmTargetingOverlay` and `CardActionPerspective` are kept for this and are not used by the click attack of Phase 4 (`FX-*` in `docs/specs/visual-effects.md`)
- Cursor animations
- The two effect layers of the battlefield (`FX-23`), created by `ScenerySystem` with the first effect of the battlefield (`.claude/skills/frontend-conventions/SKILL.md`, section 11). Moved out of Phase 11.9 by the product owner on 2026-11-22
- Centralized audio and sounds for placement, attack, death, turn and round changes, victory and defeat, and a click refused while attacking (`VIEW-9`), with more variants for rarer cards once `VIEW-22` is resolved (`VIEW-21`)
- Advanced trolling cards, green/red indicators, center-table behavior
- Skins of the HUD and of the battlefield, each one chosen on its own by each player, and turning the effects off by group (`FX-10` to `FX-21`, Phase 15). The HUD skins are built from base pieces (`FX-17`). Their last parts, after the turn panel, the buttons and the dialog: the notices, the result, the rejection message and the label of a spectator; the side panel of a card; the names of the zones, the health bars and the marks of the board; and the loading screen if Phaser draws it. Nothing drawn by Vue has a skin (`FX-10`)
- Settings screen, with the graphics quality and reduced motion options (`UI-27` to `UI-29`), audio settings, a color-blind palette chosen in the settings, responsive and touch layouts. The accessibility of the MVP is Phase 11.1

