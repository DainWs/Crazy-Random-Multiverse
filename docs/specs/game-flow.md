# Game flow

## Setup

- **SETUP-1** A game has 2 to 10 players.
- **SETUP-2** When the game is created, before loading, each player is dealt one random leader, already placed face up in their zone and visible to everyone. The player does not place it, and it publishes no `PLAYER_RECEIVE_CARD`.
- **SETUP-3** The server draws the starting player and the whole turn order at random.

## Turns

- **TURN-1** The order drawn in `SETUP-3` does not change during the game. Eliminated players are skipped.
- **TURN-2** In their turn a player may place, move, attack, equip, surrender or pass the turn.
- **TURN-3** There is no limit of actions per turn beyond the rules of each action. The turn lasts until the player passes it or is eliminated (`ELIM-1`, `ELIM-4`).
- **TURN-4** There is no turn time limit. A disconnected player blocks the game during their turn until their user is deleted (`ABSENT-3`). A player who stays connected without acting blocks it until the first session among the living players expires (`USER-7`), and the other living players cannot leave it: surrendering needs the turn (`ELIM-2`), and closing the game is only a disconnection (`ABSENT-2`). That session need not be theirs: the players who wait make no requests either, and an open socket does not renew a session. If the session of a waiting player expires first, that player is eliminated instead, and with two players left the one who was blocking wins (`WIN-1`). Both are accepted risks of the MVP.
- **TURN-5** Actions are only accepted from the player whose turn it is, including surrender.
- **TURN-6** Actions are validated by the server. A rejected action leaves the state unchanged.
- **TURN-7** Actions are only accepted while the game is in progress: not while it is loading or after it ends.

## Rounds

- **ROUND-1** A round is a full pass of the turn order, starting at the starting player.
- **ROUND-2** The first round starts when the game starts. A new round starts when the turn would return to the starting player's seat, even if that player has been eliminated.
- **ROUND-3** At the start of each round, every living player receives that round's cards, one player after another in the order of `zones` (`CON-22`), before the first turn of the round.
- **ROUND-4** The schedule below belongs to the game mode, in the backend. The frontend does not hardcode it and renders whatever cards it receives.

| Round | Cards dealt | While spells do not exist (MVP) |
|---|---|---|
| 1 | 2 Common | Same |
| 2 | 1 Common, 1 Uncommon | Same |
| 3 | 1 Spell | 1 Equipment |
| 4 | 1 Rare | Same |
| 5 | 1 Spell, 1 Rare | 1 Equipment, 1 Rare |
| 6 | 1 Epic | Same (nothing if the deck has no Epic, `DECK-3`) |
| 7 onwards | 1 Spell | 1 Equipment |

**[OPEN]** How equipment is dealt once spells exist: the schedule with spells has no Equipment slot, so equipment would only arrive attached to a card (`CARD-6`).

### Scenarios

**Eliminated starting player**
- Given players A, B and C in that order, with A as starting player
- And A has been eliminated
- When C passes the turn
- Then a new round starts, its cards are dealt to B and C, and the turn goes to B

**Cards before the turn**
- Given round 3 is about to start
- When the round starts
- Then every living player receives 1 Equipment, and only then does the first turn of the round start

## Deck

- **DECK-1** A game uses the deck of its party: the single deck of the server, unless the owner of the party uploads another one (`UPLOAD-1`). The deck of the server is a `.deck` like the uploaded ones (`docs/specs/uploaded-decks.md`, The file), in `crm.deck.server-file`, which the server opens when it starts. Its cards are dealt and shown like those of any other deck (`UPLOAD-9`, `CON-39`, `CON-41`). Decided by the product owner on 2026-12-28.
- **DECK-2** The deck never runs out. Each deal picks at random among the cards of the requested category, and cards can repeat.
- **DECK-3** If the deck has no card of the requested category, nothing is dealt for that slot and the game continues.
- **DECK-4** A game cannot start without a leader, so the deck must contain at least one that can be dealt (`UPLOAD-9`). Each deck is checked once, before anything uses it. The one of the server, when it starts: if it does not follow the format or has no leader, the server does not start, and the log says its problems with their cards, the same ones that `CON-40` lists. An uploaded one, when it is uploaded: without leaders it is rejected with `exception.party.deck_without_leader`, whose text is "El mazo no tiene ningún líder" (`UPLOAD-3`). Creating a party or starting a game checks nothing. Decided by the product owner on 2026-12-28, in place of checking the deck of the server when a party is created with it.
- **DECK-5** Leaders can repeat in a game. **[Post-MVP]** They do not repeat when the deck has enough for every player.
- **DECK-6** While spells do not exist, a Spell slot of `ROUND-4` deals 1 Equipment, and 1 Uncommon if the deck has no equipment that can be dealt (`UPLOAD-9`). Decided by the product owner on 2026-12-25, so a deck without equipment keeps dealing cards from round 7 on. Then `DECK-3` applies as always.

## Hand

- **HAND-1** A hand has no card limit.
- **HAND-2** A played card leaves the hand only after the server confirms the action, when its event is applied (`CON-12`, `CON-13`).
- **HAND-3** The cards in a hand are private. In the MVP the interface does not show how many cards a rival holds (`UI-7`), but the number is not secret: every player receives the events of the cards dealt to and played by the others (`CON-13`), so a client can work it out. **[Post-MVP]** The other players see a back for each card, which shows its type and, for a warrior, its rarity (`CON-13`).
- **HAND-4** The client numbers the copies of a card in its hand by how many it holds, renumbering them when one leaves. That number is internal: it is not shown and never reaches the server (`CON-26`).
