# ROADMAP-TEST

The equivalent of `docs/roadmap/roadmap.md` for tests: everything that has to be tested and is not written with the code of a phase. One phase per session, with the `Started at` and `Finished at` of `docs/roadmap/roadmap.md`. Mark bullets `- [x]` in the same commit as the tests that complete them.

Unit and per-feature tests do not go here: they are written in the same commit as their code (`CLAUDE.md`, Workflow). What goes here is cross-cutting tests, visual regression and what has only been checked by hand.

The number of a test phase is that of the phase of `docs/roadmap/roadmap.md` it belongs to. T2.6 to T6 and T13 are part of the MVP (`docs/roadmap/roadmap.md`, Phase 13). T2.6 to T5.5 are done after T6 and before Phase 7 of `docs/roadmap/roadmap.md`.

## How the view is tested

The main goal is that, when something changes, the table, the board, the hand and the tooltip keep looking more or less the same and keep working.

- The screenshots start from a prepared game, with a local double of the backend and test textures of their own, so that the art of the cards and the random deal do not change them. A real service is never used.
- The comparison allows a margin of pixel differences. WebGL varies between machines, so the reference images are always generated in the same environment.
- A phase that changes the view on purpose has a person look at its new reference images in that same phase.
- The tests run with Playwright against the real application, with doubles of REST and the socket at the network boundary (decided with the user). Nothing that exists only for the tests goes in `src/`.
- The browser tests render with the GPU of the developer's machine, and each developer generates their own reference images with `npm run test:e2e:update` before the first run: they are not in the repository, because the pixels of a GPU depend on the card and its driver. CI/CD does not run the browser tests. Decided by the product owner on 2026-11-21, when the suite took about 20 minutes with SwiftShader: with the GPU a frame of the board takes about a sixth of the time. Going back to a shared environment, such as Docker, means rendering with SwiftShader again (`playwright.config.ts`) and generating the images there, without touching any test. That is why the render settings live only in `playwright.config.ts`, no test depends on the operating system, the images are stored in a folder per platform, and the version of Playwright is exact so that it can match the tag of its official image.
- Each area of the screen has its own limit of different pixels, measured from the real noise of several runs: 1% of the whole screen is more than the size of a card of the board, which could disappear unnoticed.

## T1 to T2.5

Phases 1, 2 and 2.5 of `docs/roadmap/roadmap.md` have no test phase: their tests were written with their code, and what was left to check of them is in T13 or in "Pending checks".

## T2.6 — Game resource loading

Started at: `25b5c36` · Finished at: `4ab48d3`

Needs the tooling of T6.

- [x] The loading screen shows the progress of the downloads and then the wait for the other players, and `/ready` is only sent after the downloads (`UI-22`, `LOAD-2`)
- [x] A failed download shows the failure and does not send `/ready`, and retrying requests only what failed and reaches the wait (`UI-12`)

## T3 — Authoritative game state and hand

Started at: `4ab48d3` · Finished at: `e6be12f`

Needs the tooling of T6.

- [x] Reloading the page in the middle of a game shows the board again from `GAME_SYNC`, downloading the `fixed` resources without sending `/ready` (`CON-23`, `LOAD-6`)
- [x] Reloading the page in the middle of the load goes back to the loading screen from `GAME_LOADING` and still confirms `/ready` (`CON-23`, `LOAD-2`)

## T4 — Core gameplay

Started at: `e6be12f` · Finished at: `4fe6e29`

Needs the tooling of T6.

- [x] Dragging a warrior onto an occupied slot of its zone shows both cards swapped while the server answers, and both go back to their slots with the message when it rejects the move (`BOARD-7`, `UI-6`)
- [x] While an attack is being aimed the attacker is lifted, and Escape or a click outside the cards cancels the selection (`VIEW-4`)
- [x] Reference image approved by a person while an attack is being aimed: the attacker marked in red, the cards it can attack in green, and a card with its attack used or a protected card not marked (`UI-5`). The marks disappear when the attack is made or cancelled

## T5 — Elimination and game end

Started at: `4fe6e29` · Finished at: `894fd92`

- [x] Backend integration test of three players with a fixed clock: when the cleanup run deletes the player with the turn, the player is eliminated, the turn passes and the party drops them when it unlocks (`ABSENT-3`). Each step has its unit test, but not the chain

## T5.5 — Combat feedback

Started at: `894fd92` · Finished at: `f10329f`

Needs the tooling of T6.

- [x] When the attack that kills the last rival leader and the end of the game arrive one right after the other, the result appears only after the last animation (`UI-4`, `WIN-4`)


## T6 — Visual regression and smoke test

Started at: `e92fea0` · Finished at: `25b5c36`

Done before Phase 7 of `docs/roadmap/roadmap.md`, so that the next phases have a safety net.

**Tooling:**
- [x] Update `docs/guides/frontend-tests.md` and `docs/guides/frontend-codestyle.md`, which forbid a real `Phaser.Game` and testing the appearance, and allow in `CLAUDE.md` that `npm run test:e2e` starts Vite
- [x] Add `@playwright/test` with an exact version, its configuration and the `test:e2e` and `test:e2e:update` scripts, and check that Phaser starts with WebGL in a headless browser
- [x] Local double of the backend, prepared game state and test textures, failing on any request it does not expect

**Visual regression:**
- [x] Reference images approved by a person of the table, the board, the hand and the tooltip, with cards in the rival hands (`HAND-3`). `HAND-3` no longer shows them: the images that show the `Mano:` label of the rival zones are regenerated in Phase 10 of `docs/roadmap/roadmap.md`
- [x] The board, the slots and the lifted cards of an attack keep their shape at zooms from 0.5 to 1.1 (`docs/guides/phaser4-troubleshooting.md`)
- [x] Cover the sharpness of the cards and texts, so that it can leave "Pending checks"

**Smoke test:**
- [x] Phaser starts with WebGL and reaches the main menu with no console errors other than the expected 400 of `/user` without a session
- [x] Hovering a card of the hand expands the hand and shows the side panel, and leaving the card closes the panel (`VIEW-14`, `VIEW-16`)
- [x] Dragging a warrior from the hand to a valid slot sends `PUT_ACTION` with the row of that slot (`CON-14`) and the board shows it, with `dragenter` and `drop` reaching the slot under the pointer
- [x] Clicking an own card and moving over a valid target lifts the target with the green frame and shows it in the side panel (`VIEW-4`, `UI-5`)
- [x] Clicking the target attacks: its health goes down, and an attacker cannot attack again in the turn (`BOARD-9`)
- [x] In a game of three players, hover, drag and drop and targets work on the rotated side zones (`VIEW-2`). A card can only be dropped on the zone of its owner, which is never rotated, so the drop on a rotated zone is checked to send no action

## T13 — Remaining checks

Started at: `dcbc7e8` · Finished at: `ecf60b6`
Review 1: changes requested at `04a58d49`
Review 2: approved with observations at `ecf60b6`. The product owner accepted the three observations of the auditors on 2026-12-02: waits of a fixed time to check that nothing was sent, frames sampled against the real clock, and a click inside a poll

Automated tests for the checks that were done by hand in a real browser, with two clients against a local backend, to validate the migration of Phase 6, so that they no longer have to be checked by hand.

**Startup:**
- [x] No file uses `Phaser` as a value without importing it (`docs/guides/phaser4-troubleshooting.md`). It was checked once with a script over the TypeScript AST, because `tsc` does not catch it. `frontend/test/PhaserImports.test.ts` now parses every file of `src/` and fails when one uses it as a value without the import

**Party and game start:**
- [x] A party is created, a second client joins with its code, and the start button is only enabled from 2 members (`UI-18`, `UI-20`). Covered by `main-menu.spec.ts`, `party-list.spec.ts` and `party.spec.ts`; the second client is the server, which sends the updated party to the one under test
- [x] Starting the game downloads the resources, confirms `/ready` and reaches the board (`LOAD-2`). `loading.spec.ts` covers the client under test; the other client is the server

**Board:**
- [x] The local zone is at the bottom and the rival at the top, each with its leader placed (`VIEW-1`). Covered by the reference images of `layouts.spec.ts` and `leaderIntro.spec.ts`, and by `smoke.spec.ts`, which attacks from the card at the bottom to the one at the top
- [x] A card whose image does not exist keeps `card.unknown` and does not interrupt the game (`UI-21`). `loading.spec.ts` fails the download of the art of a rival and attacks it. It does not look at the image: the double serves the same file for `card.unknown` and for the art

**Hand and placement:**
- [x] A warrior dropped on a slot whose row towards the leader is not full is not placed and stays in the hand (`BOARD-5`, `UI-25`). `placement.spec.ts`
- [x] Dragging a warrior between slots of its zone moves it (`BOARD-7`). `placement.spec.ts` for the move to a free slot, `gameplay.spec.ts` for the swap
- [x] Dropping an equipment on a warrior of the board removes it from the hand and adds its values to the card. `placement.spec.ts`

**Combat:**
- [x] During an attack the attacker pulses, the floating damage text rises and fades, and the HUD buttons are dimmed and gameplay disabled until the animations end (`VIEW-5`, `VIEW-6`, `UI-4`). `combat.spec.ts` checks that the areas of the attacker, the target and the end turn button change while the effects play and that a click is refused and then accepted. It does not isolate the floating text from the shake of the target: its look stays in "Pending checks"
- [x] A leader cannot be attacked while its zone has a warrior, and can be once there is none (`PROT-6`). `combat.spec.ts`
- [x] A warrior that dies, also with equipment, disappears from the board drawn afterwards (`COMBAT-7`, `EQUIP-8`, `VIEW-7`, `VIEW-18`). `combat.spec.ts` compares the slot after the death with the same slot of a board where the card was never there
- [x] A dead leader shrinks and fades out with its own animation (`VIEW-7`). `combat.spec.ts` checks that its area changes over several frames; the veil of the elimination changes it too, so how it shrinks and fades stays in "Pending checks"

**Turns and rejections:**
- [x] The HUD shows the round and whose turn it is, ending the turn passes it, and the round advances after the last player (`UI-3`). `turns.spec.ts`
- [x] The player without the turn cannot act (`UI-4`). `turns.spec.ts`
- [x] An action the client allows and the double rejects with a 400 and `exception.player-action.allowed_only_on_turn` shows "No es tu turno" and puts the card back in the hand (`UI-6`). The client blocks an action out of turn first (`UI-4`), so only the double can produce the rejection. `turns.spec.ts`. It found that the card did not come back to the hand: the slot had left it at the size of the slot (a third of the hand's), almost off the screen. Fixed in `CardController.returnCardToHand`, with a unit test of each part. `placement.spec.ts` checks that an equipment rejected by the server comes back too, which needed no fix

**Camera:**
- [x] The wheel changes the zoom, and dragging with the right button pans by the distance moved divided by the zoom. `camera.spec.ts`: the board moves as far on the screen as the pointer, at the initial zoom and zoomed out
- [x] The hand stays pinned to the same place of the screen at zooms from 0.5 to 1.1 and after panning. `camera.spec.ts` zooms out two steps (0.8) and in two steps, and pans; the images of `visual.spec.ts` cover 0.5

**End of the game:**
- [x] Surrendering asks for confirmation and "Sí" ends the game (`UI-15`, `ELIM-2`). `game-end.spec.ts`: "Sí" sends `SURRENDER_ACTION`, and the end of the game is what the server sends next, which the bullets below cover
- [x] The result covers the board with "Victoria" or "Derrota", the winner and the countdown, and gameplay stays disabled (`WIN-4`). `game-end.spec.ts` compares the title and the winner and clicks the end turn button and Space under it. The countdown changes every second, so no image holds it
- [x] Killing the last rival leader ends the game, and both clients go back to the party when the `party:info` that unlocks it arrives (`WIN-4`, `WIN-5`). `game-end.spec.ts` for the client under test; the other client is the server
- [x] A second game can be started from the same party, with the game scene starting again and no console errors from the first game (`UI-17`). `game-end.spec.ts` listens to the uncaught errors of the page (`pageerror`), not to the messages of the console

**Visual regression:**
- [x] Reference images of the lifted cards of the attack, the confirmation dialog and the result, generated. The images of the attack are those of `visual.spec.ts`, and `game-end.spec.ts` adds `surrender-dialog`, `result-victory` and `result-defeat`. The agent generated them: the approval by a person is a bullet of "Pending checks"

**Reconnection and spectators:**
- [x] A reload or a lost connection with several cards in the hand, among them copies of the same card, restores the hand from `GAME_SYNC` without duplicating or losing cards (`CON-11`, `CON-13`, `HAND-4`). `reload.spec.ts` compares the expanded hand before and after, with two copies of a warrior and an equipment
- [x] An eliminated player has an empty hand, sends no action when dragging or clicking a card, and only has the leave button (`ELIM-3`, `SPEC-1`, `UI-8`). `game-end.spec.ts`: the hand does not expand and the end turn and surrender buttons send nothing; the leave button is the one of the existing test of the spectator. The cards of the zone are gone with the elimination, so there is none to drag or click

## Pending checks

Not a phase. What could not be verified from the agent environment, for a person to check, and why it has no test.

- [x] A person judges the sharpness of the cards and texts on Phaser 4 in a real browser, at several zoom levels (`docs/guides/phaser4-troubleshooting.md`), and compares the start of a game with Phaser 3, where the HUD and the card panel are cut off at the initial zoom of 1.1. It needs a person's eye, and the comparison needs the old version. Covered by the reference images of T6, approved by a person
- [ ] A person measures the size on screen of the damage, armor and health of the cards of the board at exactly zoom 1, with 2, 4, 6 and 10 players (Phase 11.3 of `docs/roadmap/roadmap.md`). The first measurement was read by eye on the reference images at their initial zoom (1.1, 0.85 or 0.65 by player count) and converted, because no test can read the font size of a canvas text and the game is not exposed to tests
- [ ] A person checks in a real browser, with a real GPU, that the game keeps a steady frame rate with the canvas at twice the pixels of the window (`RENDER_SCALE`, Phase 11.3), above all with 10 players. The agent environment only has a software renderer, where the browser tests got slower, so the cost could not be measured
- [ ] A person reads the display scale of Windows (Settings, System, Display, Scale) on the screen where the product owner judged the sharpness of the cards (`docs/guides/phaser4-troubleshooting.md`, Phase 11.3). Before `RENDER_SCALE` the canvas had one pixel for each pixel of the window, so with a scale above 100% the browser enlarged it and blurred it, and that could explain part of the improvement seen. The agent environment cannot see that screen
- [ ] A person starts the backend and checks that the Socket.IO server listens on port 9092. No test: the rules of `CLAUDE.md` do not allow a real port, and `SocketIOConfigurationTest` covers the start and stop of the server
- [ ] A person tests a real browser connection with the session cookie. No test: the doubles of T6 replace the server that sets the cookie, and `SocketFactory.test.ts` already covers `withCredentials`
- [ ] A person looks at the buttons of the HUD in a real browser (`VIEW-43`): the end turn button blue at the bottom right, the surrender button turning red under the pointer at the bottom left, and the pulse of the end turn button (`VIEW-38`) at 1600 ms. No test sees the pointer over the surrender button: the unit tests check its colors and the browser tests run with reduced motion, except the pixel test of the pulse
- [ ] A person checks against a running server that the row of an action reaches the slot that was clicked (`CON-14`). No test: T6 checks the row that is sent, and what is left needs a real backend
- [ ] A person checks that `/resources` arrives through the Vite proxy (`CON-29`). No test: the doubles of T6 answer before the proxy
- [x] A person checks with a real mouse that the hand folds when the pointer leaves it, also through the bottom edge of the window, and opens again when the pointer comes back slowly over the card it left from (`VIEW-16`). Done by a person with a real mouse. It needed a fix: Phaser keeps the card the pointer left the game over as hovered, so it sent no `pointerover` when the pointer came back to it
- [ ] A person judges the look of the placement of the leaders (`VIEW-12`) in a game of 2 and of 10 players, and checks that the first cards received wait for it. Not checked: the E2E only counts that the screen changes through several frames and that the final board is right, and no test sees the first deal wait, because it needs the real timing of the animations
- [ ] A person judges whether the animations run without stutters or jumps during a full game. The look of each one has its own checks below. Not checked: the agent only has screenshots at given moments
- [ ] A person cuts the real network during a game and checks that the state comes back when it returns (`UI-9`, `CON-23`). Not checked with a real cut: the agent closed the transport of the socket, and the state came back right, with the screen blank meanwhile
- [ ] A person checks a rejection from the server during a game: the card goes back and a message explains it (`UI-6`). Not checked: the client blocks the invalid actions first (`UI-4`, `UI-5`), so in normal play none reaches the server. T13 covers the client side with the double
- [ ] A person double-clicks End Turn against the running server and checks that only one turn passes, and that the clients apply the events in publication order (`CON-12`, `CON-22`). No test: each half has its own (`CardController.test.ts`, `GameEventFilter.test.ts` and the backend concurrency tests), and joining them needs the real Socket.IO server
- [ ] A person starts the backend and plays a short game with two browsers after Phase 15: the game starts, a turn passes, an attack and a surrender are seen in both, and a reload in the middle of the game brings the state back (`CON-12`, `CON-22`, `CON-23`). No test: the rules of `CLAUDE.md` do not allow the agent to start the server, so nothing checks that Spring builds the classes moved to `usecase/communication` nor the order in which a real socket receives the events
- [ ] A person attacks in a real browser and judges the look of the combat feedback (`VIEW-5`, `VIEW-6`, `VIEW-7`): the attacker lunges at the target and comes back, the target shakes and flashes, the floating text rises with its icon, the armor and health count down, a killed card shrinks and fades out and a killed leader freezes, turns dark grey and lasts longer. No test: a screenshot in the middle of a tween depends on timing, T13 covers that the animations happen and `AnimationSystem.test.ts` their order
- [ ] A person hovers a combatant with several pieces of equipment in a real browser and judges how they slide out and back (`VIEW-65`). No test of the motion: the references of `cards.spec.ts` only show the end positions, and a screenshot in the middle of a tween depends on timing
- [ ] A person looks at the animation of the cards received in the hand (`VIEW-8`): they enter from the left edge, 150 ms apart. No test: same reason as the combat feedback, and `HandAnimator.test.ts` covers when it starts and ends
- [ ] A person renders `class_diagram-actions`, `-card`, `-dealer` and `-effect` and `activity-player_actions` and `usecases` in `docs/diagrams/` and checks that they draw. Not checked: they were rewritten against the code, and no PlantUML renderer is available in the agent environment
- [x] A person pushes a commit and checks that both jobs of `.github/workflows/maven.yml` run and pass. It needs a person: the workflow only runs on GitHub
- [ ] A person pushes a commit and checks that the backend job of `.github/workflows/maven.yml` runs `DisconnectedPlayerIntegrationTest`. Not checked: the workflow only runs on GitHub, and it now runs with `-P integration-tests`
- [ ] A person checks in a real browser that the cards show their art and their Spanish name and description, that a leader shows no description, and that equipment shows `card.unknown` (`CARD-7`, `UI-21`). Not checked: it needs a person to look at the rendered cards
- [ ] A person judges how panning with the right or middle button and zooming with the wheel feel in a real browser (`VIEW-19`). No test of the feel: `camera.spec.ts` covers that panning neither drags nor selects a card nor cancels a selection, that the wheel does nothing while dragging and that the board stays on the screen
- [ ] A person checks in a real browser that the surrender dialog, the rejection message and the result stay whole and clickable at several zoom levels (`UI-6`, `UI-15`, `WIN-4`, `VIEW-19`). Not checked: `camera.spec.ts` covers the turn text and the buttons at zoom 0.8 and 0.5, but the dialog, the message and the result need a game state the double does not reach
- [ ] A person looks at the glow of the leader of the player with the turn in a real browser (`VIEW-20`): the outlines are strokes of the slot corners, and in the references they look like a soft halo with thin lines at the corners. Not checked: it needs a person's eye, and the references were regenerated by the agent
- [ ] A person looks at the veil and the label "Eliminado" over the zone of an eliminated player on the side zones (`VIEW-11`). The E2E test only checks that the table changes, not how it looks
- [ ] A person judges in a real browser, with a real GPU, the motion that Phase 11.4 added or changed: the lift of the attacker and the target with their shadows and frames (`VIEW-4`), the elimination with its veil and notice (`VIEW-11`), the fades of the result and of the loading screen (`VIEW-23`, `VIEW-29`), the colour change of the buttons (`VIEW-28`), the opening and closing of the side panel (`VIEW-64`), the settle of a placed card and the equipment sliding out with its floating texts (`VIEW-35`, `VIEW-36`). No test: a screenshot in the middle of a tween depends on timing, and the browser tests run with reduced motion
- [ ] A person approves the reference images that Phase 11.4 regenerated: `attack-valid-target`, `attack-invalid-target`, `attack-selected`, `attack-zoom-*`, `accessible-eliminated` and `zone-labels-eliminated`. The agent generated them and looked at the first two
- [ ] A person looks at the side effect of the lift of the attacker (`VIEW-4`): its shadow stays under the card while the card is lifted, and is removed when the attack is applied, so the attacker travels without it. The specification does not say what the shadow does in the lunge
- [ ] A person eliminates a player in a real game and checks that the spectator sees the board, cannot act, and leaves with the button after confirming, and that the other clients keep playing and the leaver no longer receives events (`SPEC-3`, `UI-8`). Not checked against a real server: the E2E double has no real party, and the backend only has unit tests
- [ ] A person lets a real session expire, or deletes the user on the server, and checks that the client goes back to the main menu as a new user with the notice, both when a request is rejected and when the socket is refused (`USER-8`, `UI-10`). Not checked: the E2E double cannot refuse a connection, and `SessionSystem.test.ts` covers it with doubles
- [ ] A person cancels a load with a real server and checks that the client leaves the load with `GAME_CANCELLED`, goes to the party with the notice, and the party shows unlocked once the `party:info` arrives (`LOAD-5`). Read from `SessionSystem`, not run: it needs a real server, which since Phase 15 sends `GAME_CANCELLED` first
- [ ] A person opens two tabs with the same session, creates a party, leaves it and renames the user from one of them, and checks that the other keeps the previous state until its socket is bound again or a request is rejected (`CON-25`). Read from the services and `SessionSystem`, not run: it needs a real server and two tabs
- [ ] A person stops the backend while the page is open and checks the veil of `UI-9` and the recovery, and starts the page with the backend off and checks the notice that asks to reload (`UI-24`). Not checked with a real server: the E2E tests drop the socket of the double and abort `/user`
- [ ] Phase 11: with a real game, drop a card on an invalid slot, on a full zone, out of turn and a leader on a slot, and check that each shows its message (`UI-25`). Only the controller is covered by unit tests; it needs two players in a started game.
- [ ] Phase 11: a person looks at the panel of the connection notice (`UI-9`) and at `SessionNotice` (`UI-10`, `UI-24`, `LOAD-4`) in a real browser and judges their look. Not checked: the agent does not start the frontend, so there are no screenshots
- [ ] Phase 11: a person looks at the HUD buttons, the bordered confirmation dialog and the spectator label (`VIEW-28`) in a real browser and judges their look. Not checked: the agent does not start the frontend, so there are no screenshots
- [ ] Phase 11: a person looks at the cards of the board in perspective (`VIEW-1`) on their own computer and judges their look and the frames per second at 5 and 10 players, in a real browser with a real GPU. Not checked: the agent only has software WebGL, where the frames per second fall by 20% at 5 players and by 33% at 10, and it cannot judge the softness of the text
- [ ] Phase 11: a person watches the transition from the loading screen to the board (`VIEW-29`) in a real browser, in a normal load and after reloading the page in a game in progress (`LOAD-6`), and judges the 0.4 s fade. Not checked: the browser tests play the fade but wait for a still frame before looking, so none judges how it looks
- [ ] Phase 11: a person looks at the loading screen (`VIEW-29`) in a real browser: the panel, the bar, the status texts and the retry button, and that they stay centered when the window changes size. Not checked: the agent does not start the frontend and only saw the browser test images at 1920 by 1080
- [ ] Phase 11: a person reviews the look of every effect of the game together in a real browser, so the notices, the HUD and its dialog, the marks, the veils, the cards in perspective and the loading screen share one style, and tells what to adjust (the review of `docs/roadmap/roadmap.md`, Phase 11). It is a judgment of the whole that the agent cannot make from still images, and the reference images are regenerated after it
- [ ] A person opens the game with `extraMarks=1` (`UI-31`) and judges the second signals of the marks (`VIEW-39`) in a real browser: the diagonal lines of the own zone, the L's of a card that can attack, the crown of the leader with the turn, the solid green fill and the dashed red frame of a drag, on the side zones and with 6 and 10 players, also at low zoom, and with a color vision deficiency simulated. Not checked: the agent only saw screenshots of 2, 3 and 6 players at zoom 1, and the look needs a person's eye
- [ ] A person judges in a real browser the colors chosen by the numbers of `VIEW-40`: the own tint `#1a4f95` with its border `#061a3a` and its lines `#3d9bff`, the border `#c04545` of an eliminated zone, the 2 unit dark edge of the frames, and the panel of the round and the turn, on 2, 6 and 10 players and with a color vision deficiency simulated. Not checked: the product owner chose the direction from sketches, but these exact values came from the calculation of the minimum and were only seen in screenshots of the agent
- [x] The 23 browser tests that failed with `toHaveScreenshot` after the look of `VIEW-40` have their reference images regenerated with `npm run test:e2e:update`, by the agent, on the order of the product owner on 2026-11-19. The look itself still has its own pending check above: the images only record what the screen shows now
- [ ] A person tests the keyboard of `UI-32` in a real browser: Space ends the turn, the dialog of surrendering and of leaving starts on "No" and moves with Tab and the arrows, Enter presses the button with the focus, and the notice of `UI-9`, which has no button, takes the focus itself and keeps it while it is open. Not checked: the browser tests of `keyboard.spec.ts` and `reload.spec.ts` cover Space, the dialog and the notice of `UI-24`, but the notice of `UI-9` goes away as soon as the socket reconnects, so no test holds it open
- [ ] A person approves the reference images that Phase 11.5 regenerated, which are most of those of `layouts`, `cards`, `zoneLabels`, `gameplay`, `accessible`, `visual`, `loading`, `leaderIntro`, `camera` and `resize`: the new typeface (`VIEW-54`), the four sizes (`VIEW-55`), the orange origin of a drag, the green health bar and the gold text of the turn. The agent generated them and looked at four of them
- [ ] A person checks in a real browser, on a system that is not the one of the developer, that the texts of the cards use Consolas or, without it, the monospaced fallback, and that the first screen already shows Atkinson Hyperlegible (`loadUiFonts`, `docs/guides/phaser4-troubleshooting.md`). The agent only has Windows with Consolas
- [ ] A person judges the new look of the result (title of 40 px instead of 64) and of the side panel (name of 24 px and description of 18 px), which the agent did not see at the minimum window of Phase 11.6
- [ ] A person approves the reference images that Phase 11.6 added or regenerated: `window-minimum`, `window-minimum-10-players`, `window-minimum-hand`, `panel-left`, and those with the side panel now over the end turn button (`panel-equipment`, `tooltip`). The agent generated them and looked at the first captures
- [ ] A person looks at the side panel opening on the left side, sliding from the left, with the pointer in a real browser, and at the panel covering the HUD buttons, which the browser tests only see as a still image
- [ ] A person generates the reference images on their machine (`npm run test:e2e:update`) and looks at them, now with the top-down camera as the default (`VIEW-57`): above all `layout-tilted-2-players`, `layout-tilted-6-players`, `layout-tilted-10-players`, `camera-changed-to-tilted`, `board-zoom-0-8`, `board-zoom-0-5` and `zone-labels-eliminated`, which shows the end turn and surrender buttons enabled, because the test waits for the whole elimination (`UI-4`). The agent generated them on its machine and looked at some of them; since Phase 11.7 they are not in the repository
- [ ] A person judges the top-down camera at 1280 by 720 with 10 players (`VIEW-57`): the table keeps clear of the corners of the HUD and of the hand at rest, so it is about 12% smaller than in the prototype the product owner saw on 2026-11-21, and about 3% smaller at 1920 by 1080
- [ ] A person chooses the other camera in the settings during an attack in a real browser, and checks that the attack ends with the camera it started with and the board is drawn again with the new one after it (`VIEW-57`, scenario "Change during an animation"). No test: the browser tests end every effect at once, and the change only waits in the queue of `AnimationSystem`
- [ ] The product owner approves the title "Atenuar el resto al atacar" and its options "No" and "Sí" in the settings screen (`UI-33`, `UI-2`), and the 40% opacity of the dimmed cards (`VIEW-4`)
- [ ] The product owner approves the title "Cámara del tablero" of the group of the camera in the settings screen (`UI-33`, `UI-2`). The specification only names the options, "Cenital" and "Inclinada"
- [ ] A person opens the help panel in a real browser, at 1920 by 1080 and at 1280 by 720, in the base game and with `accessible=1`, and judges whether the samples of the legend tell the marks apart as the board does (`VIEW-58`). Not checked by a person: the references of `help.spec.ts` were generated and looked at by the agent. The two sections scroll with the wheel; their scroll with the keyboard (`UI-34`) is a pending task of `docs/roadmap/roadmap.md`
- [ ] A person looks at the reference images regenerated by the agent in Phase 11.8: the side panel of an own card that can attack has the line "Puede atacar este turno" (`VIEW-59`). Not checked by a person: the agent compared the differences of the suite before regenerating them, but the approval of a reference image is a person's
- [ ] A person opens a new session of Claude Code in the repository and checks the rules of `.claude/settings.json`: asking to edit `docs/constitution.md` asks for confirmation (`permissions.ask`), an `ssh` is blocked (`.claude/hooks/no-external.mjs`), and a change to `frontend/` without naming the skill first loads `frontend-conventions` (`.claude/hooks/conventions-loaded.mjs`). No test: the permission rules and the hooks only run inside a session, and the hooks were checked with simulated events from outside one
- [ ] A person runs `/reviewer` on the first phase closed after the hooks, and checks that the two auditors report, that the integration is run with its real output and that the report ends with its `VERDICT:` line. No test: it needs a phase with `Started at`
- [ ] Phase 11.9: a person looks at the menu button of the game screen, drawn by Phaser at the top right corner (`VIEW-60`), in a real browser at 1920 by 1080 and 1280 by 720: its place, its size, its sharpness, and that a click opens the game menu (Phase 12.2 took the help button off the screen). Not checked: the browser tests click them, but only a person's eye judges how they look next to the HUD
- [ ] Phase 12.2: a person looks at the game menu in a real browser at 1920 by 1080 and 1280 by 720 (`VIEW-60`, `UI-36`): the blink of the underline once every 1600 ms, the gold of the chosen option and its wait of 400 ms, and that it matches the main menu. Not checked: the browser tests run with every effect ended at once (`instantMotion`), so they see neither the blink nor the wait.
- [ ] Phase 11.9: a person plays a game in a real browser and judges the new draw order (`VIEW-68`): the hand under the buttons of the HUD, a dragged card over the board and the hand and under the texts of combat, the side panel over the HUD, the notices over the dialogs and the result over everything. Not checked: the unit tests pin the order of the layers and the browser tests only see the end state, not the whole picture in a live game
- [ ] Phase 11.9: a person lets a game end in a real browser and checks that the HUD is gone from the first frame of the veil of the result, that an open dialog, settings screen or help panel closes, and that the next game shows the HUD again (`VIEW-23`). Not checked: the unit tests check what is hidden, and the veil is a fade that a screenshot cannot catch in the middle
- [ ] Phase 11.9: a person opens the settings screen and the help panel with the mouse from the canvas buttons and checks that "Cerrar" shows no focus ring when it was opened by the mouse (`docs/guides/phaser4-troubleshooting.md`). Not checked: the focus ring depends on how the browser moves the focus, which the agent environment did not show
- [ ] A person approves the reference images that Phase 11.9 regenerated locally with `npm run test:e2e:update`: the ones that changed with the HUD buttons drawn by Phaser, the surroundings drawn by Phaser the sharper texts of the side panel and the label "Eliminado" (`accessible-eliminated` and `zone-labels-eliminated`, 9 pixels each). The agent generated them and only looked at a few; they are not in the repository
- [ ] A person compares the main menu, the party list (short and with scroll), the party screen of the owner and of another member, and the four tabs of the settings screen with the images of `docs/mockups/` in a real browser at 1920 by 1080 (`VIEW-69` to `VIEW-72`). Not checked: the browser tests of `main-menu.spec.ts`, `party-list.spec.ts`, `party.spec.ts` and `settings.spec.ts` check what is shown and what is sent, not the look, and they keep no reference images. The illustration of the main menu is drawn by hand from the image, and the text of the tab "Créditos" is still open (`UI-33`)
- [x] A person approves the texts and keys that Phase 12.3 proposed: the tab "Controles", the keyboard of the main menu (`UI-37`) and the texts of `exception.party.deck_without_leader` and `exception.party.cannot_kick_owner`. Answered by the product owner on 2026-12-01
- [ ] A person looks at the reference images that T13 generated in `game-end.spec.ts`: `surrender-dialog`, `result-victory` and `result-defeat` (`UI-15`, `WIN-4`). The agent generated them and looked at them; the approval of a reference image is a person's, and they are not in the repository
- [ ] A person looks at the party screen with AIs in a real browser (Phase 14.1 of `docs/roadmap/roadmap-archive.md`, `VIEW-71`): the robot icon of 26 px in light grey `#bdc3c7`, 10 px before the name of each AI, and the button "Añadir IA" as wide as the configuration panel, 46 px tall and 24 px under "Mazo". The browser tests only check that the icon and the button are there, not how they look
- [ ] A person plays a real game against an AI, with `crm.ai.enabled=true` on a running server (Phases 14.1 and 14.2 of `docs/roadmap/roadmap-archive.md`): the game does not wait for the AI to load (`AI-13`), and the game and the party are removed when the last person leaves as a spectator (`AI-17`). It needs the server running, which the agent does not start. How the AI plays and the pace of its actions (`AI-14`, `AI-16`) were watched by the product owner in the games of 2026-12-12 (Phase 14.2)
- [ ] A person checks that Ollama and llama.cpp (`llama-server`) constrain the answer to the schema of the menu in the same way through the chat API compatible with OpenAI (`AI-6`, `AI-10`, Phase 14 of `docs/roadmap/roadmap.md`). The tests of `AiClient` answer from a local server of the JDK, never from a model, so they cannot see how a real service applies the `response_format`
- [ ] Phase 16: a person starts the backend, creates a party and starts a game with it. The party is created, because the deck of the server has leaders (`DECK-4`), and the game loads and lets both players act. It checks the beans that the phase changed: `GameFactory` in `GameModeConfiguration`, and the `Deck` of `UserService`. Not checked: no test starts the Spring context, because it opens the port of Socket.IO, and the agent does not start the server
- [ ] Phase 17.1: a person plays a game against an AI with its real model and cards with several attacks per turn, decimals, equipment that subtracts health and equipment that changes the attacks per turn, and checks that the AI uses every attack of a card and does not kill its own cards with equipment by mistake (`UPLOAD-11`, `AI-9`, `EQUIP-5`, `EQUIP-9`). The tests cover what is written to the model and how its answer is read, but not what the model decides, which needs the model running
- [ ] Phase 17.2: a person starts the backend and checks that it starts with the beans of the uploaded decks: `DeckUsecase`, `DeckService`, `DeckStorage`, `DeckReader` and the `DeckStorage` of `LoadUsecase`, and that the folder of `crm.deck.folder` is created and that a deck left there by a previous run is deleted (`UPLOAD-8`). Then, with the screens of Phase 17.3, that a browser uploads a deck of hundreds of megabytes, reads the reason when it is rejected before it has finished sending it (`server.tomcat.max-swallow-size`), and shows the images of the game with its own session (`CON-39`). Not checked: `DeckUploadIntegrationTest` only starts the beans of the upload and sends 20 MB from a client of Java, because the whole context opens the port of Socket.IO and the agent does not start the server
- [ ] A person starts the real server, which opens `backend/src/main/resources/crm-game.deck`, and plays a game with its cards: every card has its name, its description and its image, and the equipment has the image of `card.unknown` (`DECK-1`, `CARD-7`, `CON-39`, Phase 17.3). No test: `DeckConfigurationTest` opens the file and the browser tests replace the server, but nothing joins both, because starting them is only done by a person
- [ ] A person uploads a large deck (over 100 MB) to a running server and checks that the percentage grows while it is sent, that "Revisando el mazo…" follows it, that another deck can be uploaded right after "Cancelar", and that a file over `crm.deck.max-size` shows "El mazo supera el tamaño máximo" and not a failure of the connection (`UI-38`, `UPLOAD-3`, `FORMAT-2`, Phase 17.3). No test: the double of the browser tests answers without receiving the file, and `FileUpload.test.ts` uses a fake request
- [ ] A person looks at the pieces of the decks on the party screen in a real browser (`VIEW-71`, Phase 17.3): the selector with a long name cut with "…", the box with the progress and its button "Cancelar", the dialog with the problems of a deck and the veil while a file is dragged. The product owner approved the mockups, not the built screens, and the browser tests check the texts and what each piece does, not how they look
- [ ] A person drags a `.deck` from the desktop over the party screen, leaves the window without dropping it, and drops it (`UI-38`, Phase 17.3): the veil appears, goes away and the upload starts, and the browser never opens the file, also when it is dropped on the main menu, during a game and while the connection is lost. No test drags from outside the browser: `deck.spec.ts` makes the events by hand
