# ROADMAP

Phased work plan. One phase per session. Mark bullets `- [x]` in the same commit as the work that completes them. Closed phases are in `docs/roadmap/roadmap-archive.md`, closed decisions in `docs/roadmap/decisions.md` and proposals not planned yet in `docs/ideas/`.

**MVP goal:** a complete game loop: deal -> placement -> combat -> victory/defeat.

**MVP scope:** Phases 1 to 17.3 (including 2.5, 2.6, 5.5, 11.1 to 11.9, 12.1 to 12.3, 14.1 and 14.2). It ends when the AI plays (Phase 14.2) and there are more cards to play (Phases 17.1 to 17.3), decided by the product owner on 2026-12-07 and 2026-12-25, and when the section "MVP pre-delivery" is done, added by the product owner on 2026-12-12. Phase 18 and the Post-MVP section are out of it.

## Phase 17 — More cards: uploaded decks

Added by the product owner on 2026-12-07 as "more cards to play" (`SCOPE-2`). On 2026-12-25 the product owner decided that they come from uploaded decks (`docs/specs/uploaded-decks.md`) instead of `CARD-5`, and that the first part deals only the cards without ability (`UPLOAD-9`). Three phases, in this order.

## Phase 17.1 — Uploaded decks: decimals and several attacks

Started at: `66f08a63`

On 2026-12-26 the product owner added to it the cards born with 0 health and the equipment that kills, when the limit of 1 health of `EQUIP-5` met the decimals.

- [x] Backend: the values of a card admit 2 decimals, computed exactly (`CARD-8`), in combat (`COMBAT-2` to `COMBAT-7`), in equipment (`EQUIP-5`, `EQUIP-6`) and in the events (`CON-21`)
- [x] Backend: a card can be born with 0 health if it has armor (`CARD-9`, `COMBAT-7`), and the health of a card is sent also when it is 0 (`CON-33`)
- [x] Backend: equipment can kill its card, the own leader included (`EQUIP-5`), and `PLAYER_EQUIP_CARD` says it in `targetDead` (`CON-21`)
- [x] Backend: a card can have several attacks per turn (`BOARD-9`), and `CardDto` carries `attacks` and `attacksLeft`
- [x] AI: the instructions say that a card can have more than one attack per turn, and the menu offers it while it has attacks left (`UPLOAD-11`, `AI-9`, `AI-11`). They also say that equipment can kill its own card (`EQUIP-5`)
- [x] Decide with the product owner, with images, whether the number of attacks is seen on the card and where (`VIEW-14`), and how the death of a card by equipment looks (`EQUIP-5`, `VIEW-36`), before the next bullet
- [x] Frontend: show the decimals (`CARD-8`), the current health with its heart and the attacks of a card (`VIEW-73`, `VIEW-14`), a card with 0 health (`CARD-9`) and the death of a card by equipment (`VIEW-36`), and the text of the help (`UI-35`)

## Phase 17.2 — Uploaded decks: server

- [ ] Read and check a `.deck` (`FORMAT-1` to `FORMAT-9`), with every problem of `CON-40`. Tests with files made by the test: each `reason`, a zip that unpacks to more than it declares, a name that tries to leave the folder, a repeated key and too much nesting
- [ ] Keep the decks and their files until the restart, with the storage limit and the secret code (`UPLOAD-5` to `UPLOAD-8`)
- [ ] The endpoints of the deck of a party (`CON-35`) and `PartyDto.deck`, with their checks (`UPLOAD-1` to `UPLOAD-4`, `UPLOAD-7`)
- [ ] Play a game with the deck of its party: only the cards that can be dealt (`UPLOAD-9`), the deal without equipment (`DECK-6`), the texts of `CON-41` and the finding of a card of an action in that deck
- [ ] The manifest and the images of a game with an uploaded deck, only for its players (`CON-39`)

## Phase 17.3 — Uploaded decks: screens

- [ ] Decide with the product owner, with images, the look of the progress of an upload and of the dialog with the problems of a deck (`VIEW-71`), before the next bullets
- [ ] The selector, the upload with its progress and its cancel, and the name of the deck for every member (`UI-38`)
- [ ] Remember the uploaded decks in the browser, and forget the ones the server no longer has (`UPLOAD-5`, `UPLOAD-7`)
- [ ] The dialog with the problems of a rejected deck, with the text of each key of `CON-36` and `CON-40`
- [ ] Show the cards of an uploaded deck with their own texts and images (`CON-39`, `CON-41`)
- [ ] The person plays a whole game with a deck made with the card generator, and what comes out is recorded in "Pending tasks"

## Phase 18 — Skins

**[Post-MVP]** Skins of the HUD and of the battlefield (`FX-10` to `FX-21`). It needs Phase 11.1 (the minimum contrasts and text size of `FX-20`), Phase 11.5 (the default look, which is the default skin of `FX-19`) and the settings screen (`UI-13`, `UI-27`).

- [ ] Make `HudSkin` hold the value of every piece in the skin itself, with the optional code that draws a piece (`FX-18`), and let a skin define only part of them, taking the rest from the default skin (`FX-11`). Today it only has data and cannot describe the cut corners or the double border of `docs/skins/huds/fantasy/`
- [ ] Take the colors of the battlefield out of `PaletteColor` and into `BattlefieldSkin` (`FX-19`): today a new battlefield means editing `Palette.ts`, and `BattlefieldSkin` has only three colors, while the proposals of `docs/skins/battlefields/` are scenes. Decide with the product owner which parts of a battlefield a skin defines, and write it in `FX-10`
- [ ] Add a catalog for each element and choose the skin from it (`FX-11`, `FX-12`), instead of the default skins that `HudSystem` and `ScenerySystem` hold (Phase 11.9). The choice is read from the settings of the player (`UI-27`). A skin that cannot be used shows the default look (`FX-21`)
- [ ] Load the resources of a skin, such as images and fonts, when it is chosen. A new font file is a new asset: ask before adding it
- [ ] Check in a test, for every skin of the catalog, the minimum contrasts and text size of `FX-20`, so a skin that does not keep them cannot be added. The marks of the board follow the skin of the HUD and are drawn over the battlefield, so they are checked for every pair of a skin of the HUD and a skin of the battlefield
- [ ] Write in `.claude/skills/frontend-conventions/SKILL.md` how to add a skin (`FX-19`), with one skin of the repository as the example
- [ ] Port the skins of `docs/skins/`, one skin per commit, with a reference image of each. Which ones are ported first is decided with the product owner

## MVP pre-delivery

Everything in this section is done before the MVP ends, decided by the product owner on 2026-12-12. It holds what came out of the games played against the AI on that day.

### Display settings

Asked by the product owner on 2026-12-12 from what a tester asked after playing. Each of these three items is an option of the tab "Gráficos" of the settings screen (`UI-33`): "No" or "Sí", "No" the first time, which is the look the tester asked for, with the storage of `UI-27` and applied at once like the other options of the tab. The product owner chose to go straight to the code: the rules named in each item are updated in the same commit as the code that changes them.

- [ ] "Mostrar la vida máxima en las cartas": with "No", a card of the board shows only its current health ("85" instead of "85/100"); with "Sí", its current and maximum health, as today. Update `UI-33`
- [ ] "Girar las cartas rivales con su zona": with "No", the cards of the zones of the other players are drawn upright for the local player, so they are read facing them and not upside down or sideways, while their zones and slots keep turning towards their sides; with "Sí", the cards turn with their slots, as `VIEW-1` says today. Update `VIEW-1` and `UI-33`
- [ ] "Mostrar el icono en las casillas vacías": with "No", an empty slot of the board has no icon (today, the axe); with "Sí", it shows it, as today. Update `UI-33` and the rule of the look of a slot, if one is written by then

### Fixes

- [ ] Stop the reconnection loop of a socket whose user the server does not know (`UI-9`, `USER-8`). Seen by the product owner on 2026-12-12: the server logged `Connection <id> rejected: it has no registered user` (`ConnectionUsecase.connect`) for a new socket every 54 ms, without end. Likely cause: the server rejects the socket with `CommunicationClient.disconnect`, the client gets the reason `io server disconnect` and `createOnDisconnect` of `frontend/src/api/SocketReconnectHandler.ts` calls `socket.connect()` at once, skipping the delay of `SocketFactory.ts` (1 to 5 seconds), and the check of the session of `USER-8` never runs because it only follows a `connect_error`. Before any code, the product owner chooses between checking the session of `USER-8` after a disconnect by the server and waiting the delay of the reconnection, and the choice is written in `UI-9` or `USER-8`
- [ ] Keep the strip of the hand at rest on the screen after a card leaves the hand (`VIEW-16`, rest: 25% of its height on the screen). Seen by the agent on 2026-12-12 in three games against the AI, with the window at 1920 by 897: the top of the cards showed at the bottom edge until a card was played, and then no part of the rest of the hand showed, with one card left and also with three, in the turns of both players. The product owner saw the card rise when the real pointer went over the zone of the hand (`VIEW-66`); the agent, with synthetic pointer events, could not drag the cards it no longer saw. Reloading the page drew the hand again until the next card was played (video `recordings/partida-20261212-1310.mp4`, from round 2). Where to look: the hidden offset that `HandLayoutHelper.calculateHiddenOffset` gives to `HandView` after `removeCard` and `updateCards` (`frontend/src/game/hand/`)
- [ ] Add the art of the equipment cards 0, 1 and 2 in `backend/src/main/resources/static/resources/cards/equipment/`. The manifest lists `equipment.<code>` (`CON-30`), but the folder does not exist, so every equipment card that enters the game logs a 404 in the console of the browser and shows `card.unknown`, as `UI-21` says for a failed download. Seen by the agent on 2026-12-12 in two games against the AI (`/resources/cards/equipment/0.png`, `1.png` and `2.png`). Commit `61766b2c` only added provisional art for the leaders and the warriors; which images are used is decided by the product owner
- [ ] Review the mark of the player who plays next (`VIEW-51`): it is not intuitive. The "▶ " and the gold text go on the player who plays next, while the labels of the rest of the players, the one with the turn included, stay white, so at first sight it reads as the mark of the player with the turn. Seen on 2026-12-12 in games against the AI: with "Tu turno" in the HUD, the mark was on "IA 1", and during the turn of the AI it was on "Tú". Reported by the product owner on 2026-12-12. The product owner decides the new mark and it is written in `VIEW-51` before any code
- [ ] Stop the error `TypeError: Cannot read properties of null (reading 'drawImage')` that the console logged when the result of a game appeared (`VIEW-23`), seen by the agent on 2026-12-12 in a game against the AI. The stack points to `frontend/src/core/HudSystem.ts:91` (the `setBackgroundColor` of a HUD button that `followPointer` paints) called from the `onUpdate` of the tween of `HudSystem.ts:315`. Likely cause: the tween of the pointer keeps painting a button that was already destroyed, whose text has no canvas any more, because nothing kills the tween when the button is destroyed (`docs/constitution.md`, section 7)
- [ ] Make the AI stop answering with a useless move or a pass when it means an attack that is not in the menu (`AI-8`, `AI-9`, `AI-11`). Seen on 2026-12-12 in a game against the AI (log of the product owner, 11:47:19 to 11:47:34): the model reasoned four times that it would attack with a warrior it had just placed, which cannot attack that turn (`BOARD-8`), and since the menu did not offer that attack, its answer was a move of that warrior, back and forth between two slots, until it passed the turn. At the end of round 4 it reasoned an attack with another warrior just placed and answered `PASS_TURN`. Likely cause: the state does not say which cards can still attack (`attackAvailable` is left out of `AI-8` because the menu says it), and the instructions do not say that an attack that is not in the menu cannot be made. Equipping after attacking, seen in the same game, is accepted by the product owner as a limit of the model. Moved from Phase 14.2 by the product owner on 2026-12-12. The same change of the instructions adds the rules that `AI-11` lists and the first text leaves out: the target does not hit back (`COMBAT-1`), a protected card can still attack (`PROT-3`), the leader, the protected cards and the cards in cooldown can be equipped (`EQUIP-3`), a card can hold several pieces of equipment that add up (`EQUIP-4`), and the limits of the values of equipment (`EQUIP-5`). Added by the product owner on 2026-12-12 from the review of Phase 14.2
- [ ] Write the log of the backend to a file in `backend/logs/`, with the same lines as the console, so the agent reads it there and the person does not have to paste it. The folder is already ignored by git (`*.log` in `.gitignore`). The name of the file and its rotation are decided by the product owner before any code. Asked by the product owner on 2026-12-12
- [ ] Give the first turn to the first living player when the starting player was eliminated during the load (`LOAD-3`, `TURN-1`): `ClassicGameFlow.onStartGame` starts the turn of the first seat without checking that its player is alive, so the turn goes to a player who is no longer there and nobody can act. Found on 2026-12-25 in Phase 15 with a temporary test: three players, the first one is deleted while the other two have confirmed, and `getPlayerWithTurn` is the deleted one. Moved here by the product owner on 2026-12-25

## Pending tasks

Not tied to a phase.

- [ ] **Urgent.** Read the code and find out exactly what `frontend/src/scenes/GameLoad.ts` is for (`UI-17`, `VIEW-29`). It is a Phaser scene with a status text and a retry button (`ui.game_load.retry`), while `docs/roadmap/roadmap.md` says the loading screen is a Vue panel. Nothing says that the loading must be in Vue: the loader of Phaser only works inside a scene, so a loading scene is expected, and the retry button probably covers a failed load of the resources. The reasonable split would be that Phaser loads and Vue shows the screen, but that is only confirmed by reading the code. Answer in the roadmap, with the file and line of each piece: what `GameLoad.ts` loads and what its retry retries, which part of the loading screen is drawn by Phaser and which by Vue, and whether anything is dead code or duplicated. Then fix the documents (`docs/roadmap/roadmap.md`, `.claude/skills/frontend-conventions/SKILL.md`) if they are out of date. This task only finds out: it does not move anything
- [ ] Add the option "Atenuar el resto al atacar" to the settings screen, off by default, and dim the cards that are not the attacker nor a valid target while a card is selected (`VIEW-4`, `UI-33`). Show the product owner the 40% opacity before closing it
- [ ] Fix the order of the state sent when a socket is bound (`CON-23`): with Engine.IO v4, `netty-socketio` 2.0.12 runs the connect listeners on the handshake, so `ConnectionUsecase` sends the state before the namespace connect ack. The client works around it by starting the sync on `connecting`/`reconnecting` (`SessionSystem`), which blanks the screen for the whole reconnection, behind the notice of `UI-9`. The library has no hook after the ack; the options are a client request for the state (a new event, changing `CON-23`) or a delayed send
- [ ] Ignore the events of a game the user no longer has, remembering the code of the last one, and discard a `GAME_SYNC` or `GAME_LOADING` of the followed game whose `sequence` is lower than that of the last event applied (`CON-12`, `SPEC-3`): `GameEventFilter` applies every snapshot, going back to its `sequence`, and the event with `sequence` 1 of any game it does not follow, so one in flight when a spectator leaves, or when a socket is bound after the game ended (`CON-23`), would rebuild the game state while the user is in the main menu or the party, and a late one of the previous game would replace the state of the new one. The server stops sending them, so it only happens in a race
- [ ] Give `SettingsSystem` and `SessionSystem` a subscription of their own (a function that receives a listener and returns the one that removes it), so `frontend/src/scenes/Game.ts` stops importing `watch` from `vue` to follow the camera of the board and Phaser does not depend on Vue. Low priority: do it when that part is touched. Recorded by the product owner on 2026-11-29
- [ ] Remove `EventPublisher.publish(EventCode)` and its two implementations: nothing calls it (`Game` always sends details), and it builds `new EventDetails(null)`, whose `getGameCode()` would fail with a null game
- [ ] Make the HUD follow the snapshot of the board it is showing, not the live state (`UI-3`): `GameHudView` reads `StoreSystem` on every frame, so the round, the turn and the spectator buttons can run ahead of the animations of the board (`CON-12`)
- [ ] Define how production serves the frontend and the backend under one origin, routing `/resources` like the REST paths (`CON-29`): `config.prod.mjs` has no proxy and the relative URLs depend on it
- [ ] Read the Socket.IO port from `crm.communication.socket-io.port`, 9092 by default, instead of hardcoding it in `SocketIOConfiguration` (`CON-1`)
- [ ] Replace any use of `exception.game.not_in_progress` with `exception.player-action.game_not_in_progress`, the only key of `TURN-7` in the contract. `PassTurnAction` returned the old one on 2026-11-05; the code was not checked when the key was removed from the contract
- [ ] Make `damage`, `armor`, `health` and `maxHealth` of a combatant required in the frontend type `CardDto` (`CON-33`). The server sends them also with a value of 0, and the frontend keeps that 0 since Phase 17.1, but they are still optional in the type, which every kind of card shares
- [ ] Reject `GET /game/{gameCode}/resources` with `exception.access_denied.wrong_game` for a spectator who left the game (`CON-28`, `SPEC-3`): `LoadUsecase.getManifest` only checks that the user is a player of it, and `Player.hasLeft` is ignored
- [ ] Find the frontend test that failed once in a full run (1 of 454, `npx vitest run`) and passed in the next runs, so it may be flaky. Its name was not recorded
- [ ] Make a card of a zone on the left or right side shake from top to bottom on the screen, along its zone, instead of from left to right: seen on 2026-11-14 by the product owner in the recording of the death of a leader in the left zone of a game of three. It contradicts `VIEW-5`, which says that the target moves horizontally on the screen: change `VIEW-5` first, with the direction for each side (`VIEW-1`, `VIEW-13`)
- [ ] Hide the health bar of a leader (`VIEW-50`) and the background and the shadow of the side panel of a card (`VIEW-14`) during the result (`VIEW-23`): after Phase 11.9 they are still drawn by `game/zone/ZoneLabelsView.ts` and `game/cards/tooltip/GlobalCardTooltipView.ts`, outside `HudSystem`, so `HudSystem.hide()` does not reach them and they are seen under the veil. Do it when the piece of `FX-17` that draws them is decided (the `[OPEN]` of "Creating" in `.claude/skills/frontend-conventions/SKILL.md`, section 11). Decided by the product owner on 2026-11-23
- [ ] Review the performance of the game: frame rate and frame time of the board with 10 players, with the animations of Phase 11.4 running, and the cost of the full-screen effects. Measure first and record what is found; the browser tests take screenshots of the whole page on every poll, which is also slow
- [ ] Take off the listener of `prerender` that `frontend/src/game/cards/tooltip/GlobalCardTooltipView.ts` adds with an anonymous function, which is never removed when the scene shuts down (`docs/constitution.md`, section 7). Found by the review of Phase 11.9, in code that the phase did not write
- [ ] Put the rule that each test checks in a comment above it (`// FX-17`, `// VIEW-28`) in `frontend/test/core/HudSystem.test.ts` and `frontend/test/core/SkinnedPart.test.ts`, as `.claude/skills/frontend-conventions/frontend-tests.md` asks. Found by the review of Phase 11.9
- [ ] Make `HudSystem.getCardSidePanel` forget its three texts when any of them is destroyed, not only `name` (`frontend/src/core/HudSystem.ts`), and cut the lines over 130 characters of `HudSystem.ts`, `SkinnedPart.ts`, `GameResultView.ts` and `ScenerySystem.ts`. Found by the review of Phase 11.9
- [ ] Give a constant to the literals of `frontend/src/game/cards/tooltip/GlobalCardTooltipView.ts` (the spacings of `createEquipmentText` and the alpha of the shadow), as `PADDING` and `ATTACK_LINE_GAP` already are. Found by the review of Phase 11.9, in code the phase touched only in part
- [ ] Stop a failure to send `party:info` to one user from reaching the rest: `CommunicationClient.sendPartyInfo(User, Party)` has no `try`, unlike the sending of the events, so an exception would leave the other members of the party without it and reach the code that sends it (`PartyEventService`, `UserService.delete`). Found on 2026-12-25 in the review of Phase 15; no case has been seen
- [ ] Keep a user from being stored again when they are deleted while a socket of theirs opens or closes: `ConnectionService` checks that the user exists, gets them and stores them in three steps, so `DisconnectedUserCleaner` can delete them in between, and then the connection fails or the deleted user is stored again. Older than Phase 15, found in its review on 2026-12-25; no case has been seen
- [ ] Decide what the client does with a game event without `sequence`: `GameEventFilter` applies it and `EventDto` allows it, but `CON-9` gives a `sequence` to every event. Older than Phase 15, found in its review on 2026-12-25

## Post-MVP

Out of the MVP (`SCOPE-4`). When an item starts being worked out it becomes an idea of `docs/ideas/` (`/add-idea`), and its bullet leaves this list.

- Spells (including exposing `UseCardAction` and `UseSpellAction` in the API), autotrigger (`R`) spells and complex equipment effects
- Teams: a team model in the backend (from the game configuration and from spells) and its exposure to the frontend (for example a `team` in each `ZoneDto`), and in the interface: display, team victory and dead teammates
- Vote to kick a player in the middle of a game (the MVP has no turn time limit, so a disconnected player blocks the game until their user is deleted, and one who stays connected without acting blocks it until a session of the game expires, `TURN-4`, `USER-7`)
- The rest of the uploaded decks (`docs/specs/uploaded-decks.md`), in this order: abilities, spells, sounds, special borders (`FORMAT-11`) and the encryption of the file (`FORMAT-10`). Phases 17.1 to 17.3 deal only the cards without ability (`UPLOAD-9`)
- Leaders do not repeat when the deck has enough for every player
- Names and descriptions for the leaders (`CARD-5`)
- Balance of the base content: higher rarities do not stand out (Alien, Epic, has 5 damage and 15 health, worse than Perro, Uncommon, with 10 and 10; Policía reaches 20 damage with Pistolón), and Argoth and Odin are not dealt, because the schedule has no slots for their rarities
- Equipment on enemy cards
- Losing equipment (`EQUIP-7`), and equipment that disappears when its card permanently changes owner (`EQUIP-8`)
- Excess damage carried over to health from 100 physical damage (`COMBAT-10`), once its meaning is resolved
- Rival hands shown as backs, one for each type and warrior rarity, through `PlayerDto.handBacks` and their keys in `fixed`, with the back a rival receives animated (`CON-13`, `VIEW-3`, `VIEW-8`)
- Spectators from outside the game
- English translation
- Discussion: defensive programming between actions and the domain. Some rules are validated twice (for example `MoveAction.checkContext` and `Zone.putCombatant`); decide where each rule lives
- Discussion, to raise the grade: whether to replace the inheritance of `Player` with composition, and how. Today `Player` is abstract and its only production subclass is `UserPlayer`, which keeps the `User` only to answer `isAi()` and `isPlayingOn(UserPlatform.WEB)`; `is(UserCode)`, `is(User)` and `toUser()` have no callers, and `DummyPlayer` only exists for the tests. `GameService.loadGameForUsers` and `CommunicationClient.canSendTo` still ask `instanceof UserPlayer`. The proposal found on 2026-12-07: a concrete `Player` created with `Player.person(code, name)` or `Player.ai(code, name)`, a `User.toPlayer()`, and `UserPlayer` and `DummyPlayer` removed. `canSendTo` would then send to every player that is not an AI, which is the same as playing from `WEB` only while `UserPlatform` has no other values than `WEB` and `AI`
- Infinite stats and true damage
- Excess damage of Legendary cards carried over to health (`COMBAT-5`), once Legendary cards are dealt
- Combat log and dynamic localization
- Premium animations (particles, special effects)
- Effects that grow with the rarity of a card, like the audio variants: a glowing card border, and a screen that dims with a heartbeat when it attacks. `CalmTargetingOverlay` and `CardActionPerspective` are kept for this and are not used by the click attack of Phase 4 (`FX-*` in `docs/specs/visual-effects.md`)
- Cursor animations
- The two effect layers of the battlefield (`FX-23`), created by `ScenerySystem` with the first effect of the battlefield (`.claude/skills/frontend-conventions/SKILL.md`, section 11). Moved out of Phase 11.9 by the product owner on 2026-11-22
- Centralized audio and sounds for placement, attack, death, turn and round changes, victory and defeat, and a click refused while attacking (`VIEW-9`), with more variants for rarer cards once `VIEW-22` is resolved (`VIEW-21`)
- Advanced trolling cards, green/red indicators, center-table behavior
- Skins of the HUD and of the battlefield, each one chosen on its own by each player, and turning the effects off by group (`FX-10` to `FX-21`, Phase 18). The HUD skins are built from base pieces (`FX-17`). Their last parts, after the turn panel, the buttons and the dialog: the notices, the result, the rejection message and the label of a spectator; the side panel of a card; the names of the zones, the health bars and the marks of the board; and the loading screen if Phaser draws it. Nothing drawn by Vue has a skin (`FX-10`)
- Settings screen, with the graphics quality and reduced motion options (`UI-27` to `UI-29`), audio settings, a color-blind palette chosen in the settings, responsive and touch layouts. The accessibility of the MVP is Phase 11.1

