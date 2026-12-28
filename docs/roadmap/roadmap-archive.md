# ROADMAP-ARCHIVE

Closed phases of `docs/roadmap/roadmap.md`, kept as history. What a bullet says about the code was true when it was written.

## Phase 1 — Backend contract (blockers)

Started at: `f122c6a` · Finished at: `2137753`

Must be resolved by a person before the dependent frontend work. Do not invent it: ask.

- [x] Define the Socket.IO connection contract
- [x] Define Socket.IO event names
- [x] Define Socket.IO event payloads
- [x] Define how the player's hand is sent
- [x] Define card runtime state/effects
- [x] Define `targetable` state
- [x] Define `PROTECTED` state
- [x] Define attack-used/attack-available state
- [x] Define movement restrictions
- [x] Define equipment-to-card relationships
- [x] Confirm whether equipment actions and surrender are supported (domain: yes)
- [x] Expose equip and surrender actions in the public API (`ActionType`)
- [x] Confirm the exact `PlayerCode` representation
- [x] Define the game snapshot event (`GAME_SYNC`): the `GameDto` plus the receiving player's hand and its own sequence number
- [x] Push the snapshot from the server when a user with a game in progress reconnects
- [x] Add a per-game sequence number to every `EventDto`. The counter is a concrete class in `persistence/memory`, incremented only by `SpringEventPublisher`
- [x] Add `locked` to `PartyDto`: the client goes back to the party only when it becomes `false` and disables starting a game while it is `true` (`WIN-5`)
- [x] Define `PlayerDto.code` as the public `UserDto.id` (`CON-24`, `NFR-3`), so the client identifies its player without exposing the session
- [x] Define `damage`, `armor`, `health` and `maxHealth` in `CardDto` as effective values with the equipment included; `equipment` only lists what the card holds
- [x] End `CON-23` with a new event without data, always sent, even to a user with no party or game, so the client knows it can go to the main menu
- [x] Rename `CardDto.code` to `catalogCode` (`CON-7`, `CARD-7`): it identifies the card in the catalog, together with `type`, and copies of a card share it
- [x] State that cards have no unique id: the client numbers the copies of a card in its hand by how many it holds, renumbering them when one leaves, and that number never reaches the server. On the board a card is identified by its position
- [x] Remove from `CON-12` and from the Phase 3 task that a received card already in the hand is ignored, because a player can legitimately hold repeated cards
- [x] Document in `CON-12` as an accepted risk of the MVP that an event already reflected in `GAME_SYNC` can leave a wrong hand on the client until the next `GAME_SYNC`, because a card in the hand cannot be recognized. It can only happen when a socket is bound
- [x] State in `CARD-4` that the client derives the frame and image of a card from `type`, `rarity` and `catalogCode`, so `CardDto` has no texture field
- [x] Add the field types to the contract. `ActionDto`: `game`, `sourcePlayer` and `targetPlayer` are codes as text, `sourceCard` is a `CardCodeDto` (`{ code, type }`), positions are `PositionDto`. `EventDetailsDto`: `sourcePlayer` and `targetPlayer` are `PlayerDto`, `sourceCard` and `targetCard` are `CardDto`, positions are `PositionDto`, `hand` is `CardDto[]`
- [x] Extend `CON-5`: one setting holds the client origin for REST and the socket, with credentials, and `*` stops being its default, because browsers refuse the cookie with it
- [x] State in the contract that `round` and `playerWithTurn` are not sent before their first event, that `playerWithTurn` is not sent once the game has ended, and that `attackAvailable` is `false` on rival cards and outside the player's turn

## Phase 2 — Connectivity

Started at: `2137753` · Finished at: `c0ba577`

- [x] Remove the current AI implementation entirely (`SCOPE-4`), before adopting the new exception rule, so the AI does not have to be adapted to it. This includes its tests (`AIvsAIGameIntegationTest`, which times out in about half of the runs, goes with it), `docs/aisystem.md`, the AI references in `docs/guides/codestyle.md`, `docs/guides/backend-codestyle.md` and `docs/guides/backend-tests.md`, and the diagrams `class_diagram-ai_system` and `domain_model-ai_system`
- [x] Replace STOMP with Socket.IO
- [x] Remove `WebSocketCommunicationClient` and turn `CommunicationClient` into a concrete class, because Socket.IO is the only transport
- [x] Implement Socket.IO connection
- [x] Open the Socket.IO connection from the application (`CON-1`; nothing calls `connect()` yet)
- [x] Implement Socket.IO game event handling
- [x] Implement Socket.IO reconnection
- [x] Map `ActionDto` correctly
- [x] Map backend `EventDto` correctly
- [x] Identify the local player correctly
- [x] Adopt the new exception rule (`docs/guides/backend-codestyle.md`, section 8): `Action` and the modes return a result with the `ExceptionCode` instead of throwing, and check the rules through queries on the models. Needed for `CON-18`
- [x] Answer rejected actions with a 400 and their key (`CON-18`), after adopting the exception rule. Then remove `ExceptionPublisher` and the `error` channel (`CON-20`), including `sendExceptionCode` in the clients, and update `docs/guides/backend-codestyle.md` (sections 1 and 14) and `docs/guides/backend-tests.md`
- [x] Answer every other expected error with a 400 and its key (`CON-18`): parties, users, denied accesses, elements not found and malformed requests have no handler today
- [x] Align the contract with `docs/specs/contract.md` (the new error keys that need a rule not built yet arrive with that rule in Phases 3, 4, 5 and 12): `equipment` as a list in `CardDto`; `round` in `GameDto`; `handSize` in `PlayerDto`; no `health` or `maxHealth` in `ZoneDto`; `combatant` absent in an empty slot (`CON-14`); the `attackAvailable` and `targetable` flags (`PROT-4`, `CON-15`); remove `GAME_RESTART`; add `GAME_CANCELLED` and the details of `PLAYER_ATTACK_CARD` (`CON-21`); add the new error keys and rename those marked as renamed; no `code` in the body of `PUT /party`; `maxUsers` in the bodies of `POST` and `PUT /party`; a last `party:info` to a kicked user (`PARTY-12`); `catalogCode` instead of `code` in `CardDto` (`CON-26`); effective statistics in `CardDto` (`CON-27`); `locked` in `PartyDto`
- [x] Replace `crm.communication.socket-io.origin` with one explicit origin for REST and the socket, with credentials (`CON-5`)
- [x] Publish each event to the clients before the game reacts to it, and `ROUND_CHANGE` before `TURN_CHANGE` (`CON-22`)
- [x] Separate a public user id from the session id (`NFR-3`, `CON-24`): the user id is the HTTP session id and the parties share it with their members. `owner` and `users` in `PartyDto` become `UserDto`, and `PlayerDto.code` takes the public id
- [x] Keep `POST /register` as the only way to create a user and remove `POST /login` (`USER-6`), with a session of 24 hours (`USER-7`)
- [x] Delete users only after the grace period (`CON-3`, `ABSENT-1`)
- [x] Check that a user can have several sockets at once and implement the differences (`CON-25`)
- [x] Send the user's state when a socket is bound (`CON-23`): `GAME_SYNC` or `GAME_LOADING`, then `party:info`, and always `user:synced`; a repeated `/ready` has no effect (`LOAD-2`)
- [x] Implement REST `POST /game/{gameCode}/action` (`CON-16`)
- [x] Implement REST error handling (`CON-18`): read the 400 and its key, and stop listening to the `error`, `game:error` and `exception` socket channels
- [x] Remove `login` from `UserApi.ts` and its test: `POST /login` no longer exists (`USER-6`)
- [x] Read `owner` and `users` of `PartyDto` as `UserDto` in the frontend, and update `Party` (`CON-24`)
- [x] On start, call `GET /user` and, on `exception.user.not_found`, `POST /register` (`USER-6`)
- [x] Listen to `party:info` and `user:synced` in the client and apply `CON-23`: go to the party, the main menu or the game according to what arrives
- [x] Send `party:info` to every member when a user joins a party (`PARTY-10`)

## Phase 2.5 — Minimal lobby

Started at: `4506182` · Finished at: `c4f0e15`

Just enough to create a real game from the interface, which Phase 3 needs. The rest of the lobby is in Phase 12.

- [x] Move the party and the user state from `StoreSystem` to `SessionSystem` as read-only `shallowRef`s, and update its tests. Separate refactoring commit (`docs/guides/frontend-codestyle.md`, section 2)
- [x] Choose the screen from the user state in `App.vue`, waiting for `user:synced`, and start the loading and game scenes only when the state enters them; `Preloader` no longer jumps to `GameLoad` (`UI-17`, `CON-23`)
- [x] Main menu: create a party with the default capacity and mode, and join one with its code, showing rejections below the field (`UI-1`, `UI-18`, `PARTY-1`, `PARTY-5`)
- [x] Party screen: name, members out of capacity, owner marked, members from `party:info`, the code to copy, leaving, and starting the game for the owner, disabled while the party is locked or has fewer than 2 members (`UI-19`, `UI-20`, `UI-16`, `PARTY-9`, `PARTY-10`, `LOAD-1`)

## Phase 2.6 — Game resource loading

Started at: `fa5d9ea` · Finished at: `b6ee2aa`

Starting a game from the party today stalls in `GAME_LOADING`: the client asks `GET /game/{gameCode}/resources`, which the backend does not have, and the load fails with `imageResources is not iterable`. The resources must be downloaded before the game starts, and `/ready` confirmed only after that (`LOAD-2`).

- [x] Define the resource manifest contract in `docs/specs/contract.md`: endpoint or field, format and error keys. The server exposes it (closed with the user); its format is for a person to decide, do not invent it: ask
- [x] Serve the `fixed` files from the backend under `/resources`, on its classpath, moving them from `frontend/public/assets`, and add `/resources` to the Vite dev proxy (`CON-29`). `logo` and the menu background stay in the frontend. The test art (`common-01`, `mythic-01`, `cards/pop_02` and their audios) matches no card of `CARD-5` and is not moved
- [x] Implement the manifest in the backend, with its tests (`CON-28`, `CON-30`, `CON-31`)
- [x] Align `GameApi.loadGameResourceManifest` and its test with the contract
- [x] Derive the manifest keys of images, frames, icons and slot marks in the client (`CARD-4`, `CON-30`)
- [x] Replace mocked `GameLoad` flow with real backend state: the game code comes from `GAME_LOADING` instead of `Code:1`. The board, zones and hand stay mocked until Phase 3
- [x] Download the `fixed` resources and try the leader images during `GAME_LOADING`, with the time limit of `LOAD-7`, and confirm `POST /game/{gameCode}/ready` only after that (`LOAD-2`), and stop on `GAME_CANCELLED` (`LOAD-5`)
- [x] Loading screen: progress of the downloads, then the wait for the other players (`UI-22`)
- [x] Download the `fixed` resources before showing a game in progress, without `/ready` (`LOAD-6`)
- [x] Download card images when a card is first shown, with `card.unknown` until they arrive or if they fail (`UI-21`)
- [x] Loading failure UI: show the failure and offer to retry only what failed, without confirming `/ready` (`UI-12`)

## Phase 3 — Authoritative game state and hand

Started at: `b6ee2aa` · Finished at: `6515c9a`

This phase synchronizes the state and renders it without animating it, except for the cards received. The actions arrive in Phase 4 and the combat feedback in Phase 5.5.

- [x] Publish the start of a round in the order of `CON-22`: `ROUND_CHANGE`, one `PLAYER_RECEIVE_CARD` per card dealt, player by player in the order of `zones`, then `TURN_CHANGE`, and the first round and turn like any other. `zones` starts with the starting player (`GameDto`)
- [x] Check the game flow against `docs/specs/game-flow.md` and implement the differences: the leaders placed when the game is created, without `PLAYER_RECEIVE_CARD` (`SETUP-2`; today a player seated before a random starting player never gets one), the whole turn order drawn at random (`SETUP-3`; today only the starting player is), what a round is, rounds numbered from 1 (`GameDto.round`), dealing to everyone at the start of the round, equipment in the spell slots, unlimited deck, missing categories and a deck without leaders (`DECK-4`)
- [x] Reject the attack of a protected leader with `exception.player-action.selected_source_leader_is_protected` (`PROT-4`): `attackAvailable` already excludes it, but `AttackAction` accepts it. `hasLeaderInBoard` in the frontend is unrelated and has no callers, so it goes with the cleanup of Phase 9
- [x] A newly placed card must not attack on the turn it is placed (`BOARD-8`), although it can move and be equipped (`BOARD-6`, `EQUIP-3`): `Combatant.canAttack()` ignores it, so `attackAvailable` is `true` right after placement
- [x] Check the state of the turn against `CON-32` and implement the differences: `playerWithTurn` only changes with `TURN_CHANGE` and is not sent before the first one (`GameDto`), and attacks and cooldowns are reset before `TURN_CHANGE` is published
- [x] Feed `StoreSystem` with the real game state from `GAME_LOADING` on, independently of the scenes, and clear it when the user no longer has a game (`ARCH-2`, `LOAD-6`, `UI-17`)
- [x] Synchronize `GameDto` from backend events (round, turn, players, zones, board cards), replacing the state with the `game` of each event (`CON-10`)
- [x] Map the `game` and the cards of the details of each event for each recipient when the event is published, not when it is sent: the multicaster runs each listener on its own thread, so today they come from the live game (`CON-10`)
- [x] Queue the events by `sequence` and apply them in that order, waiting for the missing ones, discard those already reflected in a snapshot, always apply the snapshots, and start over with each game (`CON-12`)
- [x] Reconcile state after Socket.IO events and after reconnection (`CON-11`, `CON-23`)
- [x] Remove mocked game state, zones and hand, and the unused `saveHand` and `loadHand` of `LocalStorageApi`
- [x] Update Phaser views from authoritative state
- [x] Map the backend rows (row 0 is the leader row) to the frontend zone organization, with each leader at the edge of the table and the local zone at the bottom (`CON-14`, `VIEW-1`). `Battlefield` groups the zones by a team the contract does not have: in the MVP every other zone is an enemy (`VIEW-13`)
- [x] Implement the real hand: cleared and restored from `GAME_SYNC`, and a received card added only if the event carries it, without hardcoding the round schedule (`CON-11`, `CON-13`, `ROUND-4`)
- [x] Remove played cards from the hand when their event arrives, and empty it with the `PLAYER_DIE` of the local player (`HAND-2`, `CON-13`, `ELIM-3`)
- [x] Number the copies of a card in the hand (`HAND-4`)
- [x] Animate the cards received in the local hand (`VIEW-8`)
- [x] Keep opponent hands private: the server sends `targetCard` only to the player who receives it (`CON-13`), and rival hands show how many cards they hold (`HAND-3`, `UI-7`). Card backs arrive in Phase 10
- [x] On the server, when the result time ends, remove the finished game, with its event sequence, and unlock the party (`WIN-5`, `CON-9`). Without it a party plays only one game until the server restarts. A party that becomes empty removes its game and cancels that wait (`PARTY-8`). The result screens are in Phase 5
- [x] Fix `CombatantRender`, which reads `card.equipment?.health.value` although a statistic with value 0 is not sent (`CON-8`): rendering an equipped card such as Policía throws
- [x] Fix `HandView.clearCards`, which removes from the array it iterates and leaves about half of the cards in the hand (`CON-11`)

## Phase 4 — Core gameplay

Started at: `6515c9a` · Finished at: `754e61d`

- [x] Check equipment against `EQUIP-*` and implement the differences: several pieces per card, only on the player's own cards, limits on the total, and the statistic types sent only in combatants, also with a value of 0 (`CardDto`)
- [x] Check the attack and placement rules on the server against `COMBAT-11`, `COMBAT-12`, `BOARD-5` and `BOARD-7`
- [x] Reject an action without a required field, or whose `game` is not the one of the path, with `exception.request.malformed`, and remove `exception.player-action.selected_target_coordinate_is_null` (`CON-16`)
- [x] Add `targetPlayer` to `MOVE_ACTION` and `EQUIP_ACTION` in `ActionDto` on the backend and in `toActionDto` on the frontend, required as in `ATTACK_ACTION`, so that `selected_target_zone_is_not_source_zone` and `equip_target_not_owned` can be reached (`CON-16`, `BOARD-7`, `EQUIP-3`)
- [x] Reject an action or a `/ready` from a user who is not a player of the game with `exception.access_denied.wrong_game`: today membership is not checked, and an action ends in a null pointer (`CON-16`, `CON-18`)
- [x] Fix the clone of a warrior with equipment in `MemoryCardRepository`, which adds the equipment twice: Policía has 35 damage instead of 20 (`CARD-5`, `CARD-6`)
- [x] Remove the equipment from the hand when it is equipped: `EquipAction` keeps it, so it can be equipped without limit (`HAND-2`)
- [x] Fix `ZoneSlot.hasAlreadyEquipment` in the frontend, which compares with `null` and always says true
- [x] Refactor `CardController` to send backend commands
- [x] Card placement (`PUT_ACTION`, `BOARD-5`): validate available slots, the back row (1) before the front row (2)
- [x] Card movement (`MOVE_ACTION`, `BOARD-7`): prevent invalid movement
- [x] Attack (`ATTACK_ACTION`, `VIEW-4`): attacker selection, target selection, targeting UI (arrow or highlight while dragging)
- [x] Equip (`EQUIP_ACTION`, `EQUIP-3`): only on the player's own cards
- [x] Surrender with confirmation (`SURRENDER_ACTION`, `ELIM-2`, `UI-15`)
- [x] Highlight valid targets and disable invalid ones (`UI-5`)
- [x] End Turn button (`PASS_TURN`)
- [x] Disable gameplay when it is not the player's turn (`UI-4`), and while animations are still playing once they exist (Phase 5.5)
- [x] Prevent conflicting actions while an action is pending (`CON-19`)
- [x] Handle rejected and duplicate/pending actions (`UI-6`, `CON-19`)
- [x] Show clearly whose turn it is (`UI-3`)

## Phase 5 — Elimination and game end

Started at: `754e61d` · Finished at: `faf6a51`

- [x] Check elimination and absence against `ELIM-*`, `ABSENT-*` and `SPEC-3` and implement the differences: `ModelMapper` drops the zones of eliminated players from `zones` (`ELIM-5`); deleting a user in a locked party throws `exception.party.locked`, so the player is never eliminated and the cleanup run stops there (`ABSENT-3`); surrender publishes no `PLAYER_DIE` (`CON-22`)
- [x] Cancel the loading when a player removed during it leaves fewer than 2 (`LOAD-4`, `CON-22`): publish `GAME_CANCELLED`, remove the game and unlock the party with a `party:info`. Nobody publishes `GAME_CANCELLED` today, and a player removed during the load must not block the start (`LOAD-3`)
- [x] Replace local game-over detection with the backend game-end event (`WIN-3`)
- [x] Determine winner from backend; victory and defeat over the board, with the winner's name and the countdown from a client constant, and automatic return to the party when it unlocks (`WIN-4`, `WIN-5`)
- [x] Disable interaction after game end (`WIN-4`)
- [x] Reject server-side any action when the game is not in progress (`TURN-7`; `PlayerTurnAction` only checks the turn today)
- [x] Clear targeting state after an action, turn change or invalid action

## Phase 5.5 — Combat feedback

Started at: `faf6a51` · Finished at: `d2aac50`

Split from Phase 5 so that each session stays small. It needs the zones of eliminated players that Phase 5 keeps in `zones`. The store applies each event at once (`CON-12`); the animations play in order from the snapshot of each event, and the board is drawn from that snapshot once its animation ends (`UI-4`, `VIEW-12`). This needs a view-side animation queue that is not in `docs/guides/codestyle.md`: propose it and get it confirmed before writing it.

- [x] Disable gameplay while animations are still playing (`UI-4`): `AnimationSystem` queues the animations and `CardController.canAct` waits for it
- [x] Attack animation and hit feedback (`VIEW-5`)
- [x] Animate armor and health changes: the values count down and a floating text rises over the target (`VIEW-6`, `CON-21`)
- [x] Card death animation, then remove dead cards (`COMBAT-7`, `VIEW-7`)
- [x] Remove the equipment of a card when it dies (`EQUIP-8`, `VIEW-18`): no animation of its own, it fades with its card and the next board has none
- [x] Leader death animation and board update (`ELIM-3`, `VIEW-7`)
- [x] Show protected cards and exposed leader state (`PROT-6`): no mark of their own, only the highlight of valid targets (`VIEW-17`)

## Phase 6 — Phaser 4 migration

Started at: `d2aac50` · Finished at: `e92fea0`

Moves the frontend from Phaser 3 to Phaser 4 before more view work is built on it. It changes no behavior: every `VIEW-*` and `UI-*` rule keeps holding.

- [x] Update `phaser` to the latest 4.x in `frontend/package.json`, and remove `phaser3spectorjs` if Phaser 4 does not need it
- [x] Replace the removed APIs in use: `setTintFill` and `tintFill` (`setTint` with `setTintMode`), `Geom.Point` (`Vector2`), `Math.PI2` (`Math.TAU`), `Phaser.Struct.Set` and `Phaser.Struct.Map` (native `Set` and `Map`), `TextureManager.generate`, `Mesh` and `Plane`
- [x] Review every use of `Math.TAU`, which changes its value without an error: it was `PI / 2` and is now `PI * 2` (`Math.PI_OVER_2` is the old value)
- [x] Replace masks and FX with filters: `BitmapMask` with the `Mask` filter, and `preFX` and `postFX` with `filters.internal` and `filters.external`
- [x] Call `render()` after drawing on a `DynamicTexture` or `RenderTexture`, which no longer draw at once
- [x] Review what depends on the renderer internals: custom pipelines, `Shader` objects, direct `gl` calls and direct access to `Camera#matrix`
- [x] Check the sharpness of the cards and texts with `roundPixels`, which is now `false` by default: `pixelArt` still enables it, so the configuration stays as it was. The visual check is in "Pending checks" of `docs/roadmap/roadmap-test.md`
- [x] Update the Phaser version named in `CLAUDE.md`, `docs/guides/codestyle.md` and `docs/guides/frontend-codestyle.md`

## Phase 7 — Base assets and stability

Started at: `f10329f` · Finished at: `47be378`

Requires T2.6 to T6 of `docs/roadmap/roadmap-test.md` to be finished.

- [x] Base card set (`CARD-5`, `CARD-7`): leaders, warriors and equipment, with textures, which may be provisional in the MVP and are hosted by the backend (`CON-29`). Decide what to do with the test art left in `frontend/public/assets` (Phase 2.6). `MemoryCardRepositoryPopulator` has their statistics but no names or descriptions, which are only in `CARD-5`. A leader's `CardDto` carries no `description`. The client holds the Spanish texts of the keys
- [x] Camera stability: zoom/pan must not break card interaction
- [x] Stop the copies of a card from sharing one instance (`DECK-2`, `HAND-4`, `COMBAT-7`): `Hand.grab` returns the last copy but `cards.remove` drops the first, because `Card.equals` compares by code. The second copy played is the same object on the board, so damage reaches both and, when one dies, the other stays with 0 health, showing none and still targetable. `EquipAction` also uses `grab`
- [x] Keep the HUD inside the screen at any camera zoom (`UI-3`): `GameHudLayout` uses screen positions and `setScrollFactor(0)` does not undo the zoom, so at 1.1 with 2 players the turn text and both buttons are cut off
- [x] Add the Spanish names and descriptions of the cards to the client (`UI-2`): `core/Texts.ts` has none, so every card shows its key, such as `card.warrior.3.name`
- [x] Provide the card images the manifest lists: `/resources/cards/leader/1.png` and warriors such as `/resources/cards/warrior/common/0.png` answer 404. Decide whether a redraw counts as showing the card again (`UI-21`): a failed image is requested on every redraw, 51 times in one short game
- [x] When the rest of the phase is finished, play the game in a browser and look for bugs and for things that can be improved (animations, positions, etc.). For example, whether the hand should be adapted so that its cards are not so large, which is only an example and not necessarily true. Record each finding as a bullet in the phase it fits best

## Phase 8 — Rounds, players and connection

Started at: `eefedd9` · Finished at: `0cab669`

- [x] Display the current round (`UI-3`)
- [x] Highlight the current player (`VIEW-20`)
- [x] Show the empty zones of eliminated players; handle elimination (`ELIM-5`, `VIEW-11`)
- [x] Spectator mode with all interaction disabled except a button to leave, which asks for confirmation (`UI-15`); a spectator who has left stops receiving the events of the game (`SPEC-1`, `SPEC-2`, `SPEC-3`, `UI-8`)
- [x] Connecting, disconnected, reconnecting and failure states, on every screen and with no retry limit (`UI-9`)
- [x] Handle game-not-found, expired/invalid session, backend unavailable, failed initial sync (`UI-10`, `UI-24`, `USER-8`)
- [x] Cancel the loading on the server when a removed player leaves fewer than 2: publish `GAME_CANCELLED`, remove the game and unlock the party (`LOAD-4`; done in Phase 5)
- [x] Go back to the party and explain it when the loading is cancelled (`LOAD-4`)
- [x] Let a spectator leave a locked party with `POST /party/{partyCode}/leave` and stop sending them the events of the game (`SPEC-3`): `Party.remove` rejected it with `exception.party.locked`

## Phase 9 — Architecture cleanup

Started at: `12df6bd` · Finished at: `929bbe8`

- [x] Review `EventSystem`, and whether the animation system of Phase 5.5 (`core/`) joins it: nothing listened to it, so it is removed, and `AnimationSystem` stays apart
- [x] Complete or remove `ActionResolver` (removed with `ActionSystem` in Phase 4). Done before the phase started, so it has no `Started at`
- [x] Complete or remove unfinished card input logic; complete `CardClickHandler`: it already follows `VIEW-4`, so the empty `onPointerDown` and the logging of the dispatcher were removed
- [x] Remove dead/unused architecture: `CardActionPerspective` stays, kept for the effects of the Post-MVP section
- [x] Finish remaining TODOs in comments: the ones of the spells now name their Post-MVP rule, and the ones of the grid, the stacked cards, the equipment tooltip and the card texts manifest stay with the phase that owns them
- [x] Remove or fix the latent defects of unused code: the inverted condition of `Zone.isLineFull` in the frontend and `TurnManager.getPrevTurn`, which wraps out of bounds. Both were removed with the code that only they served
- [x] Weigh the pros and cons of giving each event its own `EventDetails` implementation (`CON-21`): decided not to split it. About 7 distinct shapes over 18 codes do not justify a class and a mapper branch each (`CODESTYLE` section 2), and the contract does not change. The cost accepted is the nullable fields and the `has*()` checks of `CommunicationMapper`
- [x] Remove the debugging left in place: `createDebugUI` in `GameScene`, the red polygon in `ZoneSlotView` and `showDebugBoxes`

## Phase 10 — Board and cards

Started at: `9de2969` · Finished at: `49ba30f`

- [x] Test layouts for 2 to 10 players (`VIEW-2`)
- [x] Review whether the sides of the rivals should reflect the turn order around the table (`VIEW-13`)
- [x] Verify card readability, targeting and hover previews with 10 players (`VIEW-2`)
- [x] Review/fix existing table grid-line TODO
- [x] Connect card preview to real backend data (types, stats, rarity, descriptions, equipment), listing every piece of equipment (`VIEW-14`, `EQUIP-4`): `GlobalCardTooltipView` only shows one
- [x] Stop showing the rival hands (`HAND-3`, `UI-7`): remove `handSize` from `PlayerDto` in both applications, and the `Mano:` label that `ZoneView` draws in each rival zone. Regenerate the reference images that show the label: T6 of `docs/roadmap/roadmap-test.md` approved them with cards in the rival hands
- [x] Complete stacked-card hover behavior, with every piece of equipment stacked behind its combatant (`VIEW-14`)
- [x] Animate the leaders being placed one after the other when the board is first shown, with the first deal animation waiting for them, and set its duration per leader so that the start stays short with 10 players (`VIEW-12`)
- [x] Reposition the board, the hand and the HUD when the window changes size (`VIEW-24`): `App.vue` uses `Scale.RESIZE` and nothing reacts to it, so at 1100×620 the own leader, rows and buttons are out of view, and at 1920 wide the board is off-center. Only desktop windows: the responsive layouts of `VIEW-10` stay Post-MVP
- [x] Fix the hand staying expanded after the pointer leaves it (`VIEW-16`). Seen twice with simulated mouse events in a game of two, but it folded in a game of three. Confirmed with a real mouse: the hand folds, and it opens again when the pointer comes back slowly over the card it left from
- [x] Fix the slot of the incoming cards in `HandView.addCards` (`VIEW-8`): the position uses `i` instead of the index in the hand, and `newIndex` drifts because the cards are pushed inside the loop. Target and depth are wrong until `updateCards` runs at the end of the animation. Probably why, in 2 of 3 sessions of a game of three, only one of the 2 first cards was shown until the hand was hovered
- [x] Make the expansion of the hand animate: `HandView.updateBounds` sets its `y` on every `prerender`, which overrides the tween of `HandAnimator`. Read from the code, not seen on screen
- [x] Reduce the size of the cards of the hand: expanded they measure about 200×300 at 1600×900, a third of the screen height, and two cards take about 410 px. With 5 cards the expanded hand covers the left column of the own zone. They stay larger than the cards of the board, whose smaller size is what lets the whole board fit. The target size is not set: it is decided with the user at the start of the phase, looking at it on screen
- [x] Center the hand on the screen according to the cards it holds (`VIEW-25`): its bounds are sized for 10 cards and anchored to the left
- [x] Make the values of the cards of the board readable without hovering (`VIEW-2`): with 2 players a card is about 65 px wide, and about 50 px in the rival zone, while the table between the zones is mostly empty
- [x] Lower the contrast of the grid of the table, which competes with the cards (`VIEW-26`)
- [x] Fix the cards of the side zones (`VIEW-1`, `VIEW-2`): they are drawn upright over rotated slots, off-center, overlapping the neighboring cards
- [x] Close the side panel when the hovered card disappears (`VIEW-14`): after the elimination of a player the panel of a card of their hand stayed open, up to the result screen
- [x] Draw the name and the values of an equipment card: `EquipmentRender` draws nothing, so it shows two blank areas in the hand and in the side panel

## Phase 11 — UX

Started at: `937e889` · Finished at: `1d64abf`

- [x] Distinguish the local player's cards from the rivals' (needs a new `VIEW` rule): `VIEW-27`
- [x] Feedback: invalid drop, invalid target, not your turn, card cannot move, no available slot (`UI-25`)
- [x] Stop a slow click from grabbing the card when attacking (`VIEW-4`): `DRAG_TIME_THRESHOLD`, the time after which Phaser starts a drag without the pointer moving and below which `CardClickHandler` counts a click, was raised from 100 to 150 ms (`53e8a60`, `4320859`). Done before the phase started, so it has no `Started at`. A click held 150 ms or more still grabs the card
- [x] Round transition presentation and gameplay event notifications, including the turn and round notices (`VIEW-15`)
- [x] Improve loading flow. `VIEW-29`: the bar and the texts on a panel in the palette of the HUD, the retry button styled like the HUD buttons, everything centered and placed again when the window changes size, and the board fading in over the loading screen
- [x] Move the hardcoded texts of the game scenes to `core/Texts.ts`, and show the key itself for a text key without a translation (`UI-2`)
- [x] Make the highlight of the valid targets easier to see, and stop the arrow from covering the target (`UI-5`, `VIEW-4`)
- [x] Mark the own cards that can attack. It needs a new `VIEW` rule: `VIEW-17` only rules out marks for protection, and today nothing marks them
- [x] Put a panel behind the texts of the result screen: the countdown overlaps the slots of the board (`VIEW-23`)
- [x] Redo the glow of the leader of the player with the turn (`VIEW-20`): today it is five stacked strokes over the corners of the slot and looks like a halo with thin lines at the corners. Use a Phaser 4 glow filter or a soft texture, with a discreet pulse that does not restart when the board is redrawn. Regenerate the 11 reference images that contain it
- [x] Improve the look of the zone of an eliminated player (`VIEW-11`): the veil is a flat black fill per slot and the label "Eliminado" is a plain red text. Make the veil cover the zone as one piece and give the label a panel or a style that fits the table. Done as chosen among 10 sketches: a dark red veil on each slot, with a border, and an outlined label
- [x] Improve the look of the connection notice (`UI-9`), the notices of `SessionNotice` (`UI-10`, `UI-24`, `LOAD-4`) and the leave button and its dialog (`UI-15`): they are unstyled, with default controls and a plain dark veil. The notices are Vue panels with a shared palette; the leave button and its dialog share the HUD style of the next bullet (`VIEW-28`)
- [x] Improve the look of the HUD, the confirmation dialog and the spectator state (`UI-3`, `UI-8`): make clear that the player is watching and cannot act, beyond hiding the buttons. `VIEW-28`: hover on the buttons, a border on the dialog and a label next to the leave button
- [x] Draw the card of a slot in perspective, deformed like the slot (`VIEW-1`, `VIEW-2`): `ZoneSlotCardHelper` placed a flat rectangle with the average scale of the projected edges, so zoomed in it did not follow the trapezoid of the slot. Done with a Displacement filter on an inner container of the card, not with a mesh: see `docs/guides/phaser4-troubleshooting.md`
- [x] Set the title of the page: `frontend/index.html` still says `Phaser Vue Template`
- The review of the look of every effect together was moved to Phase 11.5 before closing


## Phase 11.0 — UX/UI: foundations of the view

Started at: `19c689a` · Finished at: `939b681`

The base that the effects, the animations and the skins of Phases 11.1 to 11.7 and of the Post-MVP build on, so that none of them is done twice. It changes nothing on the screen: the look and the timing stay as they are, and the reference images do not change. Each module is written in `docs/guides/frontend-codestyle.md` in the same commit that creates it. None of them is an interface nor an `enum`: the closed sets are literal unions, the values tied to them are a `Map` keyed by the union, as `ZoneSlotAnimation` and `CardAnimator` do, and the rest are plain data objects and functions.

- [x] **Motion.** `core/visual_effects/Motion.ts`, with the union `MotionSpeed` (`'FAST'`, `'MEDIUM'`, `'SLOW'`) and a map to the durations of `VIEW-30` (150, 250 and 400 ms), and the union `MotionCurve` (`'ENTER'`, slows down at the end; `'LEAVE'`, starts slowly and speeds up; `'TRAVEL'`, slow at both ends; `'STRIKE'`, speeds up until it stops) and a map to the eases of Phaser (`VIEW-31`). `playMotion(scene, motion)` is the only function that creates a tween: it takes the targets, the final values, the speed or the duration of a named exception, the curve and the kind of effect, and returns a promise that resolves when the tween ends or the scene shuts down. The exceptions kept by the product owner (`VIEW-12`, `VIEW-11`, `VIEW-23`) are named constants of their own effect. Every tween of `core/visual_effects/` and of the animators of `game/` goes through `playMotion`, and a tween whose current values are not in the scale keeps them as a named constant of its effect, marked to be changed by Phase 11.4
- [x] **Effect settings** (`UI-26` to `UI-30`), replacing the bullet of `UI-30` of Phase 11.1. `core/EffectSettings.ts`: the quality (`NORMAL`, `LOW`) and reduced motion (on, off), fixed in the MVP at normal quality and off, and the one place that reads the reduced motion option of the operating system, only for the pulses (`UI-30`). The union `EffectKind` (`'ESSENTIAL'`, `'NON_ESSENTIAL'`) and a map of the kinds that play, every one in the MVP. Every effect declares its kind to `playMotion`, which asks `EffectSettings` whether it plays and, when it does not, leaves the final state at once; only the pulses, which are not tweens, ask it themselves. The three places that read the option of the operating system today (`ReadyMarkPulse`, `LoadTransition`, `ZoneSlotView`) go through it, and the fade of `VIEW-29` stops following it. The browser tests ask for reduced motion to skip the fade of `VIEW-29` (pending check of Phase 11 in `docs/roadmap/roadmap-test.md`): they need another way to skip it. The versions of `UI-28` and `UI-29` are not built: the Post-MVP adds them inside `EffectSettings` and the settings screen, without touching each effect
- [x] **Palette.** `game/utils/Palette.ts`: the union `PaletteColor` with a name for every color of `game/`, `core/` and `scenes/` that says its meaning (`'SLOT_OWN_TINT'`, `'MARK_VALID'`…), a map to the values of today, and the functions that read it as a number for the fills and as `#rrggbb` for the texts. No hexadecimal is left outside it, and the color constants of `Constants.ts` move there. The table of colors of Phase 11.5 uses the same names, and the contrasts of Phase 11.1 change the values only there
- [x] **Pieces of the HUD** (`FX-17`). `game/hud/HudSkin.ts`: a plain object type `HudSkin` with four maps: the panels by `PanelRole` (`'HUD'`, `'NOTICE'`, for the notices and the result), the buttons by `ButtonRole` (`'PRIMARY'`, `'DESTRUCTIVE'`, `'NEUTRAL'`, each with its fill, border, text and look under the pointer), the texts by `TextLevel` (`'TITLE'`, `'BODY'`, `'LABEL'`, `'NUMBERS'`: font, size, color) and the accents by `AccentRole` (`'LOCAL_TURN'`, `'POSITIVE'`, `'NEGATIVE'`, `'DISABLED'`), and `DEFAULT_HUD_SKIN` with the look of today, its colors taken from the palette. `game/hud/HudPieces.ts`: the functions that create a panel, a button and a text of a role or level from the active `HudSkin`, `DEFAULT_HUD_SKIN` in the MVP, without placing them: their place is in the layout of each view. The turn panel and the buttons of the HUD, the confirmation dialog, the turn and round notices, the result, the message of a rejected action and the label of a spectator are drawn with them. Phase 11.2 styles the buttons and Phase 11.5 chooses the typeface by changing `DEFAULT_HUD_SKIN`; the skins of `FX-10` are more objects of the same type

## Phase 11.1 — UX/UI: accessibility

Started at: `007a553` · Finished at: `f4bdee4`

What can be done without a settings screen, which stays **[Post-MVP]** (`UI-13`, `VIEW-10`). "Decided with the product owner" means that the bullet is not implemented until the product owner has chosen, among sketches when it is visual, and the choice is written in the rule first.

- [x] Give every mark of the board a second signal that does not depend on color, turned on with the parameter of `UI-31` and not by default (`VIEW-39`, written on 2026-11-18): a shape, an icon or a line pattern, the same one wherever the mark appears. The signal of each mark is decided with the product owner and written in a new `VIEW` rule. The marks told apart today only by color are: the blue tint of the own zone (`VIEW-27`), the cyan frame of a card that can attack (`VIEW-17`), the gold frame of the leader with the turn (`VIEW-20`), the green frame of a slot where a dragged card can go and the red frame of the slot it comes from (`VIEW-32`), and the dark red tint of an eliminated zone (`VIEW-11`). Red and green are the pair that red-green color blindness confuses. The attack (`VIEW-4`) is not covered: its red frame comes with an icon and its green frame does not, so they are told apart without the color
- [x] Write a new `VIEW` rule with minimum contrasts, measured against the color directly behind, and fix what falls under them: 4.5:1 for the texts of the HUD (`UI-3`, `VIEW-28`), the notices (`VIEW-15`), the side panel (`VIEW-14`), the result (`VIEW-23`), the loading screen (`VIEW-29`) and the dialogs (`UI-15`); 3:1 for texts of 24 px or more, or 19 px or more in bold, and for the frames and tints of the marks of the previous bullet against the slot. Today the round and turn text of the HUD is green drawn straight over the saturated background, with no panel
- [x] Write a new `VIEW` rule with a minimum text size of 18 px on screen, with the window at 1920 by 1080 and the zoom of the camera at 1 (`VIEW-24`), for the same texts as the previous bullet, and fix what falls under it. The texts of the cards on the board are not covered by this bullet: see Phase 11.3
- [x] Write a new `UI` rule for the keyboard and implement it (`UI-32`, `VIEW-42`, decided on 2026-11-19): Enter presses the button with the focus of the confirmation dialog (`UI-15`), which starts on "No", and Escape cancels it; Space ends the turn and does nothing while the button is disabled (`UI-4`); and the notices of `UI-9`, `UI-10` and `UI-24` and the confirmation dialog put the focus on their first button when they open, do not let it leave them while open, and draw the focused button with a mark different from the hover of `VIEW-28`

## Phase 11.2 — UX/UI: HUD hierarchy

Started at: `be65f59` · Finished at: `cba41ce`

- [x] Give the end turn button the style of the primary action and the surrender button a different, destructive style, and stop them from being next to each other: today both have the same style and the surrender button is right above the end turn one (`VIEW-28`). The styles and the new place of the surrender button are decided with the product owner and written in a new `VIEW` rule. Surrendering keeps its confirmation (`UI-15`)
- [x] Put the round and the turn on a panel in the palette of `VIEW-28`, at the top left corner where the text is today. The turn says "Tu turno" when it is the local player's and the name of the player otherwise, as the notices of `VIEW-15`. It follows the board being shown (`UI-3`). Write it in a new `VIEW` rule
- [x] Implement the pulse of the end turn button of `docs/specs/ui/effects/game-pulses.md` (`VIEW-38`), written on 2026-11-14, while it is the local player's turn and they have nothing left to do
- [x] Lower the visual weight of the background around the table so that the board stands out over it. Whether by lowering its saturation, darkening it or adding a vignette is decided with the product owner and written in a new `VIEW` rule Moved to the accessible mode (`UI-31`) on 2026-11-20, in Phase 11.1b, so the base game keeps its background

## Phase 11.1b — UX/UI: accessibility apart from the base game

Started at: `6cb4e43` · Finished at: `2e0d82d`

Requested by the product owner on 2026-11-19: Phase 11.1 changed the default look and behavior of the game to make it accessible, with no settings to turn it off. The base game goes back to how it was before Phase 11.1, and what Phase 11.1 added is turned on with a parameter of the address, like `UI-31`. Phase 11.2 is not part of it.

- [x] Write in the rules, and show it to the product owner before any code. Decided on 2026-11-20: the accessible mode, `accessible=1` (`UI-31`), turns on the extra signals (`VIEW-39`), the tint of the own zone, the border of the eliminated zone and the near black edge of the marks (`VIEW-40`), and the red mark of the source slot that stays while dragging (`VIEW-32`). Stay in the base game: the 18 px of the texts (`VIEW-41`), the panel of the round and the turn, the keyboard (`UI-32`, `VIEW-42`) and the focus of the notices. `extraMarks=1` stays as it is and turns on only the extra signals
- [x] Find in the history what Phase 11.1 changed of the default look (`007a553` to `f4bdee4`) and record it in this bullet. It changed: the colors `SLOT_OWN_TINT` (`#9fd8ff` before, now `#1a4f95`), `SLOT_OWN_BORDER` (`#3d9bff`, now `#061a3a`) and `ELIMINATED_VEIL_BORDER` (`#1a0000`, now `#c04545`); the near black edge under every frame (`MARK_EDGE`, `ZoneSlotViewRenderer`); the round and turn text on a panel; the 16 px of the notice of the session (now 18 px); the keyboard of `UI-32` with its focus frame (`VIEW-42`) and the `FocusTrap` of the notices; and the red mark of the source slot, which stays while a card is dragged out of it (`DragAndDrop`)
- [x] Keep the base value and the accessible value of the three colors, and read the mode in `EffectSettings` only
- [x] Draw the near black edge and keep the source mark only in the accessible mode
- [x] Regenerate the reference images of the base game, and add the ones of the accessible mode
- [x] Run the tests of the contrasts of the marks on the accessible values

## Phase 11.3 — UX/UI: board legibility

Started at: `5d785e5`

Finished at: `d926396`

- [x] Show the name of each player in a label next to their zone, with "Tú" instead of the name in the local player's zone: today the turn notice names the player (`VIEW-15`), but nothing on the board says which zone is theirs (`VIEW-13`). The label never covers a slot, and keeps the size on screen of the minimum text of Phase 11.1 at any zoom. Its place is decided with the product owner and written in a new `VIEW` rule. Decided on 2026-11-20: `VIEW-49` (`docs/specs/ui/components/zones-labels.md`)
- [x] Show the health of every leader outside its card, readable without hovering at any count from 2 to 10 players (`VIEW-2`): eliminating the leaders is the goal of the game, and with 10 players the values of the cards cannot be read. It keeps the size on screen of the minimum text of Phase 11.1 at any zoom and any count of players. Whether it is a number, a bar or both, and its place, are decided with the product owner and written in a new `VIEW` rule. Decided on 2026-11-20: a health bar outside the zone, always visible, `VIEW-50`
- [x] Measure, with the window at 1920 by 1080 and the zoom at 1, which values of a card on the board (damage, armor and health) reach the minimum size of Phase 11.1 with 2, 4, 6 and 10 players. With that measurement, the product owner decides which values must reach it without hovering, and how (`VIEW-2`, `VIEW-14`). Record the measurement in this bullet. Measured on 2026-11-20 on the reference images of `layouts.spec.ts` (1920 by 1080, local warrior in the back row), as the height of a digit read on the enlarged crop, and converted to an approximate font size on screen at zoom 1 (digit height / 0.7 / the initial zoom of the camera, plus or minus 1 px). The initial zoom is 1.1 with 2 to 4 players, 0.85 with 6 and 0.65 with 10 (`CAMERA_CONFIGURATIONS`): 2 players, damage 10, armor 9, health 8 ("10/10"); 4 players, 9, 6, 5; 6 players, 9, 8, 6; 10 players, 9, 10, 9. None reaches the 18 px of `VIEW-41`. Corrected on 2026-11-20: the first version divided every count by 1.1 and gave 5 to 6 px with 10 players. Decided by the product owner on 2026-11-20: each of the three values is an option of the settings screen (`UI-33`), off by default, and a value that is on is drawn at 18 px outside the card (`VIEW-46`)
- [x] Add the settings screen of `UI-33`, with the three checkboxes of the card values, opened from the main menu and from a button of the HUD, and keep the choice in the browser of the player (`UI-27`). Moved out of Post-MVP in a closed decision
- [x] Draw the values that are turned on outside every card of the board (`VIEW-46`, `VIEW-47`, `VIEW-48`), with the provisional colors until Phase 11.5 (the only open point of `docs/specs/ui/cards-values.md`). Reference images added for 2, 6 and 10 players with the three values on
- [x] Improve the sharpness of the texts of the cards of the board (`docs/guides/phaser4-troubleshooting.md`): the canvas draws 2 pixels for each one of the window, `RENDER_SCALE`, and the interface written in the pixels of the window is scaled to match. Linear filtering alone was tried first and the product owner saw no improvement. All the reference images are regenerated; the text size does not change
- [x] Show the turn order on the board (`VIEW-13`, `UI-3`). Whether each name label of the first bullet shows the position of its player in the order, or only the zone of the player who plays next is marked, is decided with the product owner and written in a new `VIEW` rule. Decided on 2026-11-20: only the zone of the player who plays next is marked, `VIEW-51`

## Phase 11.4 — UX/UI: feedback and game feel

Started at: `e061b6f` · Finished at: `fe53ab1`

- [x] Implement the attack of `docs/specs/ui/effects/combat-attack.md` (`VIEW-4`), rewritten on 2026-11-14 together with `UI-5`, `UI-25` and `VIEW-17`, with the shadows and the size of the icon chosen on 2026-11-17. Remove the arrow, and regenerate the reference images of the arrow and of `attack-marks`. The product owner had chosen a small bounce for the lift, but the questionnaire did not offer them the option without it; the developer chose it without bounce (`VIEW-31`)
- [x] Implement the hit of `docs/specs/ui/effects/combat-hit.md` (`VIEW-5`), written on 2026-11-14, and the combat feedback of `docs/specs/ui/effects/combat-values.md` (`VIEW-6`) and `docs/specs/ui/effects/combat-death.md` (`VIEW-7`, `VIEW-18`, `VIEW-33`), with the death of a card and the death of a leader as two tiers above the hit. Check that no flash happens more than three times per second (WCAG 2.3.1)
- [x] Implement the reaction under the pointer of an own card that can attack of `docs/specs/ui/effects/cards-actionable.md` (`VIEW-37`), written on 2026-11-14. The cards that can only be moved (`BOARD-7`) have none, because almost every warrior can be moved on the turn of its owner
- [x] Implement the start size of 150% of the placement of the leaders of `docs/specs/ui/effects/game-placement.md` (`VIEW-12`) and the durations of the notices of `docs/specs/ui/components/game-notices.md` (`VIEW-15`), 250 ms in, 1000 ms still and 250 ms out, written on 2026-11-14, and their place, centered horizontally and vertically on the screen, chosen on 2026-11-17
- [x] Change the period of the pulse of the cyan frame of `docs/specs/ui/effects/game-pulses.md` (`VIEW-17`) from 1600 ms to 2400 ms, decided on 2026-11-14
- [x] Implement the elimination of `docs/specs/ui/effects/game-elimination.md` (`VIEW-11`), written on 2026-11-14: the veil that fades in, the notice "<name> eliminado" or "Has sido eliminado", and only the veil when it ends the game. The label "Eliminado" goes from 72 board units scaled by the perspective to 24 px on the screen, flat (decided on 2026-11-15). It needs first the fix of the gold pulse of the pending tasks, without which the elimination freezes. The animation starts with `PLAYER_DIE`, not when the zone is drawn: the board is drawn again right after the elimination
- [x] Implement the fades of the result of `docs/specs/ui/components/game-result.md` (`VIEW-23`), written on 2026-11-15: the veil in 800 ms, then the panel in 400 ms, and the countdown starting when the panel has faded in. Today the result appears at once and the countdown starts with it
- [x] Implement the change from the loading screen to the board of `docs/specs/ui/components/game-loading.md` (`VIEW-29`), written on 2026-11-15: the loading screen fades out in 400 ms and then the board fades in in 400 ms, gameplay stays disabled until it has faded in, and the placement of the leaders (`VIEW-12`) starts after it. The former rule had both fades at once, for 0.4 s
- [x] Implement the change of the background of the buttons of the HUD and of the confirmation dialog under the pointer of `docs/specs/ui/components/hud-buttons.md` (`VIEW-28`), written on 2026-11-15: 150 ms, slowing down at the end, when the pointer enters and when it leaves. Today it changes at once
- [x] Implement the opening and closing of the side panel of `docs/specs/ui/effects/cards-hover.md` (`VIEW-14`), written on 2026-11-14: today it appears and disappears at once
- [x] Implement the arrival of a dealt card in the hand of `docs/specs/ui/effects/hand-arrival.md` (`VIEW-8`), written on 2026-11-14
- [x] Implement the settle of a card in a slot of `docs/specs/ui/effects/cards-settle.md` (`VIEW-35`) and the equipment of `docs/specs/ui/effects/cards-equip.md` (`VIEW-36`), written on 2026-11-14, and the durations of the drag moved to the scale of `VIEW-30` in `docs/specs/ui/effects/cards-drag.md` (`VIEW-32`): 150 ms for the preview in a slot and for the hiding of the hand

## Phase 11.5 — UX/UI: visual language

Started at: `7003a07` · Finished at: `95b133b`

- [x] Write in `docs/specs/ui/readme.md` a table of the colors of the interface, with the name, the hexadecimal value and the meaning of each one, used by the board, the HUD, the notices, the side panel and the dialogs. No color has two meanings: today red is the slot a dragged card comes from (`VIEW-32`), a rival card that cannot be attacked (`VIEW-4`), the flash of a card that lost health (`VIEW-5`), the negative values (`VIEW-14`) and the eliminated zone (`VIEW-11`). The colors are decided with the product owner
- [x] Write in `docs/specs/ui/readme.md`, for every pair of marks that can be on the same slot at the same time, which one is drawn, or whether both are and how: the tint of the own zone (`VIEW-27`), the frame of a card that can attack (`VIEW-17`), the frame of the leader with the turn (`VIEW-20`), the frames of a dragged card (`VIEW-32`), the frames of a card under the pointer while attacking (`VIEW-4`) and the tint of an eliminated zone (`VIEW-11`). Today only `VIEW-17` and `VIEW-27` say it
- [x] Choose a typeface and the sizes of four levels of text (title, body, label and numbers) for the HUD, the notices, the side panel, the dialogs and the cards, and write them in `docs/specs/ui/readme.md`: every text of the reference images uses the same monospaced typewriter face. The typeface is decided with the product owner. A new font file is a new asset: ask before adding it
- [x] Review together the look of every effect of the game: the glow of the leader (`VIEW-20`), the veils (`VIEW-11`, `VIEW-23`), the notices (`VIEW-15`), the combat feedback (`VIEW-5` to `VIEW-7`) and the fades (`VIEW-29`), so that they use the colors of the first bullet and the durations and curves of `docs/specs/ui/motion-base.md` (`VIEW-30`, `VIEW-31`). Regenerate the reference images that change. Moved from Phase 11
- [x] Load the typeface of the interface and use it, with Consolas bold on the texts of the cards, and give the texts of `createText` the resolution of the canvas, as `docs/specs/ui/typography.md` says (`VIEW-54`, `VIEW-55`). Added on 2026-11-21 to the bullet of the typeface: Atkinson Hyperlegible, from the `@fontsource/atkinson-hyperlegible` package, a new dependency chosen by the product owner
- [x] Draw the values outside the cards in white with the icon of each value (`VIEW-56`). Added on 2026-11-21 to the first bullet: the labels had no icon, only a color, so the color could not be taken away without adding one

## Phase 11.6 — UX/UI: layout

Started at: `e0fbe4f` · Finished at: `29602444`

- [x] Write in `VIEW-24` the smallest supported window, decided with the product owner (1280 by 720 is proposed), and keep the HUD, the hand and the board from overlapping at any size from it up to 1920 by 1080. The reference image of `resize.spec.ts` at 1100 by 620 shows the end turn button over the edge of the table; whether that size has to work depends on the minimum chosen. Done on 2026-11-21: 1280 by 720 chosen (`VIEW-24`); checked with 2, 6 and 10 players, the HUD does not overlap the table, and the reference image of 1100 by 620 was replaced by one of 1280 by 720 and another with 10 players. The panel of the side card did not fit its height at that size, so its card and texts scale with the window (`VIEW-14`)
- [x] Decide with the product owner, and write in `VIEW-14`, whether the side panel ends above the HUD buttons or covers them while it is open: today the buttons are drawn over the panel. Done on 2026-11-21: the panel covers the HUD pieces of the canvas and is under the result, the button to leave and the dialog; the settings button, which is a DOM element, stays over it
- [x] Check whether the side panel (`VIEW-14`) covers the hovered card when it is in the zone of a rival on the right side (`VIEW-13`). If it does, write in `VIEW-14` that the panel is shown on the left side of the screen when the hovered card is in the right half of the screen, and implement it. Result on 2026-11-21: at the initial zoom, with 10 players, at 1920 by 1080 and at 1280 by 720, it does not cover it; with the board zoomed in or panned it does, because cards of the right side reach x from 1480 on and the panel starts at 1440. So the panel is on the left when the card is in the right half of the screen (`VIEW-14`), implemented in `TooltipLayout`
- [x] Check, at the smallest window of the first bullet and with 10 players, whether the expanded hand covers a slot of the own zone (`VIEW-16`). Record the result in this bullet, and if it does, fix it. Result on 2026-11-21: it does cover it, and not only at 10 players: at 1920 by 1080 it covers the lower part of the leader with 2 players and almost all of it with 10, and at 1280 by 720 with 10 players the leader and the front row. The product owner chose to accept it, because the hand is open only under the pointer and is fully hidden while a card is dragged (`VIEW-32`), so every slot where a card can go is seen; `VIEW-16` says it

## Phase 11.7 — UX/UI: two cameras

Started at: `1a289de1` · Finished at: `be66a080`

The board seen from above by default, and the tilted look of before as an option of the settings (`VIEW-57`, `UI-33`). Decided by the product owner on 2026-11-21, who asked for one interface with two implementations, so the change between them stays simple. It has two implementations from the start, so it is the case of `docs/guides/codestyle.md` for an interface, like `BattlefieldViewStrategy`. Done before the learnability phase, which was 11.7 and is now 11.8, by decision of the product owner on 2026-11-21: the reference images are regenerated once, and the legend of that phase is drawn over the default camera.

- [x] Put what differs between the cameras behind one strategy with two implementations, tilted and top-down, chosen by a dispatcher like that of `BattlefieldViewStrategy`: the projection of a point of the board (`ProjectionSystem`), the drawing of the table (`TableViewStrategy`), the framing of the camera (`resolveCameraConfiguration`) and whether a card is deformed to its slot (`VIEW-1`). The tilted implementation keeps the look of today, so this bullet changes no reference image
- [x] Add the top-down camera (`VIEW-57`): one scale for the whole board, the table as a rectangle with its border and without sides or legs, the cards flat and drawn without the Displacement filter and its buffer, and the whole table and the labels of its zones in view between the top edge of the screen and the hand at rest at every window from 1280 by 720 to 1920 by 1080 with 2 to 10 players (`VIEW-24`, `VIEW-49`)
- [x] Check in a browser test that the texts of a card of the board, with the top-down camera, are sharper after zooming in (`VIEW-57`). It needs no code of its own: without the buffer of the Displacement filter a text is drawn from its texture, of one texel for each unit of the card, and at the maximum zoom a unit of the card takes about 0.77 px of the canvas, so the texture is never enlarged. Measured on 2026-11-21 with a prototype
- [x] Fix the two browser tests that fail since before the removal of the card values, before the images are regenerated, so the regeneration starts from a green suite. `layouts.spec.ts`, "shows the side panel of a card of the top side": an `expect(...).toBe(false)` receives `true`, probably because Phase 11.6 changed the side the panel opens on (`VIEW-14`). `zoneLabels.spec.ts`, "draws no health bar for the zone of an eliminated player": the image differs from `zone-labels-eliminated.png` in 5437 pixels, only in the end turn and surrender buttons (`VIEW-43`)
- [x] Add the camera option to the settings screen, "Cenital" by default and kept in the browser, and apply a change at once, after the animations that are playing (`UI-33`, `VIEW-57`)
- [x] Move the points of the browser tests (`e2e/support/board.ts`) to the top-down camera, regenerate the reference images with the full suite, and keep one image of the tilted camera for 2, 6 and 10 players. A person approves the new images (`docs/roadmap/roadmap-test.md`, pending checks)

## Phase 11.8 — UX/UI: learnability

Started at: `d7db554a` · Finished at: `b80972b2`
Review 1: approved with observations at `6ca93f2a`

- [x] Add a help button to the HUD that opens a panel over the board with a legend of the marks of the board: each one with its color, its second signal (Phase 11.1) and its meaning. The panel closes with the same button, with Escape and with a click outside it. Gameplay is disabled while it is open, decided by the product owner on 2026-11-22, and the legend draws the second signals only while they are on (`UI-34`, `VIEW-58`). The button was replaced by the option "Ayuda" of the game menu on 2026-11-22 (`UI-36`, Phase 12)
- [x] Add to the panel of the previous bullet a summary of the rules, in a second section: the goal, the turn, placing a card, attacking, protection and elimination (`TURN-*`, `BOARD-*`, `PROT-*`, `ELIM-*`). The text is in Spanish, goes through the texts of `UI-2`, and was approved by the product owner on 2026-11-22 (`UI-35`)
- [x] Say in the side panel (`VIEW-14`) of an own card on the board, while the board being shown is the local player's turn, that it can attack this turn, from `attackAvailable` (`CON-15`): a card that cannot attack says nothing, as its click (`UI-25`), by decision of the product owner on 2026-11-22. The contract does not say why a card cannot attack, so the panel gives no reason (`VIEW-59`)

## Phase 11.9 — HUD and scenery systems

Started at: `7e4e2c40` · Finished at: `70c45999`
Review 1: changes requested at `83d2c4ce`
Review 2: changes requested at `7e70c078`
Accepted with observations by the product owner on 2026-11-24: the ceiling of two reviews was reached, the high findings of both were fixed and the integration was green. What stays open is in "Pending tasks" of `docs/roadmap/roadmap.md` and "Pending checks" of `docs/roadmap/roadmap-test.md`.

The systems that create the parts of the interface, `HudSystem` and `ScenerySystem`, and the named layers of the draw order (`.claude/skills/frontend-conventions/SKILL.md`, section 11; `VIEW-68`). Steps 1 to 6 are refactors: nothing changes on the screen. The other three bullets change it: the gear and help buttons drawn by Phaser (`VIEW-60`), the draw order of `VIEW-68`, and the HUD not drawn during the result (`VIEW-23`). The two effect layers of the battlefield (`FX-23`) are not created in this phase: they are Post-MVP, and are created with the first effect of the battlefield (decided by the product owner on 2026-11-22). The points found reviewing the phase before starting it were decided by the product owner on 2026-11-23.

- [x] HUD and scenery systems (`.claude/skills/frontend-conventions/SKILL.md`, section 11), step 1: separate the tint of the own zone (`VIEW-27`) from the background of the slot, into a mark of its own drawn as one more child of `ZoneSlotView`, so it can become a mark of `HudSystem`. Today `ZoneSlotView.setBackgroundColor` paints it into `backgroundGraphics`, with the board. A refactor: nothing changes on the screen
- [x] HUD and scenery systems, step 2: create `SkinnedPart` and `HudSystem` (`core/HudSystem.ts`) with the pieces of `game/hud/HudPieces.ts` as its methods (`createButton`, `createPanel`, `createText`, `createFocusFrame`), each one with its options, the single parts `getTurnPanel` and `getSpectatorLabel`, `createResult`, the role of a part and the values of the active skin a view reads (`accentColor`, `accentAlpha`, `buttonFill`, `panelBackground`). The accents of section 11 include `NEXT_PLAYER`, the gold of the player who plays next (`VIEW-51`, today the `PaletteColor` `ZONE_NEXT_LABEL` of `game/zone/ZoneLabelsView.ts`), and `SPECTATING`, the grey of the label of a spectator (`VIEW-28`, today the `HUD_SPECTATOR_TEXT` of the `LABEL` level of `game/hud/HudSkin.ts`). Make `GameHudView`, `ZoneLabelsView`, `GameResultView`, `GameScene.showRejection` and the notices of `core/visual_effects/TurnNotices.ts` ask it for their pieces, and make the pulse of the end turn button (`VIEW-38`) and the change of a button under the pointer read the colors of the active skin at every step. `scenes/GameLoad.ts` creates its texts with a style of its own, outside `HudSystem`, because the loading screen is not part of the HUD (`VIEW-62`). The health bar, the veil of the confirmation dialog and the veil of the result keep the colors of `Palette` (the `[OPEN]` of "Creating" in section 11). Test `SkinnedPart` (style with its role, hidden, forgotten when destroyed) and that a single part is the same instance on every call and is created again after it is destroyed. A refactor: nothing changes on the screen
- [x] Draw the gear button and the help button of the game screen in Phaser (`VIEW-60`, `VIEW-61`), after step 2, and take `frontend/src/views/SettingsButton.vue` and `frontend/src/views/HelpButton.vue` off the game screen, where the two buttons of Phaser take their place. The gear is `HudSystem.getMenuButton`, with the gear of today: the path of `SettingsButton.vue` becomes an image file of the frontend, a new asset approved by the product owner on 2026-11-23, and a button of `HudSystem` shows a text or an icon. The help button is `HudSystem.createButton` with the text "?". Both are squares as high as the other buttons of the HUD (`VIEW-61`: 38 px on the screen at 1920 by 1080), with square corners and no border, `HUD_MARGIN` (24 px) from the top edge; the gear is `HUD_MARGIN` from the right edge and the help button 12 px to its left. Until the game menu exists (Phase 12, `UI-36`), the gear opens the settings screen (`UI-33`) and the help button the help panel (`UI-34`), as the buttons they replace do today, through `core/SettingsSystem.ts` (`togglePanel`, `toggleHelp`). The settings button stays in the main menu until Phase 12 replaces it with the option "Ajustes" (`UI-33`). Until Phase 12, Tab does not reach the two buttons, which are drawn in the canvas, so the settings screen and the help panel cannot be opened with the keyboard on the game screen: accepted by the product owner on 2026-11-23. While the settings screen or the help panel is open, the two buttons are under its veil (`VIEW-68`) and cannot be pressed, so the other panel is not opened from an open one and the gear does not close the settings screen, as the buttons of today do: accepted by the product owner on 2026-11-23. Decided by the product owner on 2026-11-22 and 2026-11-23. Change the browser tests that find the two buttons by their role (`e2e/settings.spec.ts`, `e2e/help.spec.ts`), remove the one that opens the settings from the open help panel ("closes when the settings open" of `e2e/help.spec.ts`), since `test/core/SettingsSystem.test.ts` already tests that opening one closes the other, and regenerate locally the reference images that show them
- [x] HUD and scenery systems, step 3: make the side panel of a card (`game/cards/tooltip/GlobalCardTooltipView.ts`) ask `HudSystem.getCardSidePanel` for its panel and its texts, which today it creates with its own `createText` and the colors of `Palette`. Its background and its shadow keep the colors of `Palette` (the `[OPEN]` of "Creating" in section 11). A refactor: nothing changes on the screen
- [x] HUD and scenery systems, step 4: add the marks of `VIEW-58` to `HudSkin` and draw them with `HudSystem.createMark`, which reads the second signal (`VIEW-39`) from `EffectSettings`; the slot gives each mark its corners. Today they are drawn in `game/zone/ZoneSlotView.ts` with `Graphics`, the static functions of `game/zone/ZoneSlotViewRenderer.ts` and the colors of `Palette`, and the veils of an eliminated zone are kept in `ZoneView.eliminatedMarks`. The samples of the legend of the help panel are not parts of `HudSystem`: the help panel is of Vue and draws them as `<svg>` (`frontend/src/views/HelpPanel.vue`, `game/hud/HelpLegendLayout.ts`), with the default look (`VIEW-58`, `FX-10`). They keep being drawn there, and take their shapes and sizes from the same source as the marks of `createMark` (`game/zone/SlotMarkLayout.ts`, which `HelpLegendLayout.ts` already uses for some of them), so the legend draws each mark as the board does. Decided by the product owner on 2026-11-23. Test that drawing the board several times leaves `HudSystem` with as many parts as one drawing creates. A refactor: nothing changes on the screen
- [x] HUD and scenery systems, step 5: create `ScenerySystem` (`core/ScenerySystem.ts`) and draw the battlefield with `createBattlefield`, in the order of `VIEW-68`: its surroundings, which today are the `background-image` of `html` and `body` in `App.vue` and are drawn in Phaser from then on, fixed on the screen as today, because the surroundings of the default skin are fixed on the screen (`VIEW-68`, `FX-10`), while the menus keep the background of the page; the darkening of the accessible mode (`VIEW-45`), which today is the background color of the camera in `GameScene.init`; and the table with its sides and its legs (`VIEW-57`). The image of the surroundings is loaded when the game starts, in `scenes/Preloader.ts`, so this step does not wait for the pending task about `GameLoad.ts`. Take the skin out of the domain (`FX-12`): `domain/BattlefieldSkin.ts` moves to `game/battlefield/BattlefieldSkin.ts`, in the views of the battlefield as `game/hud/HudSkin.ts` is in those of the HUD, and `ScenerySystem` holds the default one; the `skin` of `domain/Battlefield` and the `DEFAULT_SKIN` that `api/dtos/GameDto.ts` gives it are removed. `battlefieldType`, the mode of the board, moves from `domain/BattlefieldSkin` to `domain/Battlefield` with the value it has today and keeps picking `BattlefieldViewStrategy`. Test that drawing the board several times leaves `ScenerySystem` with as many parts as one drawing creates. A refactor: nothing changes on the screen, also in the menus, which keep the background of the page: the reference images of the browser tests do not change
- [x] HUD and scenery systems, step 6: replace with the named layers of the draw order of `VIEW-68` (`docs/specs/ui/draw-order.md`) and `.claude/skills/frontend-conventions/SKILL.md`, section 11, every depth of what is seen today: those of `core/Constants.ts` (`HUD_DEPTH`, `TOOLTIP_DEPTH`, `GAME_RESULT_DEPTH`, `LEAVE_BUTTON_DEPTH`, `CONFIRM_DIALOG_DEPTH`, `REJECTION_MESSAGE_DEPTH`, `TURN_NOTICE_DEPTH`, `DAMAGE_TEXT_DEPTH`, `HAND_ARRIVAL_DEPTH_BOOST`), the `-10000` of `BattlefieldView`, the `499` of `HandView` and the depth it gives each card of the hand, and the `9000` of a dragged card (`core/visual_effects/CardAnimations.ts`). The depths of `game/perspectives/CardActionPerspective.ts` and `game/perspectives/overlays/CalmTargetingOverlay.ts`, only used by Post-MVP effects, are left until those effects are built, and no layer is created for the effect layers of the battlefield (`FX-23`). Keep the order of today ("Layers" in section 11): the button to leave and the confirmation dialog over the result, the notices and the message of a rejected action over the confirmation dialog, the texts of combat over the hand, and the dragged card over the board and the hand and under the texts of combat (`VIEW-68`). The object under the pointer follows the layers, so what is seen on top is what is clicked: `InteractiveObjectManager.getTopGameObjectAtCursor` (`core/interactions/InteractiveObjectManager.ts`) compares the `depth` of the objects, which stops telling which is on top when each layer has depths of its own. Check first what the `Layer` of Phaser 4 allows with containers, with the input of the pointer across layers (`InteractiveObjectManager` and the buttons of the HUD), with the scroll factor and with `HandView` following the camera, and write what is found in `docs/guides/phaser4-troubleshooting.md`. If `Layer` does not fit, stop and ask the product owner before choosing another way. A refactor: nothing changes on the screen
- [x] HUD and scenery systems, step 7: apply the three changes of `VIEW-68` to the layers of step 6: the result over every layer of the canvas, the confirmation dialog over the notices and the message of a rejected action, and the hand under the HUD fixed on the screen, so the buttons of the HUD can always be pressed. By depth the hand is already drawn under the HUD today (`499` against `HUD_DEPTH`, `15000`), so check first whether the pointer reaches a button of the HUD over a card of the hand. Update the tests and regenerate locally the reference images that show them
- [x] Hide the whole HUD when the veil of the result starts (`VIEW-23`, `VIEW-62`), after the steps 2 to 7 of the HUD and scenery systems and the gear and help buttons. Seen by the product owner on 2026-11-22: today the HUD is still drawn during the result, since nothing hides it when `GameScene` creates `GameResultView`. After step 7 the result is over every layer of the canvas, so what is left is that the HUD is still drawn under its veil, at 70% (`GAME_RESULT_VEIL_ALPHA`), and that the confirmation dialog still takes the keys. `GameResultView` calls `HudSystem.hide()` (`.claude/skills/frontend-conventions/SKILL.md`, section 11) when the veil starts, which hides the gear and help buttons too, and `GameScene` calls `HudSystem.show()` when it is created, so the HUD hidden by the result of a game is shown in the next one. When the veil starts, the confirmation dialog closes without being answered (`VIEW-23`), since a hidden dialog would still take the keys, and the settings screen and the help panel, of Vue (`frontend/src/views/SettingsPanel.vue`, `frontend/src/views/HelpPanel.vue`), close too, through `core/SettingsSystem.ts` (`closePanel`, `closeHelp`). The health bar of a leader (`VIEW-50`) and the background and the shadow of the side panel of a card (`VIEW-14`) stay drawn by their views in this phase, outside `HudSystem` (the `[OPEN]` of "Creating" in section 11), so they are still seen under the veil: decided by the product owner on 2026-11-23, and they are hidden when their piece is decided (Pending tasks). Test that the HUD is hidden from the start of the veil, with the confirmation dialog and the panels of Vue closed (the scenario "No buttons during the result" of `VIEW-23`), and that the HUD is shown again in the next game

## Phase 12.1 — Lobby: backend

Started at: `ec61b786` · Finished at: `0c2fed12`
Review 1: changes requested at `004c98dd`
Review 2: approved with observations at `860afd85`
Accepted with observations by the product owner on 2026-11-29: `UserService.rename` checks the party and renames without a common lock, and a `POST /party` with an explicit `"gameMode": null` answers a 500 (`CON-35` and `CON-37` do not define it)

The backend of users and parties, which the screens of Phase 12.3 need. Split from Phase 12 by the product owner on 2026-11-29.

- [x] Users: check the backend against `USER-*` and implement the differences: the default name (`USER-2`), the name rules with the name stored trimmed (`USER-4`), deleting the user when the session expires (`USER-7`), and the name change rejected inside a party with `exception.user.in_party` (`USER-3`, decided by the product owner on 2026-11-29). Fix `WebUserController.setAccount`, which saves a clone of the session user over the stored one, so the user loses their sockets and stops receiving events, and ignore the `id` of the body (`CON-35`). Split from one bullet by the product owner on 2026-11-29
- [x] Parties and loading: check the backend against `PARTY-*` and `LOAD-*` and implement the differences: the default capacity of 4 (`Party` uses 5) and its range, the capacity below the members rejected with `max_users_out_of_range` (`PARTY-2`), the minimum to start (`PARTY-9`), rejecting a start or a configuration change on a locked party (`PARTY-3`, `PARTY-9`), the result time counted as locked (`LOAD-1`), the owner succession (`PARTY-7`) and `exception.party.user_not_in_party` (`PARTY-6`). Send `gameMode` in `PartyDto`: `ModelMapper.toPartyDto` never sets it (`PARTY-3`). Keep the members in the order they joined (`CON-38`): today `Party` keeps them in a `HashMap`, so the owner can be last. The name of the party is in its own bullet below. Split from one bullet by the product owner on 2026-11-29
- [x] Requests without a required field: a `PUT /party/{partyCode}` without `gameMode` or `maxUsers` rejected with `exception.request.malformed` instead of the 500 it gets today (`CON-35`, `CON-37`), and a `PUT /user` without `username` rejected with `exception.request.malformed` (`CON-37`). Split from one bullet by the product owner on 2026-11-29
- [x] Name the party after its owner (`PARTY-11`): today `ModelMapper` sends `Party of <name>`, and it must send only the current name of the owner. The client shows it with a text of its own in Phase 12.3. Decided by the product owner on 2026-11-24

## Phase 12.2 — Keyboard and game menu

The keyboard of the whole frontend and the **game menu**, the one that Escape opens during a game (`UI-36`). Split from Phase 12 by the product owner on 2026-11-29.

Started at: `cf0d4225` · Finished at: `77474010`
Review 1: changes requested at `f8178c98`
Review 2: changes requested at `e96b6cff`
Closed by the product owner on 2026-11-29 without a third round, as the ceiling of two reviews asks: the fixes of review 2 (`77474010`) were not reviewed again.

- [x] Add `KeyboardSystem` to `core/`, the only listener of the keyboard of the frontend, before the game menu (`UI-36`) of the bullet below. Decided by the product owner on 2026-11-29, over Phaser handling Escape on the game screen and over an event bus that every piece hears, because with the bus one Escape would close a panel and open the menu.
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
- [x] Make the two sections of the help panel scroll with the keyboard (`UI-34`): in `frontend/src/views/HelpPanel.vue` the scroll area has no `tabindex` and `frontend/src/views/FocusTrap.ts` only focuses buttons, so Tab does not reach it. Do it with `KeyboardSystem` above, whose focusable elements include `[tabindex]`. Add a browser test in `e2e/help.spec.ts` that scrolls a section with the keyboard. Moved from the pending tasks by the product owner on 2026-11-24
- [x] Game menu: Escape and the gear button drawn in Phase 11.9 open it, with "Reanudar", "Ajustes" and "Ayuda", the gear stops opening the settings screen directly, and the help button that Phase 11.9 draws in Phaser is removed from the game screen (`UI-36`, `VIEW-60`, `VIEW-61`). Remove then the notes "Until Phase 12.2" of `UI-33`, `UI-34`, `VIEW-58`, `VIEW-60` and `VIEW-62`, and the help button "until Phase 12.2" of the tree of `.claude/skills/frontend-conventions/SKILL.md`, section 11; the note "Until Phase 12.3" of `UI-33`, about the main menu, goes with the option "Ajustes" of the main menu in Phase 12.3. Escape follows the order of `UI-36`, cancels a drag and opens the menu (`VIEW-32`), and does nothing during the result, where no part of the HUD is drawn (`VIEW-23`, `UI-8`). The help panel and the settings screen close to the game. Escape reaches the menu as a layer of `KeyboardSystem` (bullet above), and outside the game screen it does nothing (`UI-33`). The texts of `UI-36` were approved by the product owner on 2026-11-22. Update the tests and regenerate locally the reference images that show the help button
- [x] Change the focus of the confirmation dialog (`UI-32`, `VIEW-42`) to the blinking underline of the game menu (`VIEW-60`), without the arrow, and replace the white frame. Decided by the product owner on 2026-11-22; do it with the game menu bullet above. The underline of the dialog follows the skin of the HUD, as the rest of the dialog (`FX-10`), decided by the product owner on 2026-11-24. Update first `VIEW-42` and `UI-32`, the section Skins of `VIEW-60`, which says that only the options of the menu are drawn this way, and the list of `UI-30` of what does not pulse with reduced motion. Whether the dialog has the gold wait of 400 ms of `VIEW-60`, and the thickness and the distance of the underline in board units, are decided with the product owner when `VIEW-42` is updated

## Phase 12.3 — Main menu, party list, party screen and settings

The screens before a game: the **main menu** (`UI-1`), not the game menu of Phase 12.2, the party list, the party screen and the settings screen. It needs Phase 12.1 for the server and Phase 12.2 for the keyboard. Split from Phase 12 by the product owner on 2026-11-29.

Started at: `e8453c2d` · Finished at: `451caac1`
Review 1: changes requested at `1b9d4ae1`
Review 2: approved with observations at `e12cfba7`

- [x] Decide with the product owner, and write in `UI-32` and `UI-15`, before the other bullets of this phase: what is shown when a notice opens while another one is open, for example the kick of `PARTY-12` over the lost connection of `UI-9` (one over the other, one after the other, or the new one replacing the old one); and whether the confirmations of the party screen, to leave and to kick (`UI-15`), which Vue draws, look and work with the keyboard as the confirmation dialog of the game (`UI-32`, `VIEW-42`). Recorded by the product owner on 2026-11-29
- [x] Write in `UI-14` and `UI-19` the text that shows the name of a party, "Partida de <name>" (`PARTY-11`, `UI-2`), and show it in the party list and the party screen. Decided by the product owner on 2026-11-24
- [x] Write with the product owner the look of the main menu, the party list, the party screen and the settings screen, one file each in `docs/specs/ui/components/`, with their rows in `docs/index.md`, before the bullets of this phase that build them: which the options of the main menu aligned to the left are and how they are drawn, since `VIEW-60` says that only the options of the game menu have its arrow and underline. Decided by the product owner on 2026-11-24. Write them from the images of `docs/mockups/`, approved on 2026-11-29, with the texts of the tab "Controles" (`UI-33`). The rules the images contradicted were changed on 2026-11-29: `VIEW-60`, `UI-13`, `UI-14`, `UI-18`, `UI-32`, `UI-33` and `PARTY-12`
- [x] Party list: a screen of its own, opened from the main menu, with a button to go back to it, loaded when it opens and with a refresh button, with the members out of the capacity, the join button disabled for a full party, and a rejected join shown as a message below the list that reloads it, and the field to join with the party code below the list, aligned to the right, with its failures below it (`UI-1`, `UI-14`, `UI-17`, `UI-18`)
- [x] Lobby: listing, owner controls, kicking, configuration (`PARTY-*`, `UI-23`), and the notice with "Aceptar" for a kicked user (`PARTY-12`, `UI-32`); leaving is already in Phase 2.5. Leaving and kicking ask for confirmation (`UI-15`)
- [x] Show a rejected start as a message below the start button (`UI-20`), and disable kicking and the configuration while the party is locked, keeping leaving enabled (`UI-16`)
- [x] Name of the user: the main menu shows "Jugando como <name>", and the name is changed in the tab "Perfil" of the settings screen, saved with `PUT /user` by "Guardar" or Enter, with a rejected name shown below the field, and disabled inside a party with its text (`USER-3`, `UI-13`)
- [x] Settings screen in full screen, on the main menu and on the game screen, with the tabs "Perfil", "Gráficos", "Controles" and "Créditos" on its left, opening on "Perfil", and the X in its top right corner (`UI-33`). "Gráficos" holds the camera and the dimming, "Controles" lists the keys to be read only, from the table of keys of `KeyboardSystem` (Phase 12.2), and "Créditos" waits for the text of the product owner (the `[OPEN]` of `UI-33`). The option "Atenuar el resto al atacar" of "Gráficos" is not built here: it is the pending task that adds it with its effect (Pending tasks). Decided by the product owner on 2026-11-29. The texts `ui.keys.*` that the table of keys of `KeyboardSystem` points at (`frontend/src/core/KeyboardSystem.ts`) are written with the tab and wait for the approval of the product owner (Pending checks of `docs/roadmap/roadmap-test.md`)
- [x] Replace the settings button of the main menu with the option "Ajustes", one of the options of the main menu aligned to the left, and remove `frontend/src/views/SettingsButton.vue` (`UI-33`). Show a failure of creating a party as a notice with "Aceptar" (`UI-18`). Remove then the note "Until Phase 12.3" of `UI-33`. Decided by the product owner on 2026-11-22
- [x] Style the main menu and the party screen, which use the default controls of the browser, as the files of the bullet that writes their look say, with `docs/mockups/` as the visual reference, and show the members with the owner first and the others in the order they joined (`UI-19`, `CON-38`), which the server keeps from Phase 12.1

## Phase 13 — Testing

Started at: `dcbc7e8` · Finished at: `ecf60b6`

Cross-cutting tests are in `docs/roadmap/roadmap-test.md`.

- [x] Complete T13 of `docs/roadmap/roadmap-test.md`. It also fixed a bug that the test of a rejected card found: the card did not come back to the hand after the server rejected its `PUT_ACTION` (`UI-6`)

## Phase 14 — AI

The AI is rethought around an LLM, starting from nothing. The current implementation is removed in Phase 2. Its rules are in `docs/specs/ai.md`. Split in two by the product owner on 2026-12-04: the AI in the party (14.1), and the AI playing (14.2).

## Phase 14.1 — AI: in the party

Started at: `8de140cc` · Finished at: `cb94a7ca`
Review 1: changes requested at `b6203981`
Review 2: changes requested at `e2d0ec4a`. The product owner decided on 2026-12-07 to fix its findings and close the phase without a third round, and accepted the convention of the braces of the arrow functions (`.claude/skills/frontend-conventions/SKILL.md`), which the phase added outside its bullets. Its findings were fixed in `7beaa0c2` and `cb94a7ca`

- [x] Discuss the specifications of the LLM model (`docs/specs/ai.md`, decided by the product owner on 2026-12-02)
- [x] Decide with the product owner, from an image of the party screen, whether the row of an AI has a mark (the `[OPEN]` of `VIEW-71`). The button "Añadir IA" goes with the configuration controls, decided on 2026-12-04
- [x] Backend: the AIs as members of a party (`AI-1` to `AI-5`, `PARTY-7`, `PARTY-8`), with `UserDto.ai`, `PartyDto.aiAvailable`, `POST /party/{partyCode}/ai`, `exception.party.ai_unavailable`, `crm.ai.enabled` and `crm.ai.model` (`AI-6`, `CON-35`, `CON-38`). If the code needs a common abstraction of a user and an AI, ask first (`docs/constitution.md`, section 4)
- [x] Backend: the AI as a player of the game: it confirms the load at once (`AI-13`), and the game and its party are removed when no person is left (`AI-17`). Until Phase 14.2 the AI asks no model: the server passes its turn, as in `AI-15`, `crm.ai.action-delay` after the turn starts (`AI-16`), on a scheduled task that takes the lock of the game and passes only if the AI still has that turn. Decided by the product owner on 2026-12-04: passing in the thread of the event of the turn chains the turns without end when only AIs are alive and a person watches, and overflows the stack
- [x] Frontend: `UserDto.ai` and `PartyDto.aiAvailable`, the button "Añadir IA" of the party screen and the text of `exception.party.ai_unavailable` (`UI-23`, `VIEW-71`)

## Pending tasks done

Tasks of the "Pending tasks" section of `docs/roadmap/roadmap.md` that were finished, moved here on 2026-12-02.

- [x] Resolve the apparent `ActionMapper.toPlayerCode()` recursion bug
- [x] Decide what to do with `GameBehaviorIntegrationTest`: kept as it is, abstract and with no subclass. The test of T5 of `docs/roadmap/roadmap-test.md` does not use it, because it needs the real services. `GameEventWatcher`, `GameEventDebuger`, `PartyPopulator`, `UserPopulator` and `PersistenceTestConfiguration` are only referenced among themselves
- [x] Stop the pulse of the gold frame when its slot is destroyed (`VIEW-20`): `ZoneSlotView.preDestroy` only removes the listener of `pulseReadyMark`, so `pulseTurnGlow` keeps running on `UPDATE` and reads `this.scene.time` of a destroyed slot. Found on 2026-11-14 recording the elimination of a rival in a game of three without reduced motion: the error `Cannot read properties of undefined (reading 'time')` repeats on every frame, the animations freeze, the zone never shows its veil (`VIEW-11`) and gameplay stays disabled (`UI-4`). The browser tests run with `reducedMotion: 'reduce'`, which skips the read of the clock, so none catches it: add one without reduced motion. `showReadyMark` also removes the listener of `pulseTurnGlow`, which stops the gold pulse of a leader that can attack
- [x] Replace `IllegalAccessException` in `PlayerUsecase` with an `AccessDeniedException` that extends `UsecaseException`
- [x] Mark `VIEW-9` as **[Post-MVP]** and add sounds and cursor animations to `SCOPE-4`
- [x] State in `PARTY-5` that the party screen shows its code to be copied, and that its format is up to the server
- [x] State in `docs/specs/interface.md` that the party list is loaded when its screen opens and with a refresh button (`PARTY-4`)
- [x] State in `UI-13` that the interface does not offer renaming inside a party, although the server accepts it (`USER-3`). Since 2026-11-29 the server rejects it too, with `exception.user.in_party` (Phase 12.1)
- [x] State in `SPEC-3` and `UI-8` that a spectator has a leave button, as an exception to the disabled interaction, and stops receiving the events of the game after leaving
- [x] State in `docs/specs/interface.md` that surrendering asks for confirmation (`ELIM-2`)
- [x] State in `USER-4` that spaces are trimmed before validating the length, and in `USER-2` that the default name follows `USER-4`

## Phase 14.2 — AI: playing

Started at: `00e7d7d1` · Finished at: `84cedd83`
Review 1: changes requested at `1b09f57a`
Review 2: changes requested at `86d7d183`. The product owner decided on 2026-12-12 to fix its findings and close the phase without a third round, and accepted as observations that `AiMapper.findFirstChoice` returns `null`, a line of only spaces in `AiSettings`, the `info` log of a discarded answer, builder chains on one line in the tests of the AI and the literal `3` of `ZoneTest`

Outside its bullets, the product owner approved `spring-boot-starter-webflux` for the client of the model (`AiClient`, the bullet of the chat API), and asked for the agent that plays and records a game against the AI (`.claude/agents/game-player.md`), which played the games of 2026-12-12.

- [x] Backend: the trimmed state and the menu of valid values (`AI-8`, `AI-9`), with a test of every kind of action of the menu: each combination it offers is accepted by the server
- [x] Backend: the AI in the game, against a fake model in the tests: the turn one action at a time without surrendering (`AI-14`), the turn passed on a failure, a timeout, an answer that cannot be read or a rejected action (`AI-15`), the late answer discarded (`AI-15`), the minimum time between actions (`AI-16`) and the log of the answers (`AI-12`). Waiting for the model never holds the lock of the game (`docs/constitution.md`, section 9)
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
- [x] Backend: the client of the chat API compatible with OpenAI, with the answer constrained to the menu (`AI-6`, `AI-10`), and the instructions in English (`AI-11`). A new dependency is asked first. Its tests use a local double, never the network (`docs/constitution.md`, section 11). A person checks that Ollama and llama.cpp constrain the answer the same way through that API, and records it in the "Pending checks" of `docs/roadmap/roadmap-test.md` if it is not done in the phase
- [x] With the product owner and `gemma4:12b-it-q4_K_M`, served by Ollama, in real games: review the instructions (`AI-11`) and set `crm.ai.action-delay` (`AI-16`). Done on 2026-12-12: the product owner kept the delay at 1 second, and the change the instructions need is a fix of the "MVP pre-delivery"

## Phase 16 — Simplification of the backend

Planned with the product owner on 2026-12-07, weighing each change with the long-term maintainability of `docs/constitution.md`, section 2. It starts after Phase 14.2 is closed, because its refactor commit moves `PlayerActionFacade` to `usecase` with one door, `perform(ActionContextTemplate)`, with the `ActionType` inside the template, and the action bullet of this phase builds on it. The bullet of the creation of games goes before the bullet of Phase 15 that makes the events only an output. The changes to `docs/constitution.md` are asked first (`CLAUDE.md`).

Started at: `22a9ac5c` · Finished at: `d4a00948`
Review 1: approved with observations at `e1c9ef76`. Its observations were fixed in `0ea05ed1` and the two commits after it
Corrected on 2026-12-25, after its closing: the product owner had asked to check the deck (`DECK-4`) when a party is created, and the second bullet did it when the server starts. `Party.createWithDeck` checks it now, and the server starts with any deck

- [x] The party holds its deck (`Party.getDeck()`). In the MVP it is the single deck of the server (`DECK-1`), given to the party where it is created (`UserService`, `new Party(user, gameMode)`)
- [x] The server checks its deck when it loads it (`DECK-4`): `MemoryCardRepositoryPopulator` (or `AbstractCardRepositoryPopulator`, whichever loads the cards) fails the start of the server when the loaded deck has no leader, logging the reason. The check of `ClassicGameModeFactory.createGame` goes away, so starting a game no longer returns `exception.party.deck_without_leader`. The key and its text in `frontend/src/core/Texts.ts` stay until choosing or uploading a deck is specified (`VAR-3`). Tests: loading a deck without leaders fails; creating a game with any deck does not check it
- [x] Create the games from a `GameModeStrategy` registered by mode. `GameFactory` keeps a `Map<GameMode, Function<Party, GameModeStrategy>>` filled with `register(GameMode, Function<Party, GameModeStrategy>)`. `createGame(party)` checks the mode of the party with `containsKey` and throws `NotFoundException.gameModeNotFound()` when it is not registered; otherwise it creates the strategy, the game with `new Game(strategy)`, saves it and returns it. `GameModeConfiguration` declares the bean `GameFactory` and registers `GameModes.CLASSIC` with a method that creates a `ClassicModeStrategy(party)` and gives it the `EventPublisher`. `GameService` receives the bean in its constructor. `ClassicModeStrategy` reads the deck with `party.getDeck()`. `GameModeStrategy.createEventPublisher()` loses its parameter `Game`, and `Game` loses its field `strategy`, which only its constructor read. Remove `GameModeFactory`, `ClassicGameModeFactory`, the two constructors and the method `registre` of today's `GameFactory`, and the bean `availableGameModes` of `GeneralConfiguration`, which nobody injects. Tests: `GameFactoryTest` replaces `ClassicGameModeFactoryTest` (a registered mode creates and saves the game; a mode that is not registered throws); `GameBuilder`, `DummyGameStrategy` and `MonitoredGameStrategy` only adapt to `createEventPublisher()`
- [x] Build the context of an action from the game that the caller already loaded and locked: the door of the facade becomes `perform(Game, ActionContextTemplate)`, and the facade finds the cards in `CardRepository`. Today the game is loaded twice, and the lock is held on the first instance while the action runs on the second, which is only correct while the memory repository returns the same object. Remove `ActionContextFactory`, `PersistenceActionContextFactory` with its bean of `PersistenceConfiguration`, and the interface `ActionContext`: `MutableActionContext` becomes the class `ActionContext`. Tests: the action runs on the game the caller locked; `CustomActionContext` is replaced by an `ActionContext` filled with its setters
- [x] Move the classes of `services/` (`GameService`, `PartyService`, `PartyOwnerService`, `PartyEventService`, `UserService`, `DisconnectedUserCleaner` and `services/exception`) to `usecase/`, in a commit that only moves them. They keep the suffix `Service` (decided by the product owner on 2026-12-07)
- [x] Update the documents of the phase: `docs/constitution.md`, section 4 (`GameModeFactory` in the list of the extension points, and the package `services`), and `.claude/skills/backend-conventions/SKILL.md` (in section 1 the architecture, the table of packages, the new player action and the new game mode; in section 5 the example of `ClassicGameModeFactory`), and any other document that names a removed class

## Phase 15 — Sending of the events

Started at: `857fc38a` · Finished at: `00f27537`
Review 1: approved with observations at `ec8f1265`. Its observations were fixed in `16069eb9` and `00f27537`, except two older than the phase that the product owner accepted on 2026-12-25 and are in "Pending tasks" of `docs/roadmap/roadmap.md`

Planned with the product owner on 2026-12-07, starting from the removal of `MappedEvent`. Today `SpringEventPublisher` maps each event for each player into a `MappedEvent`, and `GameEventMulticaster` sends it on a cached thread pool, so the events can arrive out of order (`docs/roadmap/decisions.md`, "Event order"; `CON-12`). The classic mode also advances the game by reacting to its own events (`ClassicEventDispatcher`), which forces the order of `EventListenerOrder` (send before react) and the mapping before the reactions (`CON-32`). The phase sends the events in publication order and makes the events only an output of the game. The changes to `docs/constitution.md` and `docs/roadmap/decisions.md` are asked first (`CLAUDE.md`).

- [x] Find out whether `SocketIOClient.sendEvent` of `netty-socketio` 2.0.12 blocks the thread that calls it, with the websocket and with the polling transport. Read it in `netty-socketio-2.0.12-sources.jar` of the local Maven repository and write in this bullet the chain of calls down to the write of Netty, with the class and the method of each step. It blocks if a step waits for the write to finish (a `sync()`, `await()` or `get()` on its future) or for a lock that is held while the network is written. It does not block if the packet is only queued or written with `writeAndFlush` without waiting. The person confirms the answer before the next bullet starts. **It does not block**, confirmed by the product owner on 2026-12-25. With both transports the chain is `NamespaceClient.sendEvent` → `NamespaceClient.send` → `ClientHead.send`, which adds the packet to `TransportState.packetsQueue` (a `ConcurrentLinkedQueue`) → `ClientHead.sendPackets` → `Channel.writeAndFlush` → `AbstractChannelHandlerContext.write` of Netty 4.1.118, which leaves a `WriteTask` in the event loop of the channel and returns. No step waits for a future or takes a lock. Later, in the event loop, `EncoderHandler.write` takes the packets out of the queue in order and writes them: `handleWebsocket` with the websocket, `handleHTTP` with polling. With polling and no request open, `ClientHead.send` returns after queueing, and `ClientHead.bindChannel` writes the queue when the next request arrives. When a socket goes from polling to the websocket, `ClientHead.upgradeCurrentTransport` gives the same queue to the new transport, so the order is kept
- [x] If `sendEvent` does not block: in `SpringEventPublisher.publish`, assign the sequence, map the event for each player and send it in the same thread, and then publish the `Event` for the reactions. If it blocks: the same, but the sending of the mapped events goes to an executor of a single thread (`Executors.newSingleThreadExecutor()`), a bean of `GeneralConfiguration`, so the game does not wait for the network and the events still leave in publication order. In both cases remove `MappedEvent`, `GameEventController`, `GameEventMulticaster` with its cached thread pool and `EventListenerOrder.SEND`. A failure to send to one player is logged by `CommunicationClient` and reaches neither the action nor the sending to the other players. Tests: the clients receive the events in publication order, including the ones published by a reaction; `PLAYER_PASS_TURN` names the player who passed and not the next one (`CON-32`); a failure to send to one player does not stop the others. Done without the executor, because it does not block. `GameService.loadPartyGame` also locks the game now, because its first two events were published without the lock and could cross with the confirmation of a player
- [x] Find out whether the client can simplify its queue (`CON-12`, `GameEventQueue`) now that the events of a socket arrive in publication order, and propose it to the product owner, who decides. A gap can still happen when a socket is bound while an event is published (`CON-11`, `CON-23`), so the answer says what the wait for a missing event still covers. The pending task of the 10 seconds wait (`CON-12`) is decided together with this. The wait only covered an event published while a socket was being bound: the snapshot was built without the lock of the game, so an event could arrive before it or be half reflected in it. The product owner chose on 2026-12-25 to simplify: the server sends the snapshot with the game locked, `GameEventFilter` replaces `GameEventQueue` and applies each event as it arrives, discarding the ones already reflected and the late ones of a game it does not follow, and the pending task of the 10 seconds wait is removed because nothing waits any more. Two parts of `CON-12` stay in "Pending tasks", as before the phase: discarding an older snapshot and remembering the last game dropped
- [x] Make the events only an output of the game: the code that publishes an event calls its consequence right after publishing it, instead of a listener reacting to it. Today the reactions are those of `ClassicEventDispatcher` (`onStartGame` on `GAME_START`, `onEndGame` on `GAME_END`, `updateGame` and `onNextTurn` on `PLAYER_DIE`, `eliminate` on `PLAYER_SURRENDER`, `updateGame` on `PLAYER_ATTACK_CARD` and `onNextTurn` on `PLAYER_PASS_TURN`) and `GameService.updateEventGame` (`updateGameProgress` on `PLAYER_DIE`). The `GameFlow` of a mode is only reached today through its `GameModeEventDispatcher`, so how the core reaches it is proposed to the person before writing code. This bullet goes after the bullet of Phase 16 (closed, `docs/roadmap/roadmap-archive.md`) that creates the games from a `GameModeStrategy` registered by mode, because that strategy can give the game the `GameFlow` of its mode. Remove `GameEventDispatcher`, `SpringGameEventDispatcher`, `GameModeEventDispatcher`, `ClassicEventDispatcher` and `EventListenerOrder`. `PartyEventService` and the listener of the AI (in `controller.events`, delegating to `AiUsecase`, Phase 14.2) keep listening to the events, because they only schedule work. A test for each row of the table of `CON-22` checks that the order is kept. `GameModeStrategy.createGameFlow` gives the game the `GameFlow` of its mode, chosen by the product owner on 2026-12-25. `Game` calls it in `start`, `nextTurn`, `update`, `eliminate` and `end`, and the actions call the game after publishing. The new `GameFlow.onPlayerDie` has what `ClassicEventDispatcher` and `GameService.updateEventGame` did together on `PLAYER_DIE`. The rows of `CON-22` are tested in `ClassicEventOrderTest`
- [x] Split `SocketIOConnectionManager`: a thin input listener in `controller.events` that passes plain values; a `ConnectionUsecase` that takes the business decisions and delegates to a service that uses `SessionUserResolver`, `UserService` and `GameService`; `stateEventCodes` becomes an enum; the constant `USER_CODE_ATTRIBUTE` moves with `SessionUserResolver`. `controller.events` is then input only (`docs/constitution.md`, section 4). `SocketIOConnectionManager` passes the id of the socket and its cookie to `ConnectionUsecase`, which uses `ConnectionService`; the enum is `StateEvent`, and `CommunicationClient` finds each socket by its id. All of them are in `usecase/communication`
- [x] Move `SpringEventPublisher` and `CommunicationClient` to `usecase`: they are outputs, and `SocketIOClient` is used only by them, never by the input of a use case. Tests move with them. They are in `usecase/communication`. The numbering of the events is reached through the new port `EventSequence` of `domain/repositories`, because `usecase` does not import `persistence`
- [x] Take the response DTOs and their mappers out of `controller.dto`, in a commit of their own, so the application layer never imports `controller`. It also fixes `usecase/dto/CreatePartyRequest` and `UpdatePartyRequest`, which import `controller.dto.response.GameModeDto`. They are in `usecase/dto/response`, and `CommunicationMapper` and `ModelMapper` in `usecase/dto`; `ActionMapper` stays in `controller/dto` because it reads a request. Done before the two bullets above, so no class of `usecase` imports `controller` at any commit
- [x] Update the documents of the phase: `docs/constitution.md`, section 9 (the reactions in the publishing thread and `GameEventMulticaster`), the row "Event order" of `docs/roadmap/decisions.md`, `CON-12` if the product owner chose to simplify the queue, and `.claude/skills/backend-conventions/SKILL.md` (`GameEventController`, `controller/events` and the new game mode with its `GameModeEventDispatcher` in section 1, and the chain of the events and `EventListenerOrder` in section 11). Authorized by the product owner on 2026-12-25; `CON-12` was rewritten with the bullet of the client

## Phase 17.1 — Uploaded decks: decimals and several attacks

Started at: `66f08a63` · Finished at: `33aee624`

Review 1: changes requested at `6d434c87`. Fixed in `8fcf1653`, `64645039` and `6f522f3a`.

Review 2: approved with observations at `6f522f3a`. Its observations were fixed in `c4c57ec6` and `33aee624`.

On 2026-12-26 the product owner added to it the cards born with 0 health and the equipment that kills, when the limit of 1 health of `EQUIP-5` met the decimals.

- [x] Backend: the values of a card admit 2 decimals, computed exactly (`CARD-8`), in combat (`COMBAT-2` to `COMBAT-7`), in equipment (`EQUIP-5`, `EQUIP-6`) and in the events (`CON-21`)
- [x] Backend: a card can be born with 0 health if it has armor (`CARD-9`, `COMBAT-7`), and the health of a card is sent also when it is 0 (`CON-33`)
- [x] Backend: equipment can kill its card, the own leader included (`EQUIP-5`), and `PLAYER_EQUIP_CARD` says it in `targetDead` (`CON-21`)
- [x] Backend: a card can have several attacks per turn (`BOARD-9`), and `CardDto` carries `attacks` and `attacksLeft`
- [x] AI: the instructions say that a card can have more than one attack per turn, and the menu offers it while it has attacks left (`UPLOAD-11`, `AI-9`, `AI-11`). They also say that equipment can kill its own card (`EQUIP-5`)
- [x] Decide with the product owner, with images, whether the number of attacks is seen on the card and where (`VIEW-14`), and how the death of a card by equipment looks (`EQUIP-5`, `VIEW-36`), before the next bullet
- [x] Frontend: show the decimals (`CARD-8`), the current health with its heart and the attacks of a card (`VIEW-73`, `VIEW-14`), a card with 0 health (`CARD-9`) and the death of a card by equipment (`VIEW-36`), and the text of the help (`UI-35`)

## Phase 17.2 — Uploaded decks: server

Started at: `2ef9eb32` · Finished at: `2e1b0336`

Review 1: changes requested at `dc1b043b`. Fixed in `16c30ebe` to `2f954530`.

Review 2: changes requested at `2f954530`. Fixed in `0d88aeae` and `ee38f68a`.

Review 3: approved with observations at `ee38f68a`. Its observations were fixed in `2e1b0336`. The product owner allowed this third round on 2026-12-28, besides the two of the ceiling.

The frontend side of the contract of this phase is Phase 17.3. The details that the contract left out were closed by the product owner on 2026-12-28 (`FORMAT-1` to `FORMAT-3`, `FORMAT-5`, `CON-35`, `CON-38` to `CON-40`).

- [x] Read and check a `.deck` (`FORMAT-1` to `FORMAT-9`), with every problem of `CON-40`. Tests with files made by the test: each `reason`, a zip that unpacks to more than it declares, a name that tries to leave the folder, a repeated key and too much nesting
- [x] Keep the decks and their files until the restart, with the storage limit and the secret code (`UPLOAD-5` to `UPLOAD-8`)
- [x] The endpoints of the deck of a party (`CON-35`) and `PartyDto.deck`, with their checks (`UPLOAD-1` to `UPLOAD-4`, `UPLOAD-7`)
- [x] Play a game with the deck of its party: only the cards that can be dealt (`UPLOAD-9`), the deal without equipment (`DECK-6`), the texts of `CON-41` and the finding of a card of an action in that deck
- [x] The manifest and the images of a game with an uploaded deck, only for its players (`CON-39`)
