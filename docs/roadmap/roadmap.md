# ROADMAP

Phased work plan. One phase per session. Mark bullets `- [x]` in the same commit as the work that completes them. Closed phases are in `docs/roadmap/roadmap-archive.md`, closed decisions in `docs/roadmap/decisions.md` and proposals not planned yet in `docs/ideas/`.

**MVP goal:** a complete game loop: deal -> placement -> combat -> victory/defeat.

**MVP scope:** Phases 1 to 13 (including 2.5, 2.6, 5.5, 11.1 to 11.9 and 12.1 to 12.3). Phases 14 and 15 and the Post-MVP section are out of it.

## Phase 12.1 — Lobby: backend

Started at: `ec61b786`
Review 1: changes requested at `004c98dd`
Review 2: approved with observations at `860afd85`


The backend of users and parties, which the screens of Phase 12.3 need. Split from Phase 12 by the product owner on 2026-11-29.

- [x] Users: check the backend against `USER-*` and implement the differences: the default name (`USER-2`), the name rules with the name stored trimmed (`USER-4`), deleting the user when the session expires (`USER-7`), and the name change rejected inside a party with `exception.user.in_party` (`USER-3`, decided by the product owner on 2026-11-29). Fix `WebUserController.setAccount`, which saves a clone of the session user over the stored one, so the user loses their sockets and stops receiving events, and ignore the `id` of the body (`CON-35`). Split from one bullet by the product owner on 2026-11-29
- [x] Parties and loading: check the backend against `PARTY-*` and `LOAD-*` and implement the differences: the default capacity of 4 (`Party` uses 5) and its range, the capacity below the members rejected with `max_users_out_of_range` (`PARTY-2`), the minimum to start (`PARTY-9`), rejecting a start or a configuration change on a locked party (`PARTY-3`, `PARTY-9`), the result time counted as locked (`LOAD-1`), the owner succession (`PARTY-7`) and `exception.party.user_not_in_party` (`PARTY-6`). Send `gameMode` in `PartyDto`: `ModelMapper.toPartyDto` never sets it (`PARTY-3`). Keep the members in the order they joined (`CON-38`): today `Party` keeps them in a `HashMap`, so the owner can be last. The name of the party is in its own bullet below. Split from one bullet by the product owner on 2026-11-29
- [x] Requests without a required field: a `PUT /party/{partyCode}` without `gameMode` or `maxUsers` rejected with `exception.request.malformed` instead of the 500 it gets today (`CON-35`, `CON-37`), and a `PUT /user` without `username` rejected with `exception.request.malformed` (`CON-37`). Split from one bullet by the product owner on 2026-11-29
- [x] Name the party after its owner (`PARTY-11`): today `ModelMapper` sends `Party of <name>`, and it must send only the current name of the owner. The client shows it with a text of its own in Phase 12.3. Decided by the product owner on 2026-11-24

## Phase 12.2 — Keyboard and game menu

The keyboard of the whole frontend and the **game menu**, the one that Escape opens during a game (`UI-36`). Split from Phase 12 by the product owner on 2026-11-29.

- [ ] Add `KeyboardSystem` to `core/`, the only listener of the keyboard of the frontend, before the game menu (`UI-36`) of the bullet below. Decided by the product owner on 2026-11-29, over Phaser handling Escape on the game screen and over an event bus that every piece hears, because with the bus one Escape would close a panel and open the menu.
  - **One listener.** A single `keydown` listener on `window`, and the keyboard of Phaser turned off in the configuration of the game, so the `WeakSet` of repeated keys of `GameHudView` goes away; update its entry "A key is handled twice" of `docs/guides/phaser4-troubleshooting.md`.
  - **Layers.** Each piece that uses keys pushes a layer when it opens and removes it when it closes: the confirmation dialog (`UI-32`), the notices (`UI-9`, `UI-10`, `UI-18`, `UI-24`, `PARTY-12`), the settings screen and the help panel (`UI-33`, `UI-34`), the game menu (`UI-36`), the selection of an attack (`VIEW-4`), the drag (`VIEW-32`), the result of the game (`VIEW-23`) and the game itself, at the bottom. A layer removed out of order leaves the stack without touching the focus. A layer of Phaser is removed where its view removes its other listeners (`docs/constitution.md`, section 7), with a test, because a layer left in the stack would take every key.
  - **Propagation.** A key goes down the stack from the top, as the events of the browser do, and each layer answers one of three: it uses the key and stops it, it uses the key and lets it go on, or it does not use it. A layer is blocking unless it says otherwise: a blocking layer stops every key it does not use, so nothing under it receives keys, and forgetting an answer leaves the key stopped instead of reaching what is under it. A key that some layer used has its default of the browser cancelled, and one that no layer used keeps it, so typing in the fields of the name and of the code works. Decided by the product owner on 2026-11-29.
  - **A panel and its layer together.** The function of `SettingsSystem` that opens a panel (the settings screen, the help panel, the game menu) pushes its layer, and the one that closes it removes it, so what is open and what receives the keys never disagree. Decided by the product owner on 2026-11-29.
  - **One table of keys.** Every key that does something (Space, Escape, Tab, Shift+Tab, the arrows, Enter) and the key of its text are in one table of `KeyboardSystem`, and the tab "Controles" of the settings screen (`UI-33`) is drawn from it, so it cannot say something different from what the game does. Decided by the product owner on 2026-11-29.
  - **Escape** (`UI-36`), from the top of the stack:

    | Layer | Escape | Blocking |
    |---|---|---|
    | Result (`VIEW-23`) | Does not use it | Yes: Escape does nothing |
    | Confirmation dialog (`UI-32`) | Presses "No" and stops it | Yes |
    | Notices (`UI-9`, `UI-10`, `UI-18`, `UI-24`, `PARTY-12`) | Does not use it | Yes: the menu does not open under a notice |
    | Settings screen and help panel (`UI-33`, `UI-34`) | Closes and stops it | Yes |
    | Game menu (`UI-36`) | Closes and stops it | Yes |
    | Selection of an attack (`VIEW-4`) | Cancels and stops it | No |
    | Drag (`VIEW-32`) | Cancels and lets it go on | No |
    | Game | Opens the menu and stops it | — |

    A test goes through every row: "cancels and stops it" of the attack and "cancels and lets it go on" of the drag differ in a single answer, and changing it by mistake would open the menu on cancelling an attack.
  - **Focus of the browser.** A layer of Vue moves the focus into itself when it opens, keeps Tab and Shift+Tab inside it, and gives the focus back to the element that had it when it closes. While the layer on top is drawn by Phaser, the focus leaves the elements of Vue, so Enter or Space do not press a button under it. The focusable elements include `[tabindex]` and skip hidden ones, and a layer of Vue waits for its element with `onMounted` or a `watch` with `flush: 'post'`, not with `queueMicrotask`. The game menu keeps its own selection (`UI-36`).
  - **What it replaces.** `frontend/src/views/FocusTrap.ts`, the listeners of `SettingsPanel.vue` and `HelpPanel.vue`, `GameHudView.onKeyDown` and the Escape of `AttackTargetingPerspective` and of the drag. Add `KeyboardSystem` to the systems of `core/` in `.claude/skills/frontend-conventions/SKILL.md`, section 1, and to the diagram of its section 11 if it names the keyboard. Replaces the fix of `FocusTrap.ts` moved from the pending tasks on 2026-11-24
- [ ] Make the two sections of the help panel scroll with the keyboard (`UI-34`): in `frontend/src/views/HelpPanel.vue` the scroll area has no `tabindex` and `frontend/src/views/FocusTrap.ts` only focuses buttons, so Tab does not reach it. Do it with `KeyboardSystem` above, whose focusable elements include `[tabindex]`. Add a browser test in `e2e/help.spec.ts` that scrolls a section with the keyboard. Moved from the pending tasks by the product owner on 2026-11-24
- [ ] Game menu: Escape and the gear button drawn in Phase 11.9 open it, with "Reanudar", "Ajustes" and "Ayuda", the gear stops opening the settings screen directly, and the help button that Phase 11.9 draws in Phaser is removed from the game screen (`UI-36`, `VIEW-60`, `VIEW-61`). Remove then the notes "Until Phase 12.2" of `UI-33`, `UI-34`, `VIEW-58`, `VIEW-60` and `VIEW-62`, and the help button "until Phase 12.2" of the tree of `.claude/skills/frontend-conventions/SKILL.md`, section 11; the note "Until Phase 12.3" of `UI-33`, about the main menu, goes with the option "Ajustes" of the main menu in Phase 12.3. Escape follows the order of `UI-36`, cancels a drag and opens the menu (`VIEW-32`), and does nothing during the result, where no part of the HUD is drawn (`VIEW-23`, `UI-8`). The help panel and the settings screen close to the game. Escape reaches the menu as a layer of `KeyboardSystem` (bullet above), and outside the game screen it does nothing (`UI-33`). The texts of `UI-36` were approved by the product owner on 2026-11-22. Update the tests and regenerate locally the reference images that show the help button
- [ ] Change the focus of the confirmation dialog (`UI-32`, `VIEW-42`) to the blinking underline of the game menu (`VIEW-60`), without the arrow, and replace the white frame. Decided by the product owner on 2026-11-22; do it with the game menu bullet above. The underline of the dialog follows the skin of the HUD, as the rest of the dialog (`FX-10`), decided by the product owner on 2026-11-24. Update first `VIEW-42` and `UI-32`, the section Skins of `VIEW-60`, which says that only the options of the menu are drawn this way, and the list of `UI-30` of what does not pulse with reduced motion. Whether the dialog has the gold wait of 400 ms of `VIEW-60`, and the thickness and the distance of the underline in board units, are decided with the product owner when `VIEW-42` is updated

## Phase 12.3 — Main menu, party list, party screen and settings

The screens before a game: the **main menu** (`UI-1`), not the game menu of Phase 12.2, the party list, the party screen and the settings screen. It needs Phase 12.1 for the server and Phase 12.2 for the keyboard. Split from Phase 12 by the product owner on 2026-11-29.

- [x] Decide with the product owner, and write in `UI-32` and `UI-15`, before the other bullets of this phase: what is shown when a notice opens while another one is open, for example the kick of `PARTY-12` over the lost connection of `UI-9` (one over the other, one after the other, or the new one replacing the old one); and whether the confirmations of the party screen, to leave and to kick (`UI-15`), which Vue draws, look and work with the keyboard as the confirmation dialog of the game (`UI-32`, `VIEW-42`). Recorded by the product owner on 2026-11-29
- [ ] Write in `UI-14` and `UI-19` the text that shows the name of a party, "Partida de <name>" (`PARTY-11`, `UI-2`), and show it in the party list and the party screen. Decided by the product owner on 2026-11-24
- [ ] Write with the product owner the look of the main menu, the party list, the party screen and the settings screen, one file each in `docs/specs/ui/components/`, with their rows in `docs/index.md`, before the bullets of this phase that build them: which the options of the main menu aligned to the left are and how they are drawn, since `VIEW-60` says that only the options of the game menu have its arrow and underline. Decided by the product owner on 2026-11-24. Write them from the images of `docs/mockups/`, approved on 2026-11-29, with the texts of the tab "Controles" (`UI-33`). The rules the images contradicted were changed on 2026-11-29: `VIEW-60`, `UI-13`, `UI-14`, `UI-18`, `UI-32`, `UI-33` and `PARTY-12`
- [ ] Party list: a screen of its own, opened from the main menu, with a button to go back to it, loaded when it opens and with a refresh button, with the members out of the capacity, the join button disabled for a full party, and a rejected join shown as a message below the list that reloads it, and the field to join with the party code below the list, aligned to the right, with its failures below it (`UI-1`, `UI-14`, `UI-17`, `UI-18`)
- [ ] Lobby: listing, owner controls, kicking, configuration (`PARTY-*`, `UI-23`), and the notice with "Aceptar" for a kicked user (`PARTY-12`, `UI-32`); leaving is already in Phase 2.5. Leaving and kicking ask for confirmation (`UI-15`)
- [ ] Show a rejected start as a message below the start button (`UI-20`), and disable kicking and the configuration while the party is locked, keeping leaving enabled (`UI-16`)
- [ ] Name of the user: the main menu shows "Jugando como <name>", and the name is changed in the tab "Perfil" of the settings screen, saved with `PUT /user` by "Guardar" or Enter, with a rejected name shown below the field, and disabled inside a party with its text (`USER-3`, `UI-13`)
- [ ] Settings screen in full screen, on the main menu and on the game screen, with the tabs "Perfil", "Gráficos", "Controles" and "Créditos" on its left, opening on "Perfil", and the X in its top right corner (`UI-33`). "Gráficos" holds the camera and the dimming, "Controles" lists the keys to be read only, from the table of keys of `KeyboardSystem` (Phase 12.2), and "Créditos" waits for the text of the product owner (the `[OPEN]` of `UI-33`). Decided by the product owner on 2026-11-29
- [ ] Replace the settings button of the main menu with the option "Ajustes", one of the options of the main menu aligned to the left, and remove `frontend/src/views/SettingsButton.vue` (`UI-33`). Show a failure of creating a party as a notice with "Aceptar" (`UI-18`). Remove then the note "Until Phase 12.3" of `UI-33`. Decided by the product owner on 2026-11-22
- [ ] Style the main menu and the party screen, which use the default controls of the browser, as the files of the bullet that writes their look say, with `docs/mockups/` as the visual reference, and show the members with the owner first and the others in the order they joined (`UI-19`, `CON-38`), which the server keeps from Phase 12.1

## Phase 13 — Testing

Cross-cutting tests are in `docs/roadmap/roadmap-test.md`.

- [ ] Complete T13 of `docs/roadmap/roadmap-test.md`

## Phase 14 — AI

The AI is rethought around an LLM, starting from nothing. The current implementation is removed in Phase 2.

- [ ] Discuss the specifications of the LLM model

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
- [x] Resolve the apparent `ActionMapper.toPlayerCode()` recursion bug
- [ ] Fix the order of the state sent when a socket is bound (`CON-23`): with Engine.IO v4, `netty-socketio` 2.0.12 runs the connect listeners on the handshake, so `SocketIOConnectionManager` sends the state before the namespace connect ack. The client works around it by starting the sync on `connecting`/`reconnecting` (`SessionSystem`), which blanks the screen for the whole reconnection, behind the notice of `UI-9`. The library has no hook after the ack; the options are a client request for the state (a new event, changing `CON-23`) or a delayed send
- [ ] Ignore the events of a game the user no longer has, remembering the code of the last one, and discard a `GAME_SYNC` or `GAME_LOADING` of the followed game whose `sequence` is lower than that of the last event applied (`CON-12`, `SPEC-3`): `GameStateApi` applies every `game:event`, and `GameEventQueue` applies every snapshot, rewinding the queue, so one in flight when a spectator leaves, or when a socket is bound after the game ended (`CON-23`), would rebuild the game state while the user is in the main menu or the party, and a late one of the previous game would restart the queue of the new one. The server stops sending them, so it only happens in a race
- [ ] Give `SettingsSystem` and `SessionSystem` a subscription of their own (a function that receives a listener and returns the one that removes it), so `frontend/src/scenes/Game.ts` stops importing `watch` from `vue` to follow the camera of the board and Phaser does not depend on Vue. Low priority: do it when that part is touched. Recorded by the product owner on 2026-11-29
- [ ] Remove `EventPublisher.publish(EventCode)` and its two implementations: nothing calls it (`Game` always sends details), and it builds `new EventDetails(null)`, whose `getGameCode()` would fail with a null game
- [ ] Make the HUD follow the snapshot of the board it is showing, not the live state (`UI-3`): `GameHudView` reads `StoreSystem` on every frame, so the round, the turn and the spectator buttons can run ahead of the animations of the board (`CON-12`)
- [ ] Define how production serves the frontend and the backend under one origin, routing `/resources` like the REST paths (`CON-29`): `config.prod.mjs` has no proxy and the relative URLs depend on it
- [ ] Read the Socket.IO port from `crm.communication.socket-io.port`, 9092 by default, instead of hardcoding it in `SocketIOConfiguration` (`CON-1`)
- [ ] Replace any use of `exception.game.not_in_progress` with `exception.player-action.game_not_in_progress`, the only key of `TURN-7` in the contract. `PassTurnAction` returned the old one on 2026-11-05; the code was not checked when the key was removed from the contract
- [x] Decide what to do with `GameBehaviorIntegrationTest`: kept as it is, abstract and with no subclass. The test of T5 of `docs/roadmap/roadmap-test.md` does not use it, because it needs the real services. `GameEventWatcher`, `GameEventDebuger`, `PartyPopulator`, `UserPopulator` and `PersistenceTestConfiguration` are only referenced among themselves
- [ ] Send `damage`, `armor` and `health` of `CardDto` also with a value of 0, and `maxHealth` on combatants, and make them required in the frontend types (`CON-33`)
- [ ] Stop waiting for a missing event after 10 seconds and go on with the next one, discarding it if it arrives later, with the time in a client constant (`CON-12`)
- [ ] Reject `GET /game/{gameCode}/resources` with `exception.access_denied.wrong_game` for a spectator who left the game (`CON-28`, `SPEC-3`): `LoadUsecase.getManifest` only checks that the user is a player of it, and `Player.hasLeft` is ignored
- [ ] Find the frontend test that failed once in a full run (1 of 454, `npx vitest run`) and passed in the next runs, so it may be flaky. Its name was not recorded
- [x] Stop the pulse of the gold frame when its slot is destroyed (`VIEW-20`): `ZoneSlotView.preDestroy` only removes the listener of `pulseReadyMark`, so `pulseTurnGlow` keeps running on `UPDATE` and reads `this.scene.time` of a destroyed slot. Found on 2026-11-14 recording the elimination of a rival in a game of three without reduced motion: the error `Cannot read properties of undefined (reading 'time')` repeats on every frame, the animations freeze, the zone never shows its veil (`VIEW-11`) and gameplay stays disabled (`UI-4`). The browser tests run with `reducedMotion: 'reduce'`, which skips the read of the clock, so none catches it: add one without reduced motion. `showReadyMark` also removes the listener of `pulseTurnGlow`, which stops the gold pulse of a leader that can attack
- [ ] Make a card of a zone on the left or right side shake from top to bottom on the screen, along its zone, instead of from left to right: seen on 2026-11-14 by the product owner in the recording of the death of a leader in the left zone of a game of three. It contradicts `VIEW-5`, which says that the target moves horizontally on the screen: change `VIEW-5` first, with the direction for each side (`VIEW-1`, `VIEW-13`)
- [x] Replace `IllegalAccessException` in `PlayerUsecase` with an `AccessDeniedException` that extends `UsecaseException`
- [x] Mark `VIEW-9` as **[Post-MVP]** and add sounds and cursor animations to `SCOPE-4`
- [x] State in `PARTY-5` that the party screen shows its code to be copied, and that its format is up to the server
- [x] State in `docs/specs/interface.md` that the party list is loaded when its screen opens and with a refresh button (`PARTY-4`)
- [x] State in `UI-13` that the interface does not offer renaming inside a party, although the server accepts it (`USER-3`). Since 2026-11-29 the server rejects it too, with `exception.user.in_party` (Phase 12.1)
- [x] State in `SPEC-3` and `UI-8` that a spectator has a leave button, as an exception to the disabled interaction, and stops receiving the events of the game after leaving
- [x] State in `docs/specs/interface.md` that surrendering asks for confirmation (`ELIM-2`)
- [x] State in `USER-4` that spaces are trimmed before validating the length, and in `USER-2` that the default name follows `USER-4`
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

