# AI

An AI player is a rival played by a language model, which takes the seat of a player in a game. Built in Phase 14 (`SCOPE-5`). Decided by the product owner on 2026-12-02.

## In the party

- **AI-1** An AI is a member of a party that is not a user: it has no session, it never connects or disconnects, and the rules of users and of absence do not apply to it (`USER-1` to `USER-8`, `CON-3`, `ABSENT-1` to `ABSENT-3`). It has a public id like a user (`CON-24`), and its player in a game has that same code.
- **AI-2** The owner adds an AI to the party with `POST /party/{partyCode}/ai`. It is rejected with `exception.party.ai_unavailable` when the AIs are not enabled on the server (`AI-6`), with `exception.party.locked` while the party is locked, and with `exception.party.is_full` when it has reached its capacity. An AI takes a place of the capacity like any member (`PARTY-2`, `PARTY-5`) and counts for the 2 members needed to start (`PARTY-9`), so the owner alone with one AI can start a game.
- **AI-3** The name of an AI is `IA` followed by a space and a number: the lowest number from 1 that no other AI of the party has, for example `IA 1`. It never changes, and the user rules of names do not apply to it (`USER-3`, `USER-4`).
- **AI-4** The owner removes an AI as they kick a member (`PARTY-6`), with its id: also rejected while the party is locked. A removed AI receives nothing (`PARTY-12`).
- **AI-5** An AI is never the owner. When the owner leaves or their user is deleted, the owner becomes the person who has been in the party the longest (`PARTY-7`). A party without any person left is removed with its AIs (`PARTY-8`). The AIs stay in the party after a game (`WIN-5`), so the owner can start another one with them.

## The model

- **AI-6** The model is a local model, served by Ollama or by llama.cpp (`llama-server`), which the server reaches through the chat API compatible with OpenAI that both offer, so changing one for the other only changes the configuration. The AIs are enabled on the server when `crm.ai.enabled` is `true`; it is `false` by default, so a server without the service does not offer AIs that always pass. `crm.ai.model` is the name of the model in that service, and `crm.ai.url` is the address of the service, `http://localhost:11434/v1` (Ollama) by default. Every AI of every game uses that model. With the AIs not enabled, they cannot be added (`AI-2`), and `PartyDto.aiAvailable` is `false` (`CON-38`). Decided by the product owner on 2026-12-04, who made `crm.ai.enabled` the switch instead of an empty `crm.ai.model`. The service is set up by a person, outside the game, and must accept the longest input of a game of 10 players (`AI-7`): about 6,000 tokens were measured, so a context of at least 8192 tokens. The model is `gemma4:12b-it-q4_K_M`, chosen by the product owner on 2026-12-04 after a research on Ollama, and it is the default of `crm.ai.model`.
- **AI-7** For each action, the server sends the model the instructions (`AI-11`), the code of its player (`CON-24`), the state of the game (`AI-8`), the hand of its player and the menu (`AI-9`). Each request stands alone: the model receives only the current state, never the history of the game or its previous answers. The request is `POST {crm.ai.url}/chat/completions`, without streaming, with `model`, `temperature`, `max_tokens` and `reasoning_effort` (`AI-10`) and two messages: a system message with the instructions, and a user message with one JSON object, written compact, with the keys `you` (the code of its player), `state`, `hand` and `menu`, in that order (the example is at the end of this file).
- **AI-8** The state is built by the server for the model from the game, with the explicit list of fields below, and not from the `GameDto` of the clients (`CON-15`): a field added to the contract with the clients does not reach the model until it is added to this list and measured. The state is `{code, round, zones}`. There is one zone for each living player, `{owner, combatants}`, where `owner` is `{code, name, isAlive}` and `combatants` holds only the occupied slots. Each card of the board has `position` `{row, column}` (without the empty slots, its place in `combatants` no longer says it, `CON-14`), `catalogCode` `{code, type}` (`CON-26`), `type`, `damage`, `damageType`, `armor`, `armorType`, `health`, `maxHealth` and `protected`; the values of its equipment are already in the card (`CON-27`). The hand has the warriors and the equipment of its player, in that order, because the spells cannot be used yet (`SPELL-4`): a warrior has the same fields as a card of the board, without `position` and `protected`, and an equipment card has only `catalogCode`, `type`, `damage`, `armor` and `health`, and `attacks` when it changes the attacks per turn (`EQUIP-9`). Not sent: the zones of the eliminated players, the type of the zone, `allowedCombatant`, `playerWithTurn`, `isSpectator`, `name`, `description`, `rarity`, `equipment`, `attackAvailable` and `targetable` (the menu says them). The state never holds the hands of the rivals or the deck.
- **AI-9** The menu lists, for each kind of action, the valid values of each of its parts, worked out by the server from the state:
  - **Place** (`PUT_ACTION`): the `catalogCode` of the warriors of the hand, and the free slots of its zone where a card can be placed (`BOARD-5`).
  - **Move** (`MOVE_ACTION`): for each of its warriors on the board, its position and the slots it can go to: the free slots allowed by `BOARD-7` and the slots of its other warriors, to swap, never its own slot. Each warrior has its own list, so every combination is valid. Decided by the product owner on 2026-12-04, after the research found models that moved a card to its own slot when the slots were one list for every warrior.
  - **Attack** (`ATTACK_ACTION`): the positions of its cards with `attackAvailable`, and the player and position of each card with `targetable` (`CON-15`).
  - **Equip** (`EQUIP_ACTION`): the `catalogCode` of the equipment of the hand, and the positions of its cards on the board (`EQUIP-3`).
  - **Pass** (`PASS_TURN`): always offered.

  A kind with an empty list is not offered. Surrendering is never offered (`AI-14`).

  The menu is a JSON object with one key for each kind offered: `place` `{cards, slots}`, `move` `{"<own slot>": [slots]}`, `attack` `{attackers, targets}`, `equip` `{equipment, cards}` and `pass` `true`. A slot of its own zone is written `"<row>-<column>"`, a card of another player `"<playerCode>@<row>-<column>"` and a card of its hand `"<TYPE>:<code>"`, with the `type` and the `code` of its `catalogCode`. Measured in the research of 2026-12-04: every model handled this encoding.
- **AI-10** The answer of the model is a brief reasoning, written first and seen by no player, and an action: one kind of the menu and one value from each of its lists. The server sends the shape of the answer with those values (`AI-6`), as `response_format` `{"type": "json_schema", "json_schema": {"name": "action", "strict": true, "schema": ...}}`, and the service constrains the answer to them, so the model cannot name a card or a slot outside the menu. The answer is the JSON `{reasoning, action}`. The `action` is one branch of an `anyOf` for each kind offered, every branch with `kind` as a `const` with the name of its `ActionType`, all its fields in `required` and `additionalProperties` `false`: `PUT_ACTION` has `card` and `slot`; `MOVE_ACTION` has `card` and `slot`, in one branch for each warrior with its `card` as a `const`, so a warrior can never be sent to its own slot; `ATTACK_ACTION` has `attacker` and `target`; `EQUIP_ACTION` has `equipment` and `card`; `PASS_TURN` has only `kind`. The values of those fields are an `enum` of the lists of the menu (`AI-9`). The request turns off the reasoning of the model itself, which multiplied the time of an answer by 5 to 40 in the research, and sets `crm.ai.reasoning-effort` (`none` by default), `crm.ai.temperature` (0 by default) and `crm.ai.max-tokens` (1024 by default), the longest answer, in tokens.
- **AI-11** The instructions are a text in English, in a file of the backend whose address is `crm.ai.instructions-file` (`classpath:ai/instructions.txt` by default), that tells the model: that it plays one seat of the game against the others, and its goal (`WIN-1`); the rules it needs to decide (`TURN-2`, `BOARD-5`, `BOARD-8`, `BOARD-9`, `PROT-1` to `PROT-4`, `COMBAT-1` to `COMBAT-4`, `COMBAT-7`, `EQUIP-1` to `EQUIP-5`, `EQUIP-9`), among them that a card can have more than one attack per turn, that equipment can change them and that equipment can kill its own card; what the state and the menu hold; and the format of its answer. Each kind of action is named with its `kind` in brackets, for example "Place (`PUT_ACTION`)", because without it a model that meant to place answered `PASS_TURN`, the other kind that starts with "P". The first text is the one measured in the research of 2026-12-04 (`docs/roadmap/roadmap-archive.md`, Phase 14.2), and the product owner reviewed it on 2026-12-12 in real games: the change it needs is in `docs/roadmap/roadmap.md`, "MVP pre-delivery".
- **AI-12** The server writes in its log every answer of the model, with its reasoning and its action, and, when the turn is passed for the AI, why (`AI-15`): the failure, the timeout or the key of the rejection.

## In the game

- **AI-13** An AI is a player of the game from the start (`LOAD-1`) and confirms the load at once, because it has nothing to download (`LOAD-2`).
- **AI-14** In its turn, the server asks the model for one action at a time (`AI-7`) and applies it as the action of its player, through the same door as the actions of the people once their checks (identity, game) pass, validated as any other (`TURN-6`). An AI can place, move, attack, equip and pass the turn (`TURN-2`), but never surrenders (`ELIM-2`). Its turn has no limit of actions (`TURN-3`): it lasts until the AI passes it or is eliminated. This is an accepted risk (`docs/roadmap/decisions.md`).
- **AI-15** The server passes the turn for the AI, as its own `PASS_TURN` (`CON-22`), when the model fails, when it does not answer in `crm.ai.response-timeout`, when its answer cannot be read, or when its action is rejected (`TURN-6`). An answer cannot be read when its `finish_reason` is `length` (it was cut at `crm.ai.max-tokens`) or when its `content` is not the JSON of `AI-10`, a value that is not in its menu included (`AI-9`), which a service that does not constrain the answer could send. The actions it already took in that turn stay. An answer that arrives when the game no longer exists, or when its player no longer has the turn, is discarded without being applied, and is only written in the log (`AI-12`). Decided by the product owner on 2026-12-04. `crm.ai.response-timeout` is 120 seconds by default, decided by the product owner on 2026-12-04: the slowest answer measured took 7 seconds, and loading the model again after Ollama unloads it took 13 more.
- **AI-16** Between the start of the turn of an AI, or its previous action, and its next action there are at least `crm.ai.action-delay`, so the people can follow its actions one by one. The time the model takes counts towards it. `crm.ai.action-delay` is 1 second by default, decided by the product owner on 2026-12-04 to keep the actions calm, and kept by the product owner on 2026-12-12 after watching real games.
- **AI-17** When no person is left in a game that is loading or in progress, because every player who is a person has left it as a spectator (`SPEC-3`) or has had their user deleted (`USER-7`), the server removes the game and the party at once, without publishing any event, so the model is not asked for a game nobody sees. A user deleted while the party is locked stays a member (`PARTY-7`) but does not count as a person left.

## Scenarios

**Owner alone with one AI**
- Given a party with only its owner, and a server with a model
- When the owner adds an AI and starts the game
- Then the game starts with two players, the owner and `IA 1`

**Number of a new AI**
- Given a party with `IA 1` and `IA 2`
- When the owner removes `IA 1` and adds another AI
- Then the new AI is `IA 1`

**Server without AIs**
- Given a server whose `crm.ai.enabled` is `false`
- When the owner adds an AI
- Then it is rejected with `exception.party.ai_unavailable`

**Menu with a full back row**
- Given an AI whose back row is full and whose front row has one card
- When the server builds the menu
- Then "Place" lists the two free slots of the front row, and "Move" lists, for each of its warriors, those two slots and the slots of its other warriors, without its own

**Answer cut**
- Given an AI with the turn that has already placed a card
- When the answer of the model reaches `crm.ai.max-tokens` before it ends
- Then the placed card stays and the server passes the turn for the AI (`PLAYER_PASS_TURN`)

**Last person leaves**
- Given a game of three, a person and two AIs, where the person has been eliminated
- When the person leaves the game as a spectator
- Then the server removes the game and the party, and publishes no event

**Owner leaves an unlocked party**
- Given a party with its owner, `IA 1` and `IA 2`
- When the owner leaves
- Then the party is removed

## Example

Round 4 of a game of three: `ai-1` has its leader and a warrior at 1-0, the leader of `u-9` is exposed with 8 health, and the hand of `ai-1` has a warrior and an equipment. The system message is always the instructions (`AI-11`); only the user message and the schema change from one request to the next.

The body of the request (`AI-7`):

```json
{
  "model": "gemma4:12b-it-q4_K_M",
  "messages": [
    { "role": "system", "content": "<the instructions>" },
    { "role": "user", "content": "<the user message below, compact>" }
  ],
  "response_format": { "type": "json_schema", "json_schema": { "name": "action", "strict": true, "schema": "<the schema below>" } },
  "temperature": 0,
  "max_tokens": 1024,
  "reasoning_effort": "none"
}
```

The user message (`AI-7`, `AI-8`, `AI-9`):

```json
{
  "you": "ai-1",
  "state": {
    "code": "g-42",
    "round": 4,
    "zones": [
      { "owner": { "code": "ai-1", "name": "IA 1", "isAlive": true },
        "combatants": [
          { "position": { "row": 0, "column": 0 }, "catalogCode": { "code": "1", "type": "LEADER" }, "type": "LEADER",
            "damage": 5, "damageType": "PHYSICAL", "armor": 0, "armorType": "PHYSICAL", "health": 20, "maxHealth": 20, "protected": true },
          { "position": { "row": 1, "column": 0 }, "catalogCode": { "code": "3", "type": "WARRIOR" }, "type": "WARRIOR",
            "damage": 10, "damageType": "PHYSICAL", "armor": 0, "armorType": "PHYSICAL", "health": 10, "maxHealth": 10, "protected": false } ] },
      { "owner": { "code": "u-7", "name": "Jugador 4821", "isAlive": true },
        "combatants": [
          { "position": { "row": 0, "column": 0 }, "catalogCode": { "code": "2", "type": "LEADER" }, "type": "LEADER",
            "damage": 5, "damageType": "MAGIC", "armor": 0, "armorType": "MAGIC", "health": 12, "maxHealth": 20, "protected": true },
          { "position": { "row": 1, "column": 1 }, "catalogCode": { "code": "8", "type": "WARRIOR" }, "type": "WARRIOR",
            "damage": 5, "damageType": "PHYSICAL", "armor": 10, "armorType": "PHYSICAL", "health": 4, "maxHealth": 15, "protected": false } ] },
      { "owner": { "code": "u-9", "name": "Jugador 1307", "isAlive": true },
        "combatants": [
          { "position": { "row": 0, "column": 0 }, "catalogCode": { "code": "4", "type": "LEADER" }, "type": "LEADER",
            "damage": 5, "damageType": "PHYSICAL", "armor": 0, "armorType": "PHYSICAL", "health": 8, "maxHealth": 20, "protected": false } ] }
    ]
  },
  "hand": [
    { "catalogCode": { "code": "5", "type": "WARRIOR" }, "type": "WARRIOR",
      "damage": 10, "damageType": "MAGIC", "armor": 0, "armorType": "MAGIC", "health": 10, "maxHealth": 10 },
    { "catalogCode": { "code": "2", "type": "EQUIPMENT" }, "type": "EQUIPMENT", "damage": 5, "armor": 0, "health": 0 }
  ],
  "menu": {
    "place": { "cards": ["WARRIOR:5"], "slots": ["1-1", "1-2"] },
    "move": { "1-0": ["1-1", "1-2"] },
    "attack": { "attackers": ["1-0"], "targets": ["u-7@1-1", "u-9@0-0"] },
    "equip": { "equipment": ["EQUIPMENT:2"], "cards": ["0-0", "1-0"] },
    "pass": true
  }
}
```

The schema of the answer (`AI-10`) for that menu:

```json
{ "type": "object",
  "properties": {
    "reasoning": { "type": "string" },
    "action": { "anyOf": [
      { "type": "object", "properties": {
          "kind": { "const": "PUT_ACTION" },
          "card": { "enum": ["WARRIOR:5"] },
          "slot": { "enum": ["1-1", "1-2"] } },
        "required": ["kind", "card", "slot"], "additionalProperties": false },
      { "type": "object", "properties": {
          "kind": { "const": "MOVE_ACTION" },
          "card": { "const": "1-0" },
          "slot": { "enum": ["1-1", "1-2"] } },
        "required": ["kind", "card", "slot"], "additionalProperties": false },
      { "type": "object", "properties": {
          "kind": { "const": "ATTACK_ACTION" },
          "attacker": { "enum": ["1-0"] },
          "target": { "enum": ["u-7@1-1", "u-9@0-0"] } },
        "required": ["kind", "attacker", "target"], "additionalProperties": false },
      { "type": "object", "properties": {
          "kind": { "const": "EQUIP_ACTION" },
          "equipment": { "enum": ["EQUIPMENT:2"] },
          "card": { "enum": ["0-0", "1-0"] } },
        "required": ["kind", "equipment", "card"], "additionalProperties": false },
      { "type": "object", "properties": {
          "kind": { "const": "PASS_TURN" } },
        "required": ["kind"], "additionalProperties": false }
    ] } },
  "required": ["reasoning", "action"], "additionalProperties": false }
```

The answer, which is the `content` of the message of the response:

```json
{ "reasoning": "The leader of u-9 is exposed with 8 health and no armor. My warrior at 1-0 deals 10 physical damage and kills it, which eliminates that player.",
  "action": { "kind": "ATTACK_ACTION", "attacker": "1-0", "target": "u-9@0-0" } }
```

The server applies it as the attack of `ai-1` from the slot 1-0 at the card of the slot 0-0 of `u-9`, and then asks again with the new state, at least `crm.ai.action-delay` later (`AI-16`).
